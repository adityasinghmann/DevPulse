package io.github.adityasinghmann.devpulse.domain

import java.time.LocalDate

/**
 * Turns a day -> activity-count map into streak numbers.
 *
 * A streak is still "alive" if the last active day is yesterday: the user has until midnight
 * to keep it going, which is exactly when the evening reminder fires.
 */
object StreakCalculator {

    fun compute(activity: Map<LocalDate, Int>, today: LocalDate): StreakStats {
        val active = activity.filterValues { it > 0 }.keys
        if (active.isEmpty()) return StreakStats()

        val anchor = when {
            today in active -> today
            today.minusDays(1) in active -> today.minusDays(1)
            else -> null
        }
        var current = 0
        if (anchor != null) {
            var day: LocalDate = anchor
            while (day in active) {
                current++
                day = day.minusDays(1)
            }
        }

        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in active.sorted()) {
            run = if (previous != null && previous.plusDays(1) == day) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }

        return StreakStats(
            current = current,
            longest = longest,
            activeDays = active.size,
            today = activity[today] ?: 0,
        )
    }

    /** Merges per-platform activity by summing counts for the same day. */
    fun merge(vararg sources: Map<LocalDate, Int>): Map<LocalDate, Int> {
        val result = HashMap<LocalDate, Int>()
        for (source in sources) {
            for ((day, count) in source) result[day] = (result[day] ?: 0) + count
        }
        return result
    }
}
