package com.example.habit_tracker.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.habit_tracker.MainActivity
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.mapper.toDomain
import com.example.habit_tracker.domain.logic.HeatmapCalculator
import com.example.habit_tracker.domain.logic.StreakCalculator
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class HeatmapWidgetData(
    val habit: Habit,
    val streakLabel: String,
    val isCompletedToday: Boolean,
    val bitmap: Bitmap
)

class HabitHeatmapWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        val selectedId = prefs[SelectedHabitIdKey] ?: -1L

        val data = withContext(Dispatchers.IO) {
            val db = HabitTrackerDatabase.getInstance(context)
            val today = LocalDate.now()
            val activeHabits = db.habitDao().getActiveHabitsOnce().map { it.toDomain() }
            val habit = activeHabits.firstOrNull { it.id == selectedId }
                ?: activeHabits.firstOrNull()
                ?: return@withContext null

            val startEpochDay = today.minusWeeks(17).toEpochDay()
            val logs = db.habitLogDao()
                .observeLogsForHabit(habit.id)
                .first()
                .filter { it.dateEpochDay >= startEpochDay }
                .map { it.toDomain() }

            val completedDates = logs.filter { it.isCompleted }.map { it.date }.toSet()
            val streak = StreakCalculator.calculateStreaks(habit, completedDates, today)
            val streakUnit = if (habit.weeklyTarget != null) "w" else "d"

            val heatmap = if (habit.type == HabitType.MEASURABLE) {
                val valuesByDate = logs.associate { it.date to it.completedValue }
                HeatmapCalculator.buildMeasurableHabitHeatmap(
                    valuesByDate = valuesByDate,
                    targetValue = habit.targetValue,
                    today = today,
                    weeksCount = 16
                )
            } else {
                HeatmapCalculator.buildHabitHeatmap(
                    completedDates = completedDates,
                    today = today,
                    weeksCount = 16
                )
            }

            val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val emptyColorArgb = if (isDark) 0xFF2E3440.toInt() else 0xFFE5E9F0.toInt()
            val todayBorderArgb = if (isDark) 0xFFE6EDF3.toInt() else 0xFF1F2937.toInt()

            val bitmap = HeatmapBitmapRenderer.renderHabitHeatmapBitmap(
                grid = heatmap,
                habitColorArgb = habit.colorHex.toInt(),
                emptyColorArgb = emptyColorArgb,
                todayBorderArgb = todayBorderArgb,
                today = today,
                weeksToShow = 16
            )

            HeatmapWidgetData(
                habit = habit,
                streakLabel = "${streak.currentStreak}$streakUnit",
                isCompletedToday = today in completedDates,
                bitmap = bitmap
            )
        }

        provideContent {
            GlanceTheme {
                HabitHeatmapWidgetContent(data = data)
            }
        }
    }

    companion object {
        val SelectedHabitIdKey = longPreferencesKey("selected_habit_id")
    }
}

@Composable
private fun HabitHeatmapWidgetContent(data: HeatmapWidgetData?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
    ) {
        if (data == null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No active habits",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                )
            }
            return@Column
        }

        val habit = data.habit
        val toggleAction = actionRunCallback<ToggleHabitWidgetAction>(
            actionParametersOf(ToggleHabitWidgetAction.HabitIdKey to habit.id)
        )

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = habit.name,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = data.streakLabel,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Box(
                modifier = GlanceModifier
                    .size(26.dp)
                    .cornerRadius(7.dp)
                    .background(
                        if (data.isCompletedToday) {
                            ColorProvider(Color(habit.colorHex))
                        } else {
                            GlanceTheme.colors.secondaryContainer
                        }
                    )
                    .clickable(toggleAction),
                contentAlignment = Alignment.Center
            ) {
                val glyph = when {
                    data.isCompletedToday -> "✓"
                    habit.type == HabitType.MEASURABLE -> "+"
                    else -> ""
                }
                if (glyph.isNotEmpty()) {
                    Text(
                        text = glyph,
                        style = TextStyle(
                            color = if (data.isCompletedToday) {
                                ColorProvider(Color.White)
                            } else {
                                GlanceTheme.colors.onSecondaryContainer
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Image(
            provider = ImageProvider(data.bitmap),
            contentDescription = "${habit.name} heatmap",
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .clickable(actionStartActivity<MainActivity>())
        )
    }
}
