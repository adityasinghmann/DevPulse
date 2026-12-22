package io.github.adityasinghmann.devpulse.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate

enum class Platform(val displayName: String) {
    GITHUB("GitHub"),
    LEETCODE("LeetCode"),
    CODEFORCES("Codeforces"),
}

/** The usernames the user tracks. A blank handle means the platform is switched off. */
data class Handles(
    val github: String = "",
    val leetcode: String = "",
    val codeforces: String = "",
) {
    fun forPlatform(platform: Platform): String = when (platform) {
        Platform.GITHUB -> github
        Platform.LEETCODE -> leetcode
        Platform.CODEFORCES -> codeforces
    }.trim()

    val isEmpty: Boolean get() = Platform.entries.all { forPlatform(it).isEmpty() }
}

@Serializable
data class Metric(val label: String, val value: String)

/** Platform-agnostic summary card, so the UI never needs to know about DTOs. */
data class PlatformSnapshot(
    val platform: Platform,
    val handle: String,
    val headline: String,
    val subtitle: String,
    val metrics: List<Metric>,
    val syncedAtMillis: Long,
)

data class RatingPoint(
    val contestName: String,
    val epochSeconds: Long,
    val rating: Int,
)

data class StreakStats(
    val current: Int = 0,
    val longest: Int = 0,
    val activeDays: Int = 0,
    val today: Int = 0,
)

/** Everything the dashboard renders, read from the local database (the single source of truth). */
data class DashboardData(
    val snapshots: List<PlatformSnapshot> = emptyList(),
    val activity: Map<LocalDate, Int> = emptyMap(),
    val rating: List<RatingPoint> = emptyList(),
) {
    val lastSyncedMillis: Long? get() = snapshots.maxOfOrNull { it.syncedAtMillis }
}

data class SyncReport(
    val attempted: Set<Platform>,
    val failures: Map<Platform, String>,
) {
    val allFailed: Boolean get() = attempted.isNotEmpty() && failures.keys.containsAll(attempted)
}
