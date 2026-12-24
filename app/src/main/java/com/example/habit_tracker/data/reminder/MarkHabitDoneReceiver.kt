package com.example.habit_tracker.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import com.example.habit_tracker.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class MarkHabitDoneReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val habitId = intent.getLongExtra(NotificationHelper.EXTRA_HABIT_ID, -1L)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (habitId > 0L) {
                    val db = HabitTrackerDatabase.getInstance(context)
                    val today = LocalDate.now()
                    val existingLog = db.habitLogDao().getLogForHabitAndDate(habitId, today.toEpochDay())
                    if (existingLog?.isCompleted != true) {
                        db.habitLogDao().upsertLog(
                            HabitLogEntity(
                                habitId = habitId,
                                dateEpochDay = today.toEpochDay(),
                                completedValue = 1.0,
                                isCompleted = true,
                                completedAtEpochMillis = System.currentTimeMillis()
                            )
                        )
                    }
                    NotificationHelper.cancelHabitNotification(context, habitId)
                    WidgetUpdater.refreshHabitWidgets(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
