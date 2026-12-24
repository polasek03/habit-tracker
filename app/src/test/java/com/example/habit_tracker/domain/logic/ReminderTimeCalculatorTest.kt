package com.example.habit_tracker.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val allDays = DayOfWeek.entries.toSet()

    @Test
    fun nextTriggerDateTime_dailyHabitBeforeReminderTime_triggersToday() {
        val reminderTime = LocalTime.of(9, 0)
        val now = ZonedDateTime.of(2026, 12, 24, 8, 0, 0, 0, zone) // Thursday

        val next = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = allDays,
            reminderTime = reminderTime,
            now = now
        )

        assertEquals(ZonedDateTime.of(2026, 12, 24, 9, 0, 0, 0, zone), next)
    }

    @Test
    fun nextTriggerDateTime_dailyHabitAtReminderTime_triggersTomorrow() {
        val reminderTime = LocalTime.of(9, 0)
        val now = ZonedDateTime.of(2026, 12, 24, 9, 0, 0, 0, zone) // Thursday

        val next = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = allDays,
            reminderTime = reminderTime,
            now = now
        )

        assertEquals(ZonedDateTime.of(2026, 12, 25, 9, 0, 0, 0, zone), next)
    }

    @Test
    fun nextTriggerDateTime_dailyHabitAfterReminderTime_triggersTomorrow() {
        val reminderTime = LocalTime.of(9, 0)
        val now = ZonedDateTime.of(2026, 12, 24, 10, 30, 0, 0, zone) // Thursday

        val next = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = allDays,
            reminderTime = reminderTime,
            now = now
        )

        assertEquals(ZonedDateTime.of(2026, 12, 25, 9, 0, 0, 0, zone), next)
    }

    @Test
    fun nextTriggerDateTime_monWedFriHabitOnThursday_triggersFriday() {
        val reminderTime = LocalTime.of(7, 30)
        val now = ZonedDateTime.of(2026, 12, 24, 8, 0, 0, 0, zone) // Thursday
        val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

        val next = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = mwf,
            reminderTime = reminderTime,
            now = now
        )

        assertEquals(ZonedDateTime.of(2026, 12, 25, 7, 30, 0, 0, zone), next) // Friday
    }

    @Test
    fun nextTriggerDateTime_singleWeekdayHabitOnSameDayAfterReminderTime_triggersNextWeek() {
        val reminderTime = LocalTime.of(9, 0)
        val now = ZonedDateTime.of(2026, 12, 21, 10, 0, 0, 0, zone) // Monday

        val next = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = setOf(DayOfWeek.MONDAY),
            reminderTime = reminderTime,
            now = now
        )

        assertEquals(ZonedDateTime.of(2026, 12, 28, 9, 0, 0, 0, zone), next) // Next Monday (+7 days)
    }

    @Test
    fun nextTriggerDateTime_emptyScheduledDays_returnsNull() {
        val reminderTime = LocalTime.of(9, 0)
        val now = ZonedDateTime.of(2026, 12, 24, 8, 0, 0, 0, zone)

        val next = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = emptySet(),
            reminderTime = reminderTime,
            now = now
        )

        assertNull(next)
    }
}
