package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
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
}
