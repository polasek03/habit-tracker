package com.example.habit_tracker.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.habit_tracker.domain.logic.ReminderTimeCalculator
import com.example.habit_tracker.domain.model.Habit

class AlarmManagerReminderScheduler(
    private val context: Context
) : ReminderScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun scheduleReminder(habit: Habit) {
        if (habit.id <= 0L || habit.isArchived || habit.reminderTime == null) {
            cancelReminder(habit.id)
            return
        }

        val nextTrigger = ReminderTimeCalculator.nextTriggerDateTime(
            scheduledDays = habit.scheduledDays,
            reminderTime = habit.reminderTime
        ) ?: return

        val triggerAtMillis = nextTrigger.toInstant().toEpochMilli()
        val pendingIntent = buildPendingIntent(habit.id)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    override fun cancelReminder(habitId: Long) {
        val pendingIntent = buildPendingIntent(habitId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    override suspend fun rescheduleAllReminders(habits: List<Habit>) {
        habits.forEach { habit ->
            scheduleReminder(habit)
        }
    }

    private fun buildPendingIntent(habitId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
