package io.github.adityasinghmann.devpulse.data.repository

import io.github.adityasinghmann.devpulse.data.remote.CfRatingChangeDto
import io.github.adityasinghmann.devpulse.data.remote.CfSubmissionDto
import io.github.adityasinghmann.devpulse.data.remote.CfUserDto
import io.github.adityasinghmann.devpulse.data.remote.GitHubEventDto
import io.github.adityasinghmann.devpulse.data.remote.GitHubRepoDto
import io.github.adityasinghmann.devpulse.data.remote.GitHubUserDto
import io.github.adityasinghmann.devpulse.data.remote.LcContestRanking
import io.github.adityasinghmann.devpulse.data.remote.LcUser
import io.github.adityasinghmann.devpulse.domain.Metric
import io.github.adityasinghmann.devpulse.domain.Platform
import io.github.adityasinghmann.devpulse.domain.PlatformSnapshot
import io.github.adityasinghmann.devpulse.domain.RatingPoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.roundToInt

/** Pure DTO -> domain mapping. No Android types here, so it is all plain JVM unit-testable. */
object Mappers {

    // ---------- Activity (heatmap) ----------

    private val CALENDAR_ENTRY = Regex("\"(\\d+)\"\\s*:\\s*(\\d+)")

    /**
     * LeetCode's submissionCalendar is a JSON object *inside a string*:
     * {"<utc-midnight-epoch-seconds>": count}. It is flat, so a regex is enough and keeps this
     * mapper free of any JSON library. Keys are UTC midnights, so the date is read in UTC.
     */
    fun leetCodeDaily(submissionCalendar: String): Map<LocalDate, Int> {
        val result = HashMap<LocalDate, Int>()
        for (match in CALENDAR_ENTRY.findAll(submissionCalendar)) {
            val seconds = match.groupValues[1].toLongOrNull() ?: continue
            val count = match.groupValues[2].toIntOrNull() ?: continue
            val day = Instant.ofEpochSecond(seconds).atZone(ZoneOffset.UTC).toLocalDate()
            result[day] = (result[day] ?: 0) + count
        }
        return result
    }

    fun codeforcesDaily(submissions: List<CfSubmissionDto>, zone: ZoneId): Map<LocalDate, Int> =
        submissions.groupingBy { Instant.ofEpochSecond(it.creationTimeSeconds).atZone(zone).toLocalDate() }
            .eachCount()

    fun githubDaily(events: List<GitHubEventDto>, zone: ZoneId): Map<LocalDate, Int> =
        events.mapNotNull { event ->
            runCatching { Instant.parse(event.createdAt).atZone(zone).toLocalDate() }.getOrNull()
        }.groupingBy { it }.eachCount()

    // ---------- Snapshots (cards) ----------

    fun githubSnapshot(
        user: GitHubUserDto,
        repos: List<GitHubRepoDto>,
        nowMillis: Long,
    ): PlatformSnapshot {
        val own = repos.filterNot { it.fork }
        val stars = own.sumOf { it.stars }
        val topLanguage = own.mapNotNull { it.language }
            .groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key ?: "-"
        return PlatformSnapshot(
            platform = Platform.GITHUB,
            handle = user.login,
            headline = "${user.publicRepos} repos",
            subtitle = user.name ?: user.login,
            metrics = listOf(
                Metric("Stars", stars.toString()),
                Metric("Followers", user.followers.toString()),
                Metric("Top language", topLanguage),
            ),
            syncedAtMillis = nowMillis,
        )
    }

    fun leetCodeSnapshot(user: LcUser, contest: LcContestRanking?, nowMillis: Long): PlatformSnapshot {
        val solved = user.submitStatsGlobal?.acSubmissionNum.orEmpty()
            .associate { it.difficulty to it.count }
        val ranking = user.profile?.ranking
        return PlatformSnapshot(
            platform = Platform.LEETCODE,
            handle = user.username,
            headline = "${solved["All"] ?: 0} solved",
            subtitle = if (ranking != null) "Global rank #${formatThousands(ranking)}" else "Unranked",
            metrics = listOf(
                Metric("Easy", (solved["Easy"] ?: 0).toString()),
                Metric("Medium", (solved["Medium"] ?: 0).toString()),
                Metric("Hard", (solved["Hard"] ?: 0).toString()),
                Metric("Contest", contest?.rating?.roundToInt()?.toString() ?: "-"),
            ),
            syncedAtMillis = nowMillis,
        )
    }

    fun codeforcesSnapshot(
        user: CfUserDto,
        ratingChanges: List<CfRatingChangeDto>,
        submissions: List<CfSubmissionDto>,
        nowMillis: Long,
    ): PlatformSnapshot = PlatformSnapshot(
        platform = Platform.CODEFORCES,
        handle = user.handle,
        headline = user.rating?.let { "$it rating" } ?: "Unrated",
        subtitle = user.rank?.replaceFirstChar { it.titlecase(Locale.ROOT) } ?: "No contests yet",
        metrics = listOf(
            Metric("Max", user.maxRating?.toString() ?: "-"),
            Metric("Solved", codeforcesSolvedCount(submissions).toString()),
            Metric("Contests", ratingChanges.size.toString()),
        ),
        syncedAtMillis = nowMillis,
    )

    /** Unique problems with an accepted verdict; retries of the same problem count once. */
    fun codeforcesSolvedCount(submissions: List<CfSubmissionDto>): Int =
        submissions.asSequence()
            .filter { it.verdict == "OK" }
            .map { "${it.problem.contestId}-${it.problem.index}" }
            .toSet()
            .size

    fun ratingPoints(changes: List<CfRatingChangeDto>): List<RatingPoint> =
        changes.sortedBy { it.ratingUpdateTimeSeconds }
            .map { RatingPoint(it.contestName, it.ratingUpdateTimeSeconds, it.newRating) }

    private fun formatThousands(value: Int): String = String.format(Locale.US, "%,d", value)
}
