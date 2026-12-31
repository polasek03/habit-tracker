package com.example.habit_tracker.ui.screens.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.ui.screens.home.HomeHabitItem
import com.example.habit_tracker.ui.theme.HabitIcons
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val DateRangeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

private val DayColumnWidth = 34.dp
private val DayColumnSpacing = 6.dp
private val QuitSlipRed = Color(0xFFEF4444)
private val QuitResistedAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FiveDayMatrixCard(
    habits: List<HomeHabitItem>,
    last5Days: List<LocalDate>,
    onHabitClick: (Long) -> Unit,
    onHabitLongClick: (HomeHabitItem) -> Unit,
    onDayTileClick: (HomeHabitItem, LocalDate) -> Unit,
    onDayTileLongClick: (HomeHabitItem, LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val today = last5Days.lastOrNull()
    val rangeText = if (last5Days.isNotEmpty()) {
        val start = last5Days.first().format(DateRangeFormatter).uppercase(Locale.getDefault())
        val end = last5Days.last().format(DateRangeFormatter).uppercase(Locale.getDefault())
        "$start – $end"
    } else {
        ""
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "Last 5 days",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            if (rangeText.isNotEmpty()) {
                Text(
                    text = rangeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HabitSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${habits.size} HABITS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(DayColumnSpacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        last5Days.forEach { date ->
                            val isToday = date == today
                            val weekdayLabel = date.dayOfWeek
                                .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                                .take(2)
                                .replaceFirstChar { it.titlecase(Locale.getDefault()) }

                            Column(
                                modifier = Modifier.width(DayColumnWidth),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = weekdayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isToday) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isToday) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                habits.forEachIndexed { index, item ->
                    val habit = item.habit
                    val habitColor = Color(habit.colorHex)

                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = { onHabitClick(habit.id) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onHabitLongClick(item)
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(habitColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = HabitIcons.iconFor(habit.iconName),
                                    contentDescription = null,
                                    tint = habitColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(DayColumnSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            last5Days.forEach { date ->
                                val hasNote = !item.notesByDate[date].isNullOrBlank()
                                val isCompleted = date in item.completedDates
                                val value = item.valuesByDate[date] ?: 0.0
                                val subtaskMask = item.subtaskMasksByDate[date] ?: 0
                                val subtaskColors = if (habit.type == HabitType.MULTITASK) {
                                    habit.subtasks.map { Color(it.colorHex) }
                                } else {
                                    emptyList()
                                }
                                val isBeforeCreation = date.isBefore(habit.createdAt)
                                val isSlip = date in item.slipDates
                                val isResisted = date in item.resistedDates

                                DayMatrixTile(
                                    habitType = habit.type,
                                    habitColor = habitColor,
                                    isCompleted = isCompleted,
                                    value = value,
                                    targetValue = habit.targetValue,
                                    subtaskMask = subtaskMask,
                                    subtaskColors = subtaskColors,
                                    isBeforeCreation = isBeforeCreation,
                                    isSlip = isSlip,
                                    isResisted = isResisted,
                                    hasNote = hasNote,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDayTileClick(item, date)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDayTileLongClick(item, date)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayMatrixTile(
    habitType: HabitType,
    habitColor: Color,
    isCompleted: Boolean,
    value: Double,
    targetValue: Double,
    subtaskMask: Int,
    subtaskColors: List<Color>,
    isBeforeCreation: Boolean,
    isSlip: Boolean,
    isResisted: Boolean,
    hasNote: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val baseTint = habitColor.copy(alpha = 0.14f)
    val safeTarget = targetValue.coerceAtLeast(0.0001)
    val ratio = (value / safeTarget).coerceIn(0.0, 1.0)
    val tileShape = RoundedCornerShape(9.dp)

    val totalSubtasks = subtaskColors.size
    val completedSubtaskCount = if (habitType == HabitType.MULTITASK && totalSubtasks > 0) {
        subtaskColors.indices.count { bit -> (subtaskMask and (1 shl bit)) != 0 }
    } else {
        0
    }
    val allSubtasksCompleted = totalSubtasks > 0 && completedSubtaskCount == totalSubtasks

    val tileColor = when (habitType) {
        HabitType.YES_NO -> if (isCompleted) habitColor else baseTint
        HabitType.MEASURABLE -> when {
            value <= 0.0 -> baseTint
            ratio < 0.5 -> lerp(baseTint, habitColor, 0.32f)
            ratio < 0.75 -> lerp(baseTint, habitColor, 0.56f)
            ratio < 1.0 -> lerp(baseTint, habitColor, 0.78f)
            else -> habitColor
        }
        HabitType.MULTITASK -> when {
            totalSubtasks == 0 || completedSubtaskCount == 0 -> baseTint
            totalSubtasks == 2 -> when (subtaskMask and 0b11) {
                0b01 -> subtaskColors[0]
                0b10 -> subtaskColors[1]
                0b11 -> habitColor
                else -> baseTint
            }
            else -> lerp(
                baseTint,
                habitColor,
                0.25f + 0.75f * (completedSubtaskCount.toFloat() / totalSubtasks)
            )
        }
        HabitType.QUIT -> when {
            isBeforeCreation -> baseTint
            isSlip -> QuitSlipRed
            isResisted -> QuitResistedAmber
            else -> habitColor
        }
    }

    val dotColor = when {
        habitType == HabitType.YES_NO && isCompleted -> Color.White.copy(alpha = 0.9f)
        habitType == HabitType.MEASURABLE && ratio >= 0.55 -> Color.White.copy(alpha = 0.9f)
        habitType == HabitType.MULTITASK && completedSubtaskCount > 0 -> Color.White.copy(alpha = 0.9f)
        habitType == HabitType.QUIT && !isBeforeCreation -> Color.White.copy(alpha = 0.9f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    }

    Box(
        modifier = Modifier
            .size(DayColumnWidth)
            .clip(tileShape)
            .background(tileColor)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier.matchParentSize(),
            contentAlignment = Alignment.Center
        ) {
            when (habitType) {
                HabitType.YES_NO -> {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                HabitType.MEASURABLE -> {
                    if (value > 0.0) {
                        Text(
                            text = formatCompactValue(value),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = if (ratio >= 0.55) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                HabitType.MULTITASK -> {
                    when {
                        allSubtasksCompleted -> {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        totalSubtasks >= 3 && completedSubtaskCount > 0 -> {
                            val fraction = 0.25f + 0.75f * (completedSubtaskCount.toFloat() / totalSubtasks)
                            Text(
                                text = "$completedSubtaskCount/$totalSubtasks",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = if (fraction >= 0.55f) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }

                HabitType.QUIT -> {
                    if (!isBeforeCreation) {
                        when {
                            isSlip -> Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Slipped",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            isResisted -> Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Resisted",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Clean",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (hasNote) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

private fun formatCompactValue(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        "%.1f".format(Locale.US, value).trimEnd('0').trimEnd('.')
    }
}
