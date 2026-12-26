package com.example.habit_tracker.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun refreshHabitWidgets(context: Context) {
        runCatching {
            HabitChecklistWidget().updateAll(context)
        }
        runCatching {
            HabitHeatmapWidget().updateAll(context)
        }
    }
}
