package com.example.habit_tracker.ui.screens.today.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.ui.screens.today.TodayHabitItem
import com.example.habit_tracker.ui.theme.HabitIcons
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import com.example.habit_tracker.ui.theme.HabitTheme
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

private val ReminderTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val QuitSlipRed = Color(0xFFEF4444)
private val QuitResistedAmber = Color(0xFFF59E0B)

private val ALL_DAYS: Set<DayOfWeek> = DayOfWeek.entries.toSet()
private val WEEKDAYS: Set<DayOfWeek> = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY
)
private val WEEKENDS: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

fun formatScheduledDays(days: Set<DayOfWeek>): String {
    return when {
        days.size == 7 || days == ALL_DAYS -> "Every day"
        days == WEEKDAYS -> "Weekdays"
        days == WEEKENDS -> "Weekends"
        else -> DayOfWeek.entries
            .filter { it in days }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    }
}

private fun formatHabitValue(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        "%.2f".format(Locale.US, value).trimEnd('0').trimEnd('.')
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HabitCard(
    item: TodayHabitItem,
    showCheckButton: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    isReorderMode: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    onIncrement: () -> Unit = {},
    onDecrement: () -> Unit = {},
    onSetValue: (Double) -> Unit = {},
    completedSubtaskMask: Int = 0,
    isSlippedToday: Boolean = false,
    todayQuitState: QuitDayState = QuitDayState.CLEAN,
    onToggleSubtask: (Int) -> Unit = {}
) {
    val habitColor = Color(item.habit.colorHex)
    val isMeasurable = item.habit.type == HabitType.MEASURABLE
    val isMultitask = item.habit.type == HabitType.MULTITASK
    val isQuit = item.habit.type == HabitType.QUIT
    val isCompleted = item.isCompletedToday && showCheckButton && !isQuit
    val haptic = LocalHapticFeedback.current
    val compactMode = HabitTheme.appearance.compactMode
    val verticalPadding = if (compactMode) 10.dp else 14.dp
    var menuExpanded by remember { mutableStateOf(false) }
    var showValueDialog by remember { mutableStateOf(false) }
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val progressFraction = if (isMeasurable) {
        (item.completedValueToday / item.habit.targetValue.coerceAtLeast(0.0001)).coerceIn(0.0, 1.0)
    } else {
        0.0
    }

    HabitSurfaceCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .combinedClickable(
                    enabled = !isReorderMode,
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(if (isCompleted) habitColor.copy(alpha = 0.55f) else habitColor)
            )

            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isMeasurable) {
                    Canvas(modifier = Modifier.size(40.dp)) {
                        val strokeWidth = 3.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        if (progressFraction > 0.0) {
                            drawArc(
                                color = habitColor,
                                startAngle = -90f,
                                sweepAngle = (progressFraction * 360.0).toFloat(),
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(habitColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitIcons.iconFor(item.habit.iconName),
                        contentDescription = null,
                        tint = habitColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, top = verticalPadding, bottom = verticalPadding, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactMode) 2.dp else 4.dp)
            ) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.habit.description.isNotBlank()) {
                    Text(
                        text = item.habit.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isMeasurable) {
                        val unitSuffix = if (item.habit.unit.isNotBlank()) " ${item.habit.unit}" else ""
                        Text(
                            text = "${formatHabitValue(item.completedValueToday)} / ${formatHabitValue(item.habit.targetValue)}$unitSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isCompletedToday) habitColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val weeklyTarget = item.habit.weeklyTarget
                    if (weeklyTarget != null) {
                        val weeklyGoalMet = item.weeklyCompletedCount >= weeklyTarget
                        Text(
                            text = "${item.weeklyCompletedCount}/$weeklyTarget this week",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (weeklyGoalMet) habitColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!isMeasurable) {
                        Text(
                            text = formatScheduledDays(item.habit.scheduledDays),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    item.habit.reminderTime?.let { reminderTime ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Reminder",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = reminderTime.format(ReminderTimeFormatter),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (item.currentStreak > 0) {
                        val streakSuffix = if (item.habit.weeklyTarget != null) "w" else "d"
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "${item.currentStreak}$streakSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }

                    if (!showCheckButton) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Rest day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (item.todayNote.isNotBlank()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                            contentDescription = "Has note",
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isMultitask && item.habit.subtasks.isNotEmpty() && showCheckButton && !isReorderMode) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.habit.subtasks.forEachIndexed { index, subtask ->
                            val isSubtaskDone = (completedSubtaskMask and (1 shl index)) != 0
                            val subtaskColor = Color(subtask.colorHex)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSubtaskDone) {
                                    subtaskColor.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleSubtask(index)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .then(
                                                if (isSubtaskDone) {
                                                    Modifier.background(subtaskColor)
                                                } else {
                                                    Modifier.border(
                                                        width = 1.5.dp,
                                                        color = subtaskColor,
                                                        shape = RoundedCornerShape(4.dp)
                                                    )
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSubtaskDone) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = subtask.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    subtask.targetTime?.let { targetTime ->
                                        Text(
                                            text = targetTime.format(ReminderTimeFormatter),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isReorderMode) {
                Box(
                    modifier = dragHandleModifier
                        .size(44.dp)
                        .padding(end = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag to reorder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showCheckButton && isMeasurable) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            enabled = item.completedValueToday > 0.0,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDecrement()
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Decrease progress",
                                        tint = if (item.completedValueToday > 0.0) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Text(
                                    text = formatHabitValue(item.completedValueToday),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (item.isCompletedToday) habitColor else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .widthIn(min = 24.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showValueDialog = true }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(habitColor.copy(alpha = 0.16f))
                                        .clickable(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onIncrement()
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Increase progress",
                                        tint = habitColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else if (showCheckButton && isMultitask) {
                        Spacer(modifier = Modifier.width(4.dp))
                    } else if (showCheckButton && isQuit) {
                        val effectiveQuitState = if (todayQuitState == QuitDayState.CLEAN && isSlippedToday) {
                            QuitDayState.SLIPPED
                        } else {
                            todayQuitState
                        }
                        val targetPillColor = when (effectiveQuitState) {
                            QuitDayState.SLIPPED -> QuitSlipRed
                            QuitDayState.RESISTED -> QuitResistedAmber
                            QuitDayState.CLEAN -> habitColor
                        }
                        val pillIcon = when (effectiveQuitState) {
                            QuitDayState.SLIPPED -> Icons.Rounded.Close
                            QuitDayState.RESISTED -> Icons.Rounded.Shield
                            QuitDayState.CLEAN -> Icons.Rounded.Check
                        }
                        val pillLabel = when (effectiveQuitState) {
                            QuitDayState.SLIPPED -> "Slipped"
                            QuitDayState.RESISTED -> "Resisted"
                            QuitDayState.CLEAN -> "Clean"
                        }
                        val pillColor by animateColorAsState(
                            targetValue = targetPillColor,
                            label = "quitStatusPillColor"
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pillColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggle()
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = pillIcon,
                                    contentDescription = pillLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = pillLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (showCheckButton) {
                        val circleFill by animateColorAsState(
                            targetValue = if (item.isCompletedToday) habitColor else Color.Transparent,
                            label = "habitCheckFill"
                        )
                        val circleBorder by animateColorAsState(
                            targetValue = if (item.isCompletedToday) habitColor else habitColor.copy(alpha = 0.65f),
                            label = "habitCheckBorder"
                        )

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Checkbox,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggle()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(circleFill)
                                    .border(width = 2.dp, color = circleBorder, shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = item.isCompletedToday,
                                    enter = scaleIn() + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Completed",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Archive") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onArchive()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showValueDialog) {
        var valueInput by remember(showValueDialog) {
            mutableStateOf(
                if (item.completedValueToday == 0.0) "" else formatHabitValue(item.completedValueToday)
            )
        }
        var valueError by remember(showValueDialog) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showValueDialog = false },
            title = { Text(text = item.habit.name) },
            text = {
                OutlinedTextField(
                    value = valueInput,
                    onValueChange = {
                        valueInput = it
                        if (valueError) {
                            val parsed = it.toDoubleOrNull()
                            if (parsed != null && parsed >= 0.0) valueError = false
                        }
                    },
                    label = {
                        val unitLabel = if (item.habit.unit.isNotBlank()) " (${item.habit.unit})" else ""
                        Text("Value$unitLabel")
                    },
                    placeholder = { Text(formatHabitValue(item.habit.targetValue)) },
                    singleLine = true,
                    isError = valueError,
                    supportingText = if (valueError) {
                        { Text("Enter a valid number >= 0") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = valueInput.toDoubleOrNull()
                        if (parsed != null && parsed >= 0.0) {
                            onSetValue(parsed)
                            showValueDialog = false
                        } else {
                            valueError = true
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showValueDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
