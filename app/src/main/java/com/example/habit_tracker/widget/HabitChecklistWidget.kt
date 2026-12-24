package com.example.habit_tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.habit_tracker.MainActivity
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.mapper.toDomain
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class WidgetHabitItem(
    val habit: Habit,
    val isCompletedToday: Boolean
)

class HabitChecklistWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val items = withContext(Dispatchers.IO) {
            val db = HabitTrackerDatabase.getInstance(context)
            val today = LocalDate.now()
            val habits = db.habitDao().getActiveHabitsOnce().map { it.toDomain() }
            val completedHabitIds = db.habitLogDao()
                .getLogsForDateOnce(today.toEpochDay())
                .filter { it.isCompleted }
                .map { it.habitId }
                .toSet()

            habits
                .filter { ScheduleUtils.isScheduledOn(it, today) }
                .map { habit ->
                    WidgetHabitItem(
                        habit = habit,
                        isCompletedToday = habit.id in completedHabitIds
                    )
                }
        }

        val completedCount = items.count { it.isCompletedToday }
        val totalCount = items.size

        provideContent {
            GlanceTheme {
                HabitChecklistWidgetContent(
                    items = items,
                    completedCount = completedCount,
                    totalCount = totalCount
                )
            }
        }
    }
}

@Composable
private fun HabitChecklistWidgetContent(
    items: List<WidgetHabitItem>,
    completedCount: Int,
    totalCount: Int
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Today",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$completedCount/$totalCount",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (items.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No habits scheduled today",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                )
            }
        } else {
            LazyColumn(
                modifier = GlanceModifier.fillMaxSize()
            ) {
                items(
                    items = items,
                    itemId = { it.habit.id }
                ) { item ->
                    HabitWidgetRow(item = item)
                }
            }
        }
    }
}

@Composable
private fun HabitWidgetRow(item: WidgetHabitItem) {
    val toggleAction = actionRunCallback<ToggleHabitWidgetAction>(
        actionParametersOf(ToggleHabitWidgetAction.HabitIdKey to item.habit.id)
    )

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .cornerRadius(8.dp)
            .clickable(toggleAction),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(22.dp)
                .cornerRadius(6.dp)
                .background(
                    if (item.isCompletedToday) {
                        ColorProvider(Color(item.habit.colorHex))
                    } else {
                        GlanceTheme.colors.secondaryContainer
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (item.isCompletedToday) {
                Text(
                    text = "✓",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(10.dp))

        Text(
            text = item.habit.name,
            maxLines = 1,
            style = TextStyle(
                color = if (item.isCompletedToday) {
                    GlanceTheme.colors.onSurfaceVariant
                } else {
                    GlanceTheme.colors.onSurface
                },
                fontSize = 14.sp,
                fontWeight = if (item.isCompletedToday) FontWeight.Normal else FontWeight.Medium
            )
        )
    }
}
