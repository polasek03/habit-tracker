package com.example.habit_tracker.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StreakCalculatorTest {

    private val allDays = DayOfWeek.entries.toSet()
    private val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    @Test
    fun `empty scheduledDays returns zero streaks`() {
        val completed = setOf(LocalDate.of(2025, 1, 10))

        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = emptySet(),
            completedDates = completed,
            today = LocalDate.of(2025, 1, 10)
        )

        assertEquals(StreakStats(currentStreak = 0, longestStreak = 0), stats)
    }

    @Test
    fun `empty completedDates returns zero streaks`() {
        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = allDays,
            completedDates = emptySet(),
            today = LocalDate.of(2025, 1, 10)
        )

        assertEquals(StreakStats(currentStreak = 0, longestStreak = 0), stats)
    }

    @Test
    fun `daily consecutive streak ending today counts all completed days`() {
        val today = LocalDate.of(2025, 1, 10)
        val completed = setOf(
            today.minusDays(4),
            today.minusDays(3),
            today.minusDays(2),
            today.minusDays(1),
            today
        )

        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = allDays,
            completedDates = completed,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 5, longestStreak = 5), stats)
    }

    @Test
    fun `today uncompleted grace period preserves current streak from yesterday`() {
        val today = LocalDate.of(2025, 1, 10)
        val completed = setOf(
            today.minusDays(3),
            today.minusDays(2),
            today.minusDays(1)
        )

        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = allDays,
            completedDates = completed,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 3, longestStreak = 3), stats)
    }

    @Test
    fun `weekday specific streak skips unscheduled days without breaking`() {
        // 2025-01-06 Mon, 08 Wed, 10 Fri, 13 Mon, 15 Wed
        val wednesdayToday = LocalDate.of(2025, 1, 15)
        val completed = setOf(
            LocalDate.of(2025, 1, 6),  // Mon
            LocalDate.of(2025, 1, 8),  // Wed
            LocalDate.of(2025, 1, 10), // Fri
            LocalDate.of(2025, 1, 13), // Mon
            LocalDate.of(2025, 1, 15)  // Wed
        )

        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = mwf,
            completedDates = completed,
            today = wednesdayToday
        )

        assertEquals(StreakStats(currentStreak = 5, longestStreak = 5), stats)
    }

    @Test
    fun `broken streak on missed scheduled day resets current and retains longest`() {
        val today = LocalDate.of(2025, 1, 10)
        val completed = setOf(
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 1, 2),
            LocalDate.of(2025, 1, 3),
            LocalDate.of(2025, 1, 4),
            // missed 2025-01-05, 06, 07, 08, 09, 10
        )

        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = allDays,
            completedDates = completed,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 0, longestStreak = 4), stats)
    }

    @Test
    fun `longest streak retains historical peak longer than current streak`() {
        val today = LocalDate.of(2025, 1, 15)
        val completed = setOf(
            // Earlier 6-day run
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 1, 2),
            LocalDate.of(2025, 1, 3),
            LocalDate.of(2025, 1, 4),
            LocalDate.of(2025, 1, 5),
            LocalDate.of(2025, 1, 6),
            // Gap on Jan 7-12
            // Current 3-day run ending today
            LocalDate.of(2025, 1, 13),
            LocalDate.of(2025, 1, 14),
            LocalDate.of(2025, 1, 15)
        )

        val stats = StreakCalculator.calculateStreaks(
            scheduledDays = allDays,
            completedDates = completed,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 3, longestStreak = 6), stats)
    }
}
