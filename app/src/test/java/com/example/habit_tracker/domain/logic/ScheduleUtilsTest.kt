package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ScheduleUtilsTest {

    @Test
    fun `daysToBitmask and bitmaskToDays round-trip for all 7 days`() {
        val allDays = DayOfWeek.entries.toSet()

        val mask = ScheduleUtils.daysToBitmask(allDays)

        assertEquals(0b1111111, mask)
        assertEquals(allDays, ScheduleUtils.bitmaskToDays(mask))
    }

    @Test
    fun `daysToBitmask and bitmaskToDays round-trip for Mon Wed Fri`() {
        val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

        val mask = ScheduleUtils.daysToBitmask(mwf)

        assertEquals(0b0010101, mask)
        assertEquals(mwf, ScheduleUtils.bitmaskToDays(mask))
    }

    @Test
    fun `daysToBitmask and bitmaskToDays round-trip for single day Sunday`() {
        val sundayOnly = setOf(DayOfWeek.SUNDAY)

        val mask = ScheduleUtils.daysToBitmask(sundayOnly)

        assertEquals(1 shl 6, mask)
        assertEquals(sundayOnly, ScheduleUtils.bitmaskToDays(mask))
    }

    @Test
    fun `daysToBitmask and bitmaskToDays round-trip for empty set`() {
        val empty = emptySet<DayOfWeek>()

        val mask = ScheduleUtils.daysToBitmask(empty)

        assertEquals(0, mask)
        assertEquals(empty, ScheduleUtils.bitmaskToDays(mask))
    }

    @Test
    fun `isScheduledOn with Set matches scheduled and rejects unscheduled weekdays`() {
        val scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val monday = LocalDate.of(2025, 1, 6)
        val tuesday = LocalDate.of(2025, 1, 7)
        val wednesday = LocalDate.of(2025, 1, 8)
        val sunday = LocalDate.of(2025, 1, 12)

        assertTrue(ScheduleUtils.isScheduledOn(scheduledDays, monday))
        assertTrue(ScheduleUtils.isScheduledOn(scheduledDays, wednesday))
        assertFalse(ScheduleUtils.isScheduledOn(scheduledDays, tuesday))
        assertFalse(ScheduleUtils.isScheduledOn(scheduledDays, sunday))
    }

    @Test
    fun `isScheduledOn with Habit matches scheduled and rejects unscheduled weekdays`() {
        val habit = Habit(
            name = "Morning Run",
            scheduledDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
        )
        val tuesday = LocalDate.of(2025, 1, 7)
        val wednesday = LocalDate.of(2025, 1, 8)
        val thursday = LocalDate.of(2025, 1, 9)
        val friday = LocalDate.of(2025, 1, 10)

        assertTrue(ScheduleUtils.isScheduledOn(habit, tuesday))
        assertTrue(ScheduleUtils.isScheduledOn(habit, thursday))
        assertFalse(ScheduleUtils.isScheduledOn(habit, wednesday))
        assertFalse(ScheduleUtils.isScheduledOn(habit, friday))
    }

    @Test
    fun `daysUntilNextScheduled returns 0 when scheduled today`() {
        val monday = LocalDate.of(2025, 1, 6)
        val habit = Habit(
            name = "Workout",
            scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )

        assertEquals(0, ScheduleUtils.daysUntilNextScheduled(habit, monday))
    }

    @Test
    fun `daysUntilNextScheduled returns 1 when scheduled tomorrow`() {
        val monday = LocalDate.of(2025, 1, 6)
        val habit = Habit(
            name = "Reading",
            scheduledDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
        )

        assertEquals(1, ScheduleUtils.daysUntilNextScheduled(habit, monday))
    }

    @Test
    fun `daysUntilNextScheduled returns 2 for weekday-only habit on Saturday`() {
        val saturday = LocalDate.of(2025, 1, 11)
        val habit = Habit(
            name = "Deep Work",
            scheduledDays = setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
            )
        )

        assertEquals(2, ScheduleUtils.daysUntilNextScheduled(habit, saturday))
    }

    @Test
    fun `daysUntilNextScheduled returns 0 for flexible weekly goal habit`() {
        val saturday = LocalDate.of(2025, 1, 11)
        val habit = Habit(
            name = "Gym",
            scheduledDays = setOf(DayOfWeek.MONDAY),
            weeklyTarget = 3
        )

        assertEquals(0, ScheduleUtils.daysUntilNextScheduled(habit, saturday))
    }

    @Test
    fun `sortHabits orders by sortOrder then id in CUSTOM_ORDER mode`() {
        val saturday = LocalDate.of(2025, 1, 11)
        val habitA = Habit(id = 3, name = "A", sortOrder = 1, scheduledDays = setOf(DayOfWeek.SATURDAY))
        val habitB = Habit(id = 1, name = "B", sortOrder = 0, scheduledDays = setOf(DayOfWeek.MONDAY))
        val habitC = Habit(id = 2, name = "C", sortOrder = 1, scheduledDays = setOf(DayOfWeek.SUNDAY))

        val sorted = ScheduleUtils.sortHabits(
            habits = listOf(habitA, habitB, habitC),
            sortMode = HabitSortMode.CUSTOM_ORDER,
            today = saturday
        )

        assertEquals(listOf(1L, 2L, 3L), sorted.map { it.id })
    }

    @Test
    fun `sortHabits orders by nearest scheduled day then sortOrder then id in SCHEDULE_NEAREST mode`() {
        val saturday = LocalDate.of(2025, 1, 11)
        val mondayHabit = Habit(id = 1, name = "Mon", sortOrder = 0, scheduledDays = setOf(DayOfWeek.MONDAY))
        val sundayHabit = Habit(id = 2, name = "Sun", sortOrder = 5, scheduledDays = setOf(DayOfWeek.SUNDAY))
        val todayHabitLaterOrder = Habit(id = 3, name = "SatLate", sortOrder = 2, scheduledDays = setOf(DayOfWeek.SATURDAY))
        val flexibleHabit = Habit(id = 4, name = "Flex", sortOrder = 1, scheduledDays = setOf(DayOfWeek.WEDNESDAY), weeklyTarget = 2)

        val sorted = ScheduleUtils.sortHabits(
            habits = listOf(mondayHabit, sundayHabit, todayHabitLaterOrder, flexibleHabit),
            sortMode = HabitSortMode.SCHEDULE_NEAREST,
            today = saturday
        )

        assertEquals(listOf(4L, 3L, 2L, 1L), sorted.map { it.id })
    }
}
