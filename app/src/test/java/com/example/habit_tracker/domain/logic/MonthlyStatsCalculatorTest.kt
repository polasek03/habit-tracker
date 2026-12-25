package com.example.habit_tracker.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class MonthlyStatsCalculatorTest {

    @Test
    fun calculateLastMonths_returnsExactMonthsCountInChronologicalOrderEndingWithToday() {
        val today = LocalDate.of(2026, 12, 24)

        val defaultBars = MonthlyStatsCalculator.calculateLastMonths(
            scheduledDays = DayOfWeek.entries.toSet(),
            completedDates = emptySet(),
            today = today
        )

        assertEquals(6, defaultBars.size)
        assertEquals(
            listOf(
                YearMonth.of(2026, 7),
                YearMonth.of(2026, 8),
                YearMonth.of(2026, 9),
                YearMonth.of(2026, 10),
                YearMonth.of(2026, 11),
                YearMonth.of(2026, 12)
            ),
            defaultBars.map { it.yearMonth }
        )

        val threeMonthBars = MonthlyStatsCalculator.calculateLastMonths(
            scheduledDays = DayOfWeek.entries.toSet(),
            completedDates = emptySet(),
            today = today,
            monthsCount = 3
        )
        assertEquals(3, threeMonthBars.size)
        assertEquals(
            listOf(
                YearMonth.of(2026, 10),
                YearMonth.of(2026, 11),
                YearMonth.of(2026, 12)
            ),
            threeMonthBars.map { it.yearMonth }
        )
    }

    @Test
    fun calculateLastMonths_countsMwfScheduledAndCompletedAndClampsCurrentMonthToToday() {
        val today = LocalDate.of(2026, 12, 24) // Thursday
        val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val completedDates = setOf(
            // November 2026 (3 completed)
            LocalDate.of(2026, 11, 2),
            LocalDate.of(2026, 11, 6),
            LocalDate.of(2026, 11, 30),
            // December 2026 up to today (4 completed)
            LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 18),
            LocalDate.of(2026, 12, 23),
            // Future date after today must be excluded
            LocalDate.of(2026, 12, 25)
        )

        val bars = MonthlyStatsCalculator.calculateLastMonths(
            scheduledDays = mwf,
            completedDates = completedDates,
            today = today,
            monthsCount = 6
        )

        val novBar = bars.first { it.yearMonth == YearMonth.of(2026, 11) }
        val decBar = bars.first { it.yearMonth == YearMonth.of(2026, 12) }

        assertEquals(13, novBar.scheduledCount)
        assertEquals(3, novBar.completedCount)
        assertEquals(10, decBar.scheduledCount)
        assertEquals(4, decBar.completedCount)
    }

    @Test
    fun calculateLastMonths_emptyScheduledDaysAndCompletedDates_returnsZeros() {
        val today = LocalDate.of(2026, 12, 24)

        val bars = MonthlyStatsCalculator.calculateLastMonths(
            scheduledDays = emptySet(),
            completedDates = emptySet(),
            today = today,
            monthsCount = 6
        )

        assertEquals(6, bars.size)
        assertTrue(bars.all { it.scheduledCount == 0 && it.completedCount == 0 })
    }
}
