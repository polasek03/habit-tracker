package com.example.habit_tracker.ui.screens.stats.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.ui.components.CheckInNoteDialog
import com.example.habit_tracker.ui.components.HabitSubtaskDialog
import com.example.habit_tracker.ui.components.HabitValueDialog
import com.example.habit_tracker.ui.screens.stats.HabitHeatmapStats
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val DayCellShape = RoundedCornerShape(10.dp)
private val QuitSlipColor = Color(0xFFEF4444)
private val QuitResistedColor = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HabitCalendarSheet(
    stats: HabitHeatmapStats,
    today: LocalDate,
    weekStartDay: DayOfWeek,
    onToggleDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    notesByDate: Map<LocalDate, String> = emptyMap(),
    onSaveNote: (LocalDate, String) -> Unit = { _, _ -> },
    valuesByDate: Map<LocalDate, Double> = emptyMap(),
    onSetDateValue: ((LocalDate, Double) -> Unit)? = null,
    subtaskMasksByDate: Map<LocalDate, Int> = emptyMap(),
    slipDates: Set<LocalDate> = emptySet(),
    resistedDates: Set<LocalDate> = emptySet(),
    onToggleSubtask: ((LocalDate, Int) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val currentMonth = remember(today) { YearMonth.from(today) }
    var displayedMonth by remember(stats.habit.id) { mutableStateOf(currentMonth) }
    var noteEditingDate by remember { mutableStateOf<LocalDate?>(null) }
    var valueEditingDate by remember { mutableStateOf<LocalDate?>(null) }
    var subtaskEditingDate by remember { mutableStateOf<LocalDate?>(null) }
    val isMeasurable = stats.habit.type == HabitType.MEASURABLE && onSetDateValue != null
    val isMultitask = stats.habit.type == HabitType.MULTITASK && onToggleSubtask != null
    val isQuit = stats.habit.type == HabitType.QUIT

    val habitColor = remember(stats.habit.colorHex) { Color(stats.habit.colorHex) }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }

    val weekdayHeaders = remember(weekStartDay) {
        val locale = Locale.getDefault()
        List(7) { offset ->
            weekStartDay.plus(offset.toLong()).getDisplayName(TextStyle.SHORT, locale)
        }
    }

    val calendarCells = remember(displayedMonth, weekStartDay) {
        val firstOfMonth = displayedMonth.atDay(1)
        val leadingEmpty = (firstOfMonth.dayOfWeek.value - weekStartDay.value + 7) % 7
        val daysInMonth = displayedMonth.lengthOfMonth()
        val cells = buildList<LocalDate?> {
            repeat(leadingEmpty) { add(null) }
            for (day in 1..daysInMonth) {
                add(displayedMonth.atDay(day))
            }
            val remainder = size % 7
            if (remainder != 0) {
                repeat(7 - remainder) { add(null) }
            }
        }
        cells.chunked(7)
    }

    val canGoNext = displayedMonth < currentMonth

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            // Header: color dot + habit name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(habitColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stats.habit.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(label = "Current: ${stats.currentStreak}d", modifier = Modifier.weight(1f))
                StatChip(label = "Best: ${stats.longestStreak}d", modifier = Modifier.weight(1f))
                StatChip(label = "Total: ${stats.totalCompletions}", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Month selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                Text(
                    text = displayedMonth.format(monthFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                    enabled = canGoNext
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Weekday header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekdayHeaders.forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                calendarCells.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val isFuture = date.isAfter(today)
                                val isToday = date == today
                                val isBeforeCreated = isQuit && date.isBefore(stats.habit.createdAt)
                                val isCompleted = date in stats.completedDates
                                val isScheduled = ScheduleUtils.isScheduledOn(stats.habit, date)
                                val hasNote = !notesByDate[date].isNullOrBlank()
                                val loggedValue = valuesByDate[date] ?: 0.0
                                val subtaskMask = subtaskMasksByDate[date] ?: 0
                                val subtaskColors = if (isMultitask) {
                                    stats.habit.subtasks.map { Color(it.colorHex) }
                                } else {
                                    emptyList()
                                }
                                val isSlip = isQuit && !isFuture && !isBeforeCreated && date in slipDates
                                val isResisted = isQuit && !isFuture && !isBeforeCreated && !isSlip && date in resistedDates
                                val isCleanQuitDay = isQuit && !isFuture && !isBeforeCreated && !isSlip && !isResisted
                                val cellEnabled = !isFuture && !isBeforeCreated

                                CalendarDayCell(
                                    dayOfMonth = date.dayOfMonth,
                                    habitColor = habitColor,
                                    isCompleted = isCompleted,
                                    isScheduled = isScheduled,
                                    isToday = isToday,
                                    isFuture = isFuture,
                                    isDisabled = isBeforeCreated,
                                    hasNote = hasNote,
                                    isMeasurable = isMeasurable,
                                    loggedValue = loggedValue,
                                    targetValue = stats.habit.targetValue,
                                    isMultitask = isMultitask,
                                    subtaskMask = subtaskMask,
                                    subtaskColors = subtaskColors,
                                    isSlip = isSlip,
                                    isResisted = isResisted,
                                    isCleanQuitDay = isCleanQuitDay,
                                    enabled = cellEnabled,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when {
                                            isMeasurable -> valueEditingDate = date
                                            isMultitask -> subtaskEditingDate = date
                                            else -> onToggleDate(date)
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        noteEditingDate = date
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer note + Done button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isMeasurable -> "Tap a day to log amount · Long-press for a note"
                        isMultitask -> "Tap a day to check subtasks · Long-press for a note"
                        isQuit -> "Tap a day: Clean → Resisted → Slipped · Long-press for a note"
                        else -> "Tap a day to toggle · Long-press to add a note"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                Button(onClick = onDismiss) {
                    Text(text = "Done")
                }
            }
        }
    }

    noteEditingDate?.let { date ->
        CheckInNoteDialog(
            habitName = stats.habit.name,
            date = date,
            initialNote = notesByDate[date].orEmpty(),
            onDismiss = { noteEditingDate = null },
            onSave = { note ->
                onSaveNote(date, note)
                noteEditingDate = null
            }
        )
    }

    valueEditingDate?.let { date ->
        onSetDateValue?.let { setter ->
            HabitValueDialog(
                habitName = stats.habit.name,
                unit = stats.habit.unit,
                targetValue = stats.habit.targetValue,
                date = date,
                initialValue = valuesByDate[date] ?: 0.0,
                onDismiss = { valueEditingDate = null },
                onSave = { value ->
                    setter(date, value)
                    valueEditingDate = null
                }
            )
        }
    }

    subtaskEditingDate?.let { date ->
        onToggleSubtask?.let { toggleSubtask ->
            HabitSubtaskDialog(
                habitName = stats.habit.name,
                subtasks = stats.habit.subtasks,
                date = date,
                completedMask = subtaskMasksByDate[date] ?: 0,
                onToggleSubtask = { index -> toggleSubtask(date, index) },
                onDismiss = { subtaskEditingDate = null }
            )
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarDayCell(
    dayOfMonth: Int,
    habitColor: Color,
    isCompleted: Boolean,
    isScheduled: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    isDisabled: Boolean,
    hasNote: Boolean,
    isMeasurable: Boolean,
    loggedValue: Double,
    targetValue: Double,
    isMultitask: Boolean,
    subtaskMask: Int,
    subtaskColors: List<Color>,
    isSlip: Boolean,
    isResisted: Boolean,
    isCleanQuitDay: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseColor = if (!isFuture && !isDisabled && isScheduled) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color.Transparent
    }

    val shadeFraction = if (isMeasurable) {
        if (loggedValue <= 0.0) {
            0f
        } else {
            val ratio = loggedValue / targetValue.coerceAtLeast(0.0001)
            when {
                ratio < 0.5 -> 0.30f
                ratio < 0.75 -> 0.55f
                ratio < 1.0 -> 0.78f
                else -> 1.0f
            }
        }
    } else {
        if (isCompleted) 1.0f else 0f
    }

    val totalSubtasks = subtaskColors.size
    val completedSubtaskCount = if (isMultitask && totalSubtasks > 0) {
        subtaskColors.indices.count { bit -> (subtaskMask and (1 shl bit)) != 0 }
    } else {
        0
    }
    val multitaskFraction = if (isMultitask && totalSubtasks >= 3 && completedSubtaskCount > 0) {
        0.25f + 0.75f * (completedSubtaskCount.toFloat() / totalSubtasks)
    } else {
        0f
    }

    val backgroundColor = when {
        isSlip -> QuitSlipColor
        isResisted -> QuitResistedColor
        isCleanQuitDay -> habitColor
        isMultitask -> when {
            totalSubtasks == 0 || completedSubtaskCount == 0 -> baseColor
            totalSubtasks == 2 -> when (subtaskMask and 0b11) {
                0b01 -> subtaskColors[0]
                0b10 -> subtaskColors[1]
                0b11 -> habitColor
                else -> baseColor
            }
            else -> lerp(baseColor, habitColor, multitaskFraction)
        }
        isMeasurable -> lerp(baseColor, habitColor, shadeFraction)
        isCompleted -> habitColor
        else -> baseColor
    }

    val useWhiteForeground = when {
        isSlip || isResisted || isCleanQuitDay -> true
        isMultitask -> when {
            totalSubtasks == 2 -> completedSubtaskCount > 0
            totalSubtasks >= 3 -> multitaskFraction >= 0.6f
            else -> false
        }
        isMeasurable -> shadeFraction >= 0.78f
        else -> isCompleted
    }

    val textColor = when {
        useWhiteForeground -> Color.White
        !isFuture && !isDisabled && isScheduled -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val fontWeight = if (
        isCompleted ||
        isToday ||
        isSlip ||
        isResisted ||
        isCleanQuitDay ||
        (isMeasurable && loggedValue > 0.0) ||
        (isMultitask && completedSubtaskCount > 0)
    ) {
        FontWeight.Bold
    } else {
        FontWeight.Normal
    }

    val borderModifier = if (isToday) {
        Modifier.border(
            width = 2.dp,
            color = MaterialTheme.colorScheme.tertiary,
            shape = DayCellShape
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .alpha(if (isFuture || isDisabled) 0.3f else 1f)
            .clip(DayCellShape)
            .background(backgroundColor)
            .then(borderModifier)
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = fontWeight,
                color = textColor,
                lineHeight = 14.sp
            )
            if (isMeasurable && loggedValue > 0.0) {
                Text(
                    text = formatCompactValue(loggedValue),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    color = textColor.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
        if (hasNote) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (useWhiteForeground) Color.White else habitColor)
            )
        }
    }
}

private fun formatCompactValue(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    }
}
