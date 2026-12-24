package com.example.habit_tracker.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ToggleHabitWidgetAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[HabitIdKey] ?: return
        withContext(Dispatchers.IO) {
            val habitLogDao = HabitTrackerDatabase.getInstance(context).habitLogDao()
            val todayEpochDay = LocalDate.now().toEpochDay()
            val existing = habitLogDao.getLogForHabitAndDate(habitId, todayEpochDay)
            if (existing != null && existing.isCompleted) {
                habitLogDao.deleteLog(habitId, todayEpochDay)
            } else {
                habitLogDao.upsertLog(
                    HabitLogEntity(
                        id = existing?.id ?: 0L,
                        habitId = habitId,
                        dateEpochDay = todayEpochDay,
                        completedValue = 1.0,
                        isCompleted = true,
                        completedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }
        }
        HabitChecklistWidget().updateAll(context)
    }

    companion object {
        val HabitIdKey = ActionParameters.Key<Long>("habit_id")
    }
}
