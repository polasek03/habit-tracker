package com.example.habit_tracker.data.reminder

import com.example.habit_tracker.domain.model.Habit

interface ReminderScheduler {
    fun scheduleReminder(habit: Habit)
    fun cancelReminder(habitId: Long)
    suspend fun rescheduleAllReminders(habits: List<Habit>)
}

object NoOpReminderScheduler : ReminderScheduler {
    override fun scheduleReminder(habit: Habit) = Unit
    override fun cancelReminder(habitId: Long) = Unit
    override suspend fun rescheduleAllReminders(habits: List<Habit>) = Unit
}
