package com.example.habit_tracker.domain.logic

import java.time.DayOfWeek
import java.time.LocalDate

data class StreakStats(
    val currentStreak: Int,
    val longestStreak: Int
)

object StreakCalculator {

    fun calculateStreaks(
        scheduledDays: Set<DayOfWeek>,
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): StreakStats {
        if (scheduledDays.isEmpty() || completedDates.isEmpty()) {
            return StreakStats(currentStreak = 0, longestStreak = 0)
        }

        val earliest = completedDates.min()
        val latest = completedDates.max()

        // Current streak: grant a grace period if today is scheduled and not yet completed.
        var cursor = today
        if (ScheduleUtils.isScheduledOn(scheduledDays, cursor) && cursor !in completedDates) {
            cursor = cursor.minusDays(1)
        }

        var currentStreak = 0
        while (!cursor.isBefore(earliest)) {
            if (ScheduleUtils.isScheduledOn(scheduledDays, cursor)) {
                if (cursor in completedDates) {
                    currentStreak++
                } else {
                    break
                }
            }
            cursor = cursor.minusDays(1)
        }

        // Longest streak: scan forward across all dates from earliest to max(latest, today).
        val end = if (latest.isAfter(today)) latest else today
        var longestStreak = 0
        var run = 0
        var day = earliest
        while (!day.isAfter(end)) {
            if (ScheduleUtils.isScheduledOn(scheduledDays, day)) {
                if (day in completedDates) {
                    run++
                    if (run > longestStreak) {
                        longestStreak = run
                    }
                } else {
                    run = 0
                }
            }
            day = day.plusDays(1)
        }

        return StreakStats(
            currentStreak = currentStreak,
            longestStreak = longestStreak
        )
    }
}
