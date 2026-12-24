package com.example.habit_tracker.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.mapper.toDomain
import com.example.habit_tracker.domain.logic.ScheduleUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (habitId > 0L) {
                    val db = HabitTrackerDatabase.getInstance(context)
                    val entity = db.habitDao().getHabitByIdOnce(habitId)
                    if (entity != null && !entity.isArchived && entity.reminderMinutesOfDay != null) {
                        val habit = entity.toDomain()
                        val today = LocalDate.now()
                        val isScheduledToday = ScheduleUtils.isScheduledOn(habit, today)
                        val isCompletedToday = db.habitLogDao()
                            .getLogForHabitAndDate(habitId, today.toEpochDay())
                            ?.isCompleted == true

                        if (isScheduledToday && !isCompletedToday) {
                            NotificationHelper.showHabitReminderNotification(context, habit)
                        }

                        AlarmManagerReminderScheduler(context).scheduleReminder(habit)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
