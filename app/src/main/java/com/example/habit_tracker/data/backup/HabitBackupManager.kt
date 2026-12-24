package com.example.habit_tracker.data.backup

import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.HabitRepository

class HabitBackupManager(
    private val habitRepository: HabitRepository,
    private val reminderScheduler: ReminderScheduler
) {

    suspend fun exportJson(): String {
        val habits = habitRepository.getAllHabitsOnce()
        val logs = habitRepository.getAllLogsOnce()
        return HabitBackupSerializer.toJson(habits = habits, logs = logs)
    }

    suspend fun importJson(json: String): BackupSummary {
        val payload = HabitBackupSerializer.fromJson(json)
        val idMapping = mutableMapOf<Long, Long>()
        var insertedHabitsCount = 0

        payload.habits.forEach { habit ->
            val oldId = habit.id
            val newId = habitRepository.createHabit(habit.copy(id = 0L))
            idMapping[oldId] = newId
            insertedHabitsCount++
        }

        var insertedLogsCount = 0
        payload.logs.forEach { log ->
            val mappedHabitId = idMapping[log.habitId] ?: return@forEach
            habitRepository.insertLogDirect(log.copy(id = 0L, habitId = mappedHabitId))
            insertedLogsCount++
        }

        reminderScheduler.rescheduleAllReminders(habitRepository.getActiveHabitsOnce())

        return BackupSummary(
            habitsCount = insertedHabitsCount,
            logsCount = insertedLogsCount
        )
    }
}
