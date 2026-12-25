package com.example.habit_tracker.domain.logic

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Immutable
data class MonthlyCompletionBar(
    val yearMonth: YearMonth,
    val label: String,
    val completedCount: Int,
    val scheduledCount: Int
)

object MonthlyStatsCalculator {

    fun calculateLastMonths(
        scheduledDays: Set<DayOfWeek>,
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        monthsCount: Int = 6
    ): List<MonthlyCompletionBar> {
        if (monthsCount <= 0) return emptyList()

        val currentMonth = YearMonth.from(today)
        val locale = Locale.getDefault()

        return ((monthsCount - 1) downTo 0).map { offset ->
            val ym = currentMonth.minusMonths(offset.toLong())
            val startDay = ym.atDay(1)
            val endDay = minOf(ym.atEndOfMonth(), today)

            var completedCount = 0
            var scheduledCount = 0
            var day = startDay
            while (!day.isAfter(endDay)) {
                if (day in completedDates) {
                    completedCount++
                }
                if (ScheduleUtils.isScheduledOn(scheduledDays, day)) {
                    scheduledCount++
                }
                day = day.plusDays(1)
            }

            MonthlyCompletionBar(
                yearMonth = ym,
                label = ym.month.getDisplayName(TextStyle.SHORT, locale),
                completedCount = completedCount,
                scheduledCount = scheduledCount
            )
        }
    }
}
