package com.example.habit_tracker.ui.screens.stats.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.ui.screens.stats.HabitHeatmapStats
import com.example.habit_tracker.ui.theme.HabitIcons
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import com.example.habit_tracker.ui.theme.HabitTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val QuitSlipRed = Color(0xFFEF4444)
private val QuitResistedAmber = Color(0xFFF59E0B)
private val ShortTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitHeatmapCard(
    stats: HabitHeatmapStats,
    today: LocalDate,
    onToggleToday: () -> Unit,
    onHeatmapClick: () -> Unit,
    onHeaderClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val habitColor = remember(stats.habit.colorHex) { Color(stats.habit.colorHex) }
    val completionPercent = (stats.completionRate30d * 100).toInt()
    val haptic = LocalHapticFeedback.current

    val isQuit = stats.habit.type == HabitType.QUIT
    val isMultitask = stats.habit.type == HabitType.MULTITASK
    val subtaskColors = remember(stats.habit.subtasks) {
        stats.habit.subtasks.map { Color(it.colorHex) }
    }

    val checkBgColor by animateColorAsState(
        targetValue = when {
            isQuit -> when (stats.todayQuitState) {
                QuitDayState.SLIPPED -> QuitSlipRed
                QuitDayState.RESISTED -> QuitResistedAmber
                QuitDayState.CLEAN -> habitColor
            }
            stats.isCompletedToday -> habitColor
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        label = "habitHeatmapCheckBg"
    )
    val checkBorderColor = if (isQuit) {
        when (stats.todayQuitState) {
            QuitDayState.SLIPPED -> QuitSlipRed
            QuitDayState.RESISTED -> QuitResistedAmber
            QuitDayState.CLEAN -> habitColor
        }
    } else {
        habitColor
    }

    val compactMode = HabitTheme.appearance.compactMode
    val contentPadding = if (compactMode) 12.dp else 16.dp
    val contentSpacing = if (compactMode) 8.dp else 12.dp

    HabitSurfaceCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(contentSpacing)
        ) {
            // Top Row: color dot + name/stats on left, square checkmark button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onHeaderClick != null) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onHeaderClick)
                            } else {
                                Modifier
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = HabitIcons.iconFor(stats.habit.iconName),
                            contentDescription = null,
                            tint = habitColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stats.habit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (stats.currentStreak > 0) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            }
                        )
                        val streakUnit = if (stats.habit.weeklyTarget != null) "w" else "d"
                        val subtitle = buildString {
                            append("${stats.currentStreak}$streakUnit · Best ${stats.longestStreak}$streakUnit · $completionPercent%")
                            if (stats.habit.type == HabitType.MEASURABLE) {
                                val current = formatValue(stats.completedValueToday)
                                val target = formatValue(stats.habit.targetValue)
                                val unitSuffix = if (stats.habit.unit.isNotBlank()) " ${stats.habit.unit}" else ""
                                append(" · $current/$target$unitSuffix")
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isQuit) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuitLegendDot(color = habitColor, label = "Clean")
                            QuitLegendDot(color = QuitResistedAmber, label = "Resisted")
                            QuitLegendDot(color = QuitSlipRed, label = "Slipped")
                        }
                    }

                    if (isMultitask && stats.habit.subtasks.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            stats.habit.subtasks.forEach { subtask ->
                                val timeSuffix = subtask.targetTime?.let {
                                    " ${it.format(ShortTimeFormatter)}"
                                }.orEmpty()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(subtask.colorHex))
                                    )
                                    Text(
                                        text = "${subtask.title}$timeSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (stats.habit.subtasks.size == 2) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(habitColor)
                                    )
                                    Text(
                                        text = "Both",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (stats.habit.subtasks.size >= 3) {
                                Text(
                                    text = "· gradient by completion",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Square checkmark button inside a 44.dp touch target
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleToday()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(checkBgColor)
                            .border(
                                width = 1.5.dp,
                                color = checkBorderColor,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isQuit && stats.todayQuitState == QuitDayState.SLIPPED -> {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Slipped today",
                                    modifier = Modifier.size(20.dp),
                                    tint = Color.White
                                )
                            }
                            isQuit && stats.todayQuitState == QuitDayState.RESISTED -> {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Resisted today",
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                            }
                            isQuit -> {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Clean today",
                                    modifier = Modifier.size(20.dp),
                                    tint = Color.White
                                )
                            }
                            stats.habit.type == HabitType.MEASURABLE && !stats.isCompletedToday -> {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add progress",
                                    modifier = Modifier.size(20.dp),
                                    tint = habitColor
                                )
                            }
                            stats.isCompletedToday -> {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed today",
                                    modifier = Modifier.size(20.dp),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Heatmap Body
            ContributionHeatmap(
                grid = stats.heatmap,
                today = today,
                singleHabitColor = habitColor,
                subtaskColors = subtaskColors,
                isQuitHabit = isQuit,
                onClick = onHeatmapClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QuitLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun formatValue(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}
