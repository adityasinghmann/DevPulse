package io.github.adityasinghmann.devpulse.domain

import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 12, 21)

    private fun daysAgo(vararg offsets: Long, count: Int = 1): Map<LocalDate, Int> =
        offsets.associate { today.minusDays(it) to count }

    @Test
    fun `empty activity gives zero everything`() {
        assertEquals(StreakStats(), StreakCalculator.compute(emptyMap(), today))
    }

    @Test
    fun `streak counts back from today`() {
        val stats = StreakCalculator.compute(daysAgo(0, 1, 2), today)
        assertEquals(3, stats.current)
        assertEquals(1, stats.today)
    }

    @Test
    fun `streak ending yesterday is still alive`() {
        val stats = StreakCalculator.compute(daysAgo(1, 2, 3, 4), today)
        assertEquals(4, stats.current)
        assertEquals(0, stats.today)
    }

    @Test
    fun `gap of two days breaks the streak`() {
        val stats = StreakCalculator.compute(daysAgo(2, 3, 4), today)
        assertEquals(0, stats.current)
        assertEquals(3, stats.longest)
    }

    @Test
    fun `zero-count days are not active`() {
        val activity = daysAgo(0, 2) + (today.minusDays(1) to 0)
        val stats = StreakCalculator.compute(activity, today)
        assertEquals(1, stats.current)
        assertEquals(2, stats.activeDays)
    }

    @Test
    fun `longest streak picks the best run`() {
        val stats = StreakCalculator.compute(daysAgo(0, 10, 11, 12, 13, 14, 20, 21), today)
        assertEquals(5, stats.longest)
        assertEquals(1, stats.current)
        assertEquals(8, stats.activeDays)
    }

    @Test
    fun `longest streak spans a month boundary`() {
        val activity = (0L..40L).associate { LocalDate.of(2026, 1, 20).plusDays(it) to 1 }
        assertEquals(41, StreakCalculator.compute(activity, today).longest)
    }

    @Test
    fun `merge sums counts across platforms`() {
        val merged = StreakCalculator.merge(daysAgo(0, 1, count = 2), daysAgo(0, count = 3))
        assertEquals(5, merged[today])
        assertEquals(2, merged[today.minusDays(1)])
    }
}
