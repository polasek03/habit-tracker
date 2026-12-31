package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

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

    fun completionsInCurrentWeek(
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY
    ): Int {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val weekEnd = weekStart.plusDays(6)
        return completedDates.count { !it.isBefore(weekStart) && !it.isAfter(weekEnd) }
    }

    fun calculateWeeklyStreaks(
        weeklyTarget: Int,
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY
    ): StreakStats {
        if (weeklyTarget <= 0 || completedDates.isEmpty()) {
            return StreakStats(currentStreak = 0, longestStreak = 0)
        }

        val countsByWeek = completedDates
            .groupingBy { date -> date.with(TemporalAdjusters.previousOrSame(weekStartDay)) }
            .eachCount()

        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))

        // Current streak: grace period for the current in-progress week.
        var cursor = currentWeekStart
        if ((countsByWeek[cursor] ?: 0) < weeklyTarget) {
            cursor = cursor.minusWeeks(1)
        }

        var currentStreak = 0
        while ((countsByWeek[cursor] ?: 0) >= weeklyTarget) {
            currentStreak++
            cursor = cursor.minusWeeks(1)
        }

        // Longest streak: walk forward week-by-week.
        val earliestWeek = countsByWeek.keys.min()
        val endWeek = maxOf(countsByWeek.keys.max(), currentWeekStart)
        var longestStreak = 0
        var run = 0
        var week = earliestWeek
        while (!week.isAfter(endWeek)) {
            if ((countsByWeek[week] ?: 0) >= weeklyTarget) {
                run++
                if (run > longestStreak) {
                    longestStreak = run
                }
            } else {
                run = 0
            }
            week = week.plusWeeks(1)
        }

        return StreakStats(
            currentStreak = currentStreak,
            longestStreak = longestStreak
        )
    }

    fun calculateQuitStreaks(
        createdAt: LocalDate,
        slipDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): StreakStats {
        if (createdAt.isAfter(today)) {
            return StreakStats(currentStreak = 0, longestStreak = 0)
        }

        var longest = 0
        var run = 0
        var day = createdAt
        while (!day.isAfter(today)) {
            if (day in slipDates) {
                run = 0
            } else {
                run++
                if (run > longest) {
                    longest = run
                }
            }
            day = day.plusDays(1)
        }

        return StreakStats(
            currentStreak = run,
            longestStreak = longest
        )
    }

    fun calculateStreaks(
        habit: Habit,
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
        slipDates: Set<LocalDate> = emptySet()
    ): StreakStats {
        if (habit.type == HabitType.QUIT) {
            return calculateQuitStreaks(habit.createdAt, slipDates, today)
        }
        if (habit.weeklyTarget != null) {
            return calculateWeeklyStreaks(habit.weeklyTarget, completedDates, today, weekStartDay)
        }
        return calculateStreaks(habit.scheduledDays, completedDates, today)
    }
}
