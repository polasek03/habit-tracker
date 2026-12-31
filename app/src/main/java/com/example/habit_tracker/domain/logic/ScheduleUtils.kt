package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import java.time.DayOfWeek
import java.time.LocalDate

object ScheduleUtils {

    fun daysToBitmask(days: Set<DayOfWeek>): Int {
        var mask = 0
        for (day in days) {
            mask = mask or (1 shl (day.value - 1))
        }
        return mask
    }

    fun bitmaskToDays(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filterTo(linkedSetOf()) { day ->
            (mask and (1 shl (day.value - 1))) != 0
        }

    fun isScheduledOn(habit: Habit, date: LocalDate): Boolean =
        if (habit.weeklyTarget != null) true else isScheduledOn(habit.scheduledDays, date)

    fun isScheduledOn(scheduledDays: Set<DayOfWeek>, date: LocalDate): Boolean =
        date.dayOfWeek in scheduledDays

    fun daysUntilNextScheduled(habit: Habit, today: LocalDate): Int {
        if (isScheduledOn(habit, today)) return 0
        for (offset in 1..7) {
            if (today.plusDays(offset.toLong()).dayOfWeek in habit.scheduledDays) {
                return offset
            }
        }
        return 8
    }

    fun sortHabits(
        habits: List<Habit>,
        sortMode: HabitSortMode,
        today: LocalDate
    ): List<Habit> = when (sortMode) {
        HabitSortMode.CUSTOM_ORDER -> habits.sortedWith(
            compareBy<Habit> { it.sortOrder }.thenBy { it.id }
        )
        HabitSortMode.SCHEDULE_NEAREST -> habits.sortedWith(
            compareBy<Habit> { daysUntilNextScheduled(it, today) }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        )
    }
}
