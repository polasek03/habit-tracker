package com.example.habit_tracker.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import com.example.habit_tracker.domain.model.HabitType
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
        val updated = withContext(Dispatchers.IO) {
            val db = HabitTrackerDatabase.getInstance(context)
            val habit = db.habitDao().getHabitByIdOnce(habitId) ?: return@withContext false
            val habitLogDao = db.habitLogDao()
            val todayEpochDay = LocalDate.now().toEpochDay()
            val existing = habitLogDao.getLogForHabitAndDate(habitId, todayEpochDay)
            if (habit.type == HabitType.MEASURABLE.name) {
                val newVal = (existing?.completedValue ?: 0.0) + 1.0
                habitLogDao.upsertLog(
                    HabitLogEntity(
                        id = existing?.id ?: 0L,
                        habitId = habitId,
                        dateEpochDay = todayEpochDay,
                        completedValue = newVal,
                        isCompleted = newVal >= habit.targetValue,
                        note = existing?.note ?: "",
                        completedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            } else if (existing != null && existing.isCompleted) {
                habitLogDao.deleteLog(habitId, todayEpochDay)
            } else {
                habitLogDao.upsertLog(
                    HabitLogEntity(
                        id = existing?.id ?: 0L,
                        habitId = habitId,
                        dateEpochDay = todayEpochDay,
                        completedValue = 1.0,
                        isCompleted = true,
                        note = existing?.note ?: "",
                        completedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }
            true
        }
        if (updated) {
            WidgetUpdater.refreshHabitWidgets(context)
        }
    }

    companion object {
        val HabitIdKey = ActionParameters.Key<Long>("habit_id")
    }
}
