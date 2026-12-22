package io.github.adityasinghmann.devpulse.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import io.github.adityasinghmann.devpulse.domain.Handles
import io.github.adityasinghmann.devpulse.domain.Metric
import io.github.adityasinghmann.devpulse.domain.Platform
import io.github.adityasinghmann.devpulse.domain.PlatformSnapshot
import io.github.adityasinghmann.devpulse.domain.RatingPoint
import io.github.adityasinghmann.devpulse.domain.StreakCalculator
import io.github.adityasinghmann.devpulse.ui.dashboard.DashboardScreen
import io.github.adityasinghmann.devpulse.ui.dashboard.DashboardUiState
import io.github.adityasinghmann.devpulse.ui.settings.SettingsScreen
import io.github.adityasinghmann.devpulse.ui.settings.SettingsUiState
import io.github.adityasinghmann.devpulse.ui.theme.DevPulseTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.Random

/**
 * Renders the real Compose screens on the JVM (no emulator) with sample data.
 * `./gradlew recordPaparazziDebug` writes the PNGs; CI copies them to docs/screenshots for the README.
 */
class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6,
        theme = "android:Theme.Material.NoActionBar",
    )

    @Test
    fun dashboardDark() = paparazzi.snapshot {
        DevPulseTheme(darkTheme = true) {
            DashboardScreen(state = SampleData.dashboard(), onRefresh = {}, onDismissErrors = {}, onOpenSettings = {})
        }
    }

    @Test
    fun dashboardLight() = paparazzi.snapshot {
        DevPulseTheme(darkTheme = false) {
            DashboardScreen(state = SampleData.dashboard(), onRefresh = {}, onDismissErrors = {}, onOpenSettings = {})
        }
    }

    @Test
    fun offlineError() = paparazzi.snapshot {
        DevPulseTheme(darkTheme = true) {
            DashboardScreen(
                state = SampleData.dashboard().copy(errors = listOf("LeetCode: No connection")),
                onRefresh = {}, onDismissErrors = {}, onOpenSettings = {},
            )
        }
    }

    @Test
    fun settings() = paparazzi.snapshot {
        DevPulseTheme(darkTheme = true) {
            SettingsScreen(
                state = SettingsUiState(Handles("demo_user", "demo_user", "demo_user"), loaded = true),
                onGitHubChange = {}, onLeetCodeChange = {}, onCodeforcesChange = {}, onSave = {}, onBack = {},
            )
        }
    }

    @Test
    fun emptyState() = paparazzi.snapshot {
        DevPulseTheme(darkTheme = true) {
            DashboardScreen(
                state = DashboardUiState(loaded = true, hasHandles = false, today = SampleData.today),
                onRefresh = {}, onDismissErrors = {}, onOpenSettings = {},
            )
        }
    }
}

/** A tall canvas so the whole scrolling dashboard fits in one image. */
class FullDashboardScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(screenHeight = 4200),
        theme = "android:Theme.Material.NoActionBar",
    )

    @Test
    fun dashboardFull() = paparazzi.snapshot {
        DevPulseTheme(darkTheme = true) {
            DashboardScreen(state = SampleData.dashboard(), onRefresh = {}, onDismissErrors = {}, onOpenSettings = {})
        }
    }
}

private object SampleData {
    val today: LocalDate = LocalDate.of(2026, 12, 22)

    fun dashboard(): DashboardUiState {
        val random = Random(42)
        val activity = HashMap<LocalDate, Int>()
        for (offset in 0L until 140L) {
            val day = today.minusDays(offset)
            val active = offset < 23 || random.nextFloat() < 0.7f
            if (active) activity[day] = 1 + random.nextInt(11)
        }
        var rating = 1210
        val points = (0 until 18).map { i ->
            rating += 25 + random.nextInt(70) - 40
            RatingPoint("Codeforces Round #${900 + i}", 1_700_000_000L + i * 1_209_600L, rating)
        }
        val now = System.currentTimeMillis() - 5 * 60 * 1000
        return DashboardUiState(
            loaded = true,
            hasHandles = true,
            today = today,
            streak = StreakCalculator.compute(activity, today),
            activity = activity,
            rating = points,
            lastSyncedMillis = now,
            snapshots = listOf(
                PlatformSnapshot(
                    Platform.CODEFORCES, "demo_user", "${points.last().rating} rating", "Specialist",
                    listOf(Metric("Max", points.maxOf { it.rating }.toString()), Metric("Solved", "318"), Metric("Contests", "18")),
                    now,
                ),
                PlatformSnapshot(
                    Platform.GITHUB, "demo_user", "24 repos", "Demo User",
                    listOf(Metric("Stars", "86"), Metric("Followers", "41"), Metric("Top language", "Kotlin")),
                    now,
                ),
                PlatformSnapshot(
                    Platform.LEETCODE, "demo_user", "412 solved", "Global rank #98,231",
                    listOf(Metric("Easy", "160"), Metric("Medium", "210"), Metric("Hard", "42"), Metric("Contest", "1712")),
                    now,
                ),
            ),
        )
    }
}
