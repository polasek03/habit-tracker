package com.example.habit_tracker.domain.logic

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

object ReminderTimeCalculator {
    fun nextTriggerDateTime(
        scheduledDays: Set<DayOfWeek>,
        reminderTime: LocalTime,
        now: ZonedDateTime = ZonedDateTime.now()
    ): ZonedDateTime? {
        if (scheduledDays.isEmpty()) return null
        for (offset in 0L..7L) {
            val date = now.toLocalDate().plusDays(offset)
            if (date.dayOfWeek in scheduledDays) {
                val candidate = date.atTime(reminderTime).atZone(now.zone)
                if (candidate.isAfter(now)) {
                    return candidate
                }
            }
        }
        return null
    }
}
