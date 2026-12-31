package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.toQuitDayState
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

    @Test
    fun `completionsInCurrentWeek respects Monday vs Sunday week start`() {
        // 2026-12-20 is Sunday, 2026-12-21 is Monday, 2026-12-24 is Thursday
        val sunday = LocalDate.of(2026, 12, 20)
        val monday = LocalDate.of(2026, 12, 21)
        val wednesday = LocalDate.of(2026, 12, 23)
        val today = LocalDate.of(2026, 12, 24) // Thursday
        val completed = setOf(sunday, monday, wednesday)

        val mondayStartCount = StreakCalculator.completionsInCurrentWeek(
            completedDates = completed,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val sundayStartCount = StreakCalculator.completionsInCurrentWeek(
            completedDates = completed,
            today = today,
            weekStartDay = DayOfWeek.SUNDAY
        )

        assertEquals(2, mondayStartCount)
        assertEquals(3, sundayStartCount)
    }

    @Test
    fun `calculateWeeklyStreaks returns zero for empty completedDates or zero target`() {
        val today = LocalDate.of(2026, 12, 24)
        val completed = setOf(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22))

        assertEquals(
            StreakStats(currentStreak = 0, longestStreak = 0),
            StreakCalculator.calculateWeeklyStreaks(
                weeklyTarget = 2,
                completedDates = emptySet(),
                today = today
            )
        )
        assertEquals(
            StreakStats(currentStreak = 0, longestStreak = 0),
            StreakCalculator.calculateWeeklyStreaks(
                weeklyTarget = 0,
                completedDates = completed,
                today = today
            )
        )
    }

    @Test
    fun `calculateWeeklyStreaks counts consecutive weeks meeting target`() {
        // Weeks starting Monday: Dec 7, Dec 14, Dec 21 (current week, today = Thu Dec 24)
        val today = LocalDate.of(2026, 12, 24)
        val completed = setOf(
            // Week of Dec 7: 3 completions
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 9),
            LocalDate.of(2026, 12, 11),
            // Week of Dec 14: 3 completions
            LocalDate.of(2026, 12, 14),
            LocalDate.of(2026, 12, 16),
            LocalDate.of(2026, 12, 18),
            // Week of Dec 21: 3 completions
            LocalDate.of(2026, 12, 21),
            LocalDate.of(2026, 12, 22),
            LocalDate.of(2026, 12, 24)
        )

        val stats = StreakCalculator.calculateWeeklyStreaks(
            weeklyTarget = 3,
            completedDates = completed,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )

        assertEquals(StreakStats(currentStreak = 3, longestStreak = 3), stats)
    }

    @Test
    fun `calculateWeeklyStreaks grants grace period for current in-progress week`() {
        val today = LocalDate.of(2026, 12, 24) // Thursday of week Dec 21
        val completed = setOf(
            // Week of Dec 7: 2 completions
            LocalDate.of(2026, 12, 8),
            LocalDate.of(2026, 12, 10),
            // Week of Dec 14: 2 completions
            LocalDate.of(2026, 12, 15),
            LocalDate.of(2026, 12, 17),
            // Week of Dec 21 (in progress): only 1 completion so far
            LocalDate.of(2026, 12, 21)
        )

        val stats = StreakCalculator.calculateWeeklyStreaks(
            weeklyTarget = 2,
            completedDates = completed,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )

        assertEquals(StreakStats(currentStreak = 2, longestStreak = 2), stats)
    }

    @Test
    fun `calculateWeeklyStreaks missed week resets current streak and preserves longest`() {
        val today = LocalDate.of(2026, 12, 24) // Thursday of week Dec 21
        val completed = setOf(
            // Week of Nov 23: met (2)
            LocalDate.of(2026, 11, 23),
            LocalDate.of(2026, 11, 25),
            // Week of Nov 30: met (2)
            LocalDate.of(2026, 11, 30),
            LocalDate.of(2026, 12, 2),
            // Week of Dec 7: met (2)
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 9),
            // Week of Dec 14: missed (0 completions)
            // Week of Dec 21 (current): met (2)
            LocalDate.of(2026, 12, 21),
            LocalDate.of(2026, 12, 23)
        )

        val stats = StreakCalculator.calculateWeeklyStreaks(
            weeklyTarget = 2,
            completedDates = completed,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )

        assertEquals(StreakStats(currentStreak = 1, longestStreak = 3), stats)
    }

    @Test
    fun `calculateQuitStreaks clean every day since createdAt counts inclusive days`() {
        val createdAt = LocalDate.of(2026, 12, 20)
        val today = LocalDate.of(2026, 12, 24) // 5 days inclusive: 20, 21, 22, 23, 24

        val stats = StreakCalculator.calculateQuitStreaks(
            createdAt = createdAt,
            slipDates = emptySet(),
            today = today
        )

        assertEquals(StreakStats(currentStreak = 5, longestStreak = 5), stats)
    }

    @Test
    fun `calculateQuitStreaks earlier slip resets currentStreak while preserving longestStreak`() {
        val createdAt = LocalDate.of(2026, 12, 10)
        val today = LocalDate.of(2026, 12, 20)
        // Dec 10..15 = 6 clean days, Dec 16 = slip, Dec 17..20 = 4 clean days
        val slipDates = setOf(LocalDate.of(2026, 12, 16))

        val stats = StreakCalculator.calculateQuitStreaks(
            createdAt = createdAt,
            slipDates = slipDates,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 4, longestStreak = 6), stats)
    }

    @Test
    fun `calculateQuitStreaks slip today sets currentStreak to zero and retains earlier run`() {
        val createdAt = LocalDate.of(2026, 12, 15)
        val today = LocalDate.of(2026, 12, 20)
        // Dec 15..19 = 5 clean days, Dec 20 (today) = slip
        val slipDates = setOf(today)

        val stats = StreakCalculator.calculateQuitStreaks(
            createdAt = createdAt,
            slipDates = slipDates,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 0, longestStreak = 5), stats)
    }

    @Test
    fun `calculateQuitStreaks createdAt after today returns zero streaks`() {
        val today = LocalDate.of(2026, 12, 24)
        val createdAt = today.plusDays(1)

        val stats = StreakCalculator.calculateQuitStreaks(
            createdAt = createdAt,
            slipDates = emptySet(),
            today = today
        )

        assertEquals(StreakStats(currentStreak = 0, longestStreak = 0), stats)
    }

    @Test
    fun `calculateQuitStreaks resisted days not in slipDates preserve clean streak`() {
        val createdAt = LocalDate.of(2026, 12, 18)
        val today = LocalDate.of(2026, 12, 24) // 7 days inclusive: 18..24
        val resistedLogs = listOf(
            HabitLog(
                id = 1L,
                habitId = 1L,
                date = LocalDate.of(2026, 12, 20),
                completedValue = 2.0,
                isCompleted = true
            ),
            HabitLog(
                id = 2L,
                habitId = 1L,
                date = LocalDate.of(2026, 12, 23),
                completedValue = 2.0,
                isCompleted = true
            )
        )
        val slipDates = resistedLogs
            .filter { it.toQuitDayState() == QuitDayState.SLIPPED }
            .map { it.date }
            .toSet()

        val stats = StreakCalculator.calculateQuitStreaks(
            createdAt = createdAt,
            slipDates = slipDates,
            today = today
        )

        assertEquals(StreakStats(currentStreak = 7, longestStreak = 7), stats)
    }
}
