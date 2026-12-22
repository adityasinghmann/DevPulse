package io.github.adityasinghmann.devpulse.data.repository

import androidx.room.withTransaction
import io.github.adityasinghmann.devpulse.data.local.ActivityEntity
import io.github.adityasinghmann.devpulse.data.local.DevPulseDao
import io.github.adityasinghmann.devpulse.data.local.DevPulseDatabase
import io.github.adityasinghmann.devpulse.data.local.RatingPointEntity
import io.github.adityasinghmann.devpulse.data.local.SnapshotEntity
import io.github.adityasinghmann.devpulse.data.remote.CodeforcesApi
import io.github.adityasinghmann.devpulse.data.remote.GitHubApi
import io.github.adityasinghmann.devpulse.data.remote.LeetCodeApi
import io.github.adityasinghmann.devpulse.data.settings.SettingsStore
import io.github.adityasinghmann.devpulse.domain.DashboardData
import io.github.adityasinghmann.devpulse.domain.Handles
import io.github.adityasinghmann.devpulse.domain.Metric
import io.github.adityasinghmann.devpulse.domain.Platform
import io.github.adityasinghmann.devpulse.domain.PlatformSnapshot
import io.github.adityasinghmann.devpulse.domain.RatingPoint
import io.github.adityasinghmann.devpulse.domain.StreakCalculator
import io.github.adityasinghmann.devpulse.domain.StreakStats
import io.github.adityasinghmann.devpulse.domain.SyncReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

interface DevPulseRepository {
    val handles: Flow<Handles>
    val dashboard: Flow<DashboardData>
    suspend fun saveHandles(handles: Handles)

    /** Fetches every configured platform in parallel. One platform failing never blocks the others. */
    suspend fun sync(): SyncReport
    suspend fun streak(): StreakStats
}

/** Lets the data layer refresh the home-screen widget without depending on Glance. */
fun interface WidgetRefresher {
    suspend fun refresh()
}

@Singleton
class DefaultDevPulseRepository @Inject constructor(
    private val db: DevPulseDatabase,
    private val dao: DevPulseDao,
    private val settings: SettingsStore,
    private val github: GitHubApi,
    private val leetCode: LeetCodeApi,
    private val codeforces: CodeforcesApi,
    private val json: Json,
    private val clock: Clock,
    private val widgetRefresher: WidgetRefresher,
) : DevPulseRepository {

    override val handles: Flow<Handles> = settings.handles

    override val dashboard: Flow<DashboardData> = combine(
        dao.observeSnapshots(),
        dao.observeDailyTotals(),
        dao.observeRating(),
    ) { snapshots, totals, rating ->
        DashboardData(
            snapshots = snapshots.map { it.toDomain() },
            activity = totals.associate { LocalDate.ofEpochDay(it.epochDay) to it.total },
            rating = rating.map { RatingPoint(it.contestName, it.epochSeconds, it.rating) },
        )
    }

    override suspend fun saveHandles(handles: Handles) = settings.saveHandles(handles)

    override suspend fun sync(): SyncReport {
        val handles = settings.handles.first()
        val attempted = Platform.entries.filter { handles.forPlatform(it).isNotEmpty() }.toSet()

        val failures = coroutineScope {
            attempted.associateWith { platform ->
                async { syncSafely(platform, handles.forPlatform(platform)) }
            }.mapNotNull { (platform, result) ->
                result.await()?.let { platform to it }
            }.toMap()
        }

        // A platform whose handle was cleared disappears from the dashboard.
        (Platform.entries.toSet() - attempted).forEach { clearPlatform(it) }

        widgetRefresher.refresh()
        return SyncReport(attempted, failures)
    }

    override suspend fun streak(): StreakStats {
        val activity = dao.dailyTotals().associate { LocalDate.ofEpochDay(it.epochDay) to it.total }
        return StreakCalculator.compute(activity, LocalDate.now(clock))
    }

    /** Returns null on success, or a short user-facing error message. */
    private suspend fun syncSafely(platform: Platform, handle: String): String? = try {
        when (platform) {
            Platform.GITHUB -> syncGitHub(handle)
            Platform.LEETCODE -> syncLeetCode(handle)
            Platform.CODEFORCES -> syncCodeforces(handle)
        }
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        e.toUserMessage()
    }

    private suspend fun syncGitHub(handle: String) = coroutineScope {
        val user = async { github.user(handle) }
        val repos = async { github.repos(handle) }
        val events = async { github.events(handle) }
        val now = clock.millis()
        save(
            snapshot = Mappers.githubSnapshot(user.await(), repos.await(), now),
            activity = Mappers.githubDaily(events.await(), zone()),
        )
    }

    private suspend fun syncLeetCode(handle: String) {
        val data = leetCode.query(LeetCodeApi.profileRequest(handle)).data
        val user = data?.matchedUser ?: throw NotFoundException()
        save(
            snapshot = Mappers.leetCodeSnapshot(user, data.userContestRanking, clock.millis()),
            activity = Mappers.leetCodeDaily(user.userCalendar?.submissionCalendar.orEmpty()),
        )
    }

    private suspend fun syncCodeforces(handle: String) = coroutineScope {
        val info = async { codeforces.userInfo(handle).requireResult().firstOrNull() }
        val rating = async { codeforces.rating(handle).requireResult() }
        val submissions = async { codeforces.submissions(handle).requireResult() }
        val user = info.await() ?: throw NotFoundException()
        save(
            snapshot = Mappers.codeforcesSnapshot(user, rating.await(), submissions.await(), clock.millis()),
            activity = Mappers.codeforcesDaily(submissions.await(), zone()),
            rating = Mappers.ratingPoints(rating.await()),
        )
    }

    /** Writes one platform atomically, so the UI never sees a half-updated card and heatmap. */
    private suspend fun save(
        snapshot: PlatformSnapshot,
        activity: Map<LocalDate, Int>,
        rating: List<RatingPoint>? = null,
    ) {
        val platform = snapshot.platform.name
        db.withTransaction {
            val previous = dao.snapshot(platform)
            if (previous != null && !previous.handle.equals(snapshot.handle, ignoreCase = true)) {
                dao.clearActivity(platform)
            }
            dao.upsertSnapshot(snapshot.toEntity())
            dao.upsertActivity(activity.map { (day, count) -> ActivityEntity(platform, day.toEpochDay(), count) })
            if (rating != null) {
                dao.clearRating()
                dao.upsertRating(rating.mapIndexed { i, p ->
                    RatingPointEntity(contestId = i, contestName = p.contestName, epochSeconds = p.epochSeconds, rating = p.rating)
                })
            }
        }
    }

    private suspend fun clearPlatform(platform: Platform) {
        db.withTransaction {
            dao.deleteSnapshot(platform.name)
            dao.clearActivity(platform.name)
            if (platform == Platform.CODEFORCES) dao.clearRating()
        }
    }

    private fun zone(): ZoneId = clock.zone

    private fun PlatformSnapshot.toEntity() = SnapshotEntity(
        platform = platform.name,
        handle = handle,
        headline = headline,
        subtitle = subtitle,
        metricsJson = json.encodeToString(metrics),
        syncedAtMillis = syncedAtMillis,
    )

    private fun SnapshotEntity.toDomain() = PlatformSnapshot(
        platform = Platform.valueOf(platform),
        handle = handle,
        headline = headline,
        subtitle = subtitle,
        metrics = runCatching { json.decodeFromString<List<Metric>>(metricsJson) }.getOrDefault(emptyList()),
        syncedAtMillis = syncedAtMillis,
    )
}

private class NotFoundException : Exception()

internal fun Throwable.toUserMessage(): String = when (this) {
    is NotFoundException -> "Handle not found"
    is HttpException -> when (code()) {
        400, 404 -> "Handle not found"
        403, 429 -> "Rate limited, try again later"
        in 500..599 -> "Service is down right now"
        else -> "HTTP ${code()}"
    }
    is IOException -> "No connection"
    else -> message ?: "Something went wrong"
}
