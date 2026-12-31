package com.example.habit_tracker.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.ui.components.CheckInNoteDialog
import com.example.habit_tracker.ui.screens.detail.components.MonthlyBarChart
import com.example.habit_tracker.ui.screens.stats.HabitHeatmapStats
import com.example.habit_tracker.ui.screens.stats.components.ContributionHeatmap
import com.example.habit_tracker.ui.screens.stats.components.HabitCalendarSheet
import com.example.habit_tracker.ui.screens.today.components.AddEditHabitSheet
import com.example.habit_tracker.ui.screens.today.components.formatScheduledDays
import com.example.habit_tracker.ui.theme.HabitIcons
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val ReminderTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

private val RecentDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())

private val QuitSlipRed = Color(0xFFEF4444)
private val QuitResistedAmber = Color(0xFFF59E0B)
private val SubtaskCheckboxShape = RoundedCornerShape(7.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    viewModel: HabitDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    var showEditSheet by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var noteEditingDate by remember { mutableStateOf<LocalDate?>(null) }

    LaunchedEffect(uiState.notFound) {
        if (uiState.notFound) {
            onBack()
        }
    }

    val habit = uiState.habit
    val habitColor = remember(habit?.colorHex) {
        habit?.let { Color(it.colorHex) } ?: Color.Unspecified
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    if (habit != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = HabitIcons.iconFor(habit.iconName),
                                contentDescription = null,
                                tint = habitColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = habit.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (habit != null) {
                        IconButton(onClick = { showEditSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit habit"
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.archiveHabit()
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = "Archive habit"
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete habit"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading || habit == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary & Quick Check-In Card
            item {
                HabitSurfaceCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (habit.description.isNotBlank()) {
                            Text(
                                text = habit.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatScheduledDays(habit.scheduledDays),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            habit.weeklyTarget?.let { target ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = habitColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${uiState.weeklyCompletedCount}/$target this week",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = habitColor,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        )
                                    )
                                }
                            }

                            habit.reminderTime?.let { reminderTime ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = habitColor.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = "Reminder",
                                            tint = habitColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = reminderTime.format(ReminderTimeFormatter),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = habitColor
                                        )
                                    }
                                }
                            }
                        }

                        when (habit.type) {
                            HabitType.MEASURABLE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.adjustTodayProgress(-1.0)
                                        },
                                        enabled = uiState.completedValueToday > 0.0
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = "Decrease progress"
                                        )
                                    }

                                    val currentText = formatValue(uiState.completedValueToday)
                                    val targetText = formatValue(habit.targetValue)
                                    val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
                                    Text(
                                        text = "$currentText / $targetText$unitSuffix",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (uiState.isCompletedToday) habitColor else MaterialTheme.colorScheme.onSurface
                                    )

                                    FilledTonalIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.adjustTodayProgress(1.0)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Increase progress"
                                        )
                                    }
                                }
                            }
                            HabitType.MULTITASK -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    habit.subtasks.forEachIndexed { index, subtask ->
                                        val isChecked = (uiState.todaySubtaskMask and (1 shl index)) != 0
                                        val subtaskColor = remember(subtask.colorHex) { Color(subtask.colorHex) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    viewModel.toggleSubtask(uiState.today, index)
                                                }
                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(SubtaskCheckboxShape)
                                                    .then(
                                                        if (isChecked) {
                                                            Modifier.background(subtaskColor)
                                                        } else {
                                                            Modifier.border(
                                                                width = 2.dp,
                                                                color = subtaskColor,
                                                                shape = SubtaskCheckboxShape
                                                            )
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isChecked) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = subtask.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            subtask.targetTime?.let { targetTime ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Text(
                                                        text = targetTime.format(ReminderTimeFormatter),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HabitType.QUIT -> {
                                val options = listOf(
                                    Triple(QuitDayState.CLEAN, "Clean", habitColor to Icons.Rounded.Check),
                                    Triple(QuitDayState.RESISTED, "Resisted", QuitResistedAmber to Icons.Rounded.Shield),
                                    Triple(QuitDayState.SLIPPED, "Slipped", QuitSlipRed to Icons.Rounded.Close)
                                )
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    options.forEachIndexed { index, (state, label, style) ->
                                        val (color, icon) = style
                                        val selected = uiState.todayQuitState == state
                                        SegmentedButton(
                                            selected = selected,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setQuitStateToday(state)
                                            },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = options.size
                                            ),
                                            colors = SegmentedButtonDefaults.colors(
                                                activeContainerColor = color,
                                                activeContentColor = Color.White,
                                                activeBorderColor = color
                                            ),
                                            icon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        ) {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                val buttonColors = if (uiState.isCompletedToday) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = habitColor,
                                        contentColor = Color.White
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                }

                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleToday()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = buttonColors
                                ) {
                                    if (uiState.isCompletedToday) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "Completed Today")
                                    } else {
                                        Text(text = "Mark Done Today")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4-Metric Grid (2 rows of 2 ElevatedCard tiles)
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val streakUnit = if (habit.weeklyTarget != null) "w" else "d"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            label = "Current Streak",
                            value = "${uiState.currentStreak}$streakUnit",
                            accentColor = habitColor,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Best Streak",
                            value = "${uiState.longestStreak}$streakUnit",
                            accentColor = habitColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            label = "30-Day Rate",
                            value = "${(uiState.completionRate30d * 100).toInt()}%",
                            accentColor = habitColor,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Total Check-ins",
                            value = "${uiState.totalCompletions}",
                            accentColor = habitColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Contribution Heatmap Card
            uiState.heatmap?.let { heatmap ->
                item {
                    HabitSurfaceCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Contribution Heatmap",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap to edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val subtaskColors = remember(habit.subtasks) {
                                habit.subtasks.map { Color(it.colorHex) }
                            }
                            ContributionHeatmap(
                                grid = heatmap,
                                today = uiState.today,
                                singleHabitColor = habitColor,
                                subtaskColors = subtaskColors,
                                isQuitHabit = habit.type == HabitType.QUIT,
                                onClick = { showCalendarSheet = true }
                            )
                        }
                    }
                }
            }

            // Monthly Progress Card
            item {
                HabitSurfaceCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Monthly Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MonthlyBarChart(
                            bars = uiState.monthlyBars,
                            accentColor = habitColor
                        )
                    }
                }
            }

            // Recent Check-ins Card
            item {
                HabitSurfaceCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Recent Check-ins",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.recentCompletedDates.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No check-ins yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            uiState.recentCompletedDates.forEachIndexed { index, date ->
                                val note = uiState.notesByDate[date]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { noteEditingDate = date }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = habitColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = date.format(RecentDateFormatter),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!note.isNullOrBlank()) {
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (index < uiState.recentCompletedDates.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                            alpha = 0.5f
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet && habit != null) {
        AddEditHabitSheet(
            existingHabit = habit,
            onDismiss = { showEditSheet = false },
            onSave = { name, desc, colorHex, days, reminder, iconName, type, targetValue, unit, weeklyTarget, subtasks ->
                viewModel.updateHabit(
                    name = name,
                    description = desc,
                    colorHex = colorHex,
                    iconName = iconName,
                    scheduledDays = days,
                    reminderTime = reminder,
                    type = type,
                    targetValue = targetValue,
                    unit = unit,
                    weeklyTarget = weeklyTarget,
                    subtasks = subtasks
                )
                showEditSheet = false
            }
        )
    }

    if (showCalendarSheet && habit != null && uiState.heatmap != null) {
        val heatmapStats = remember(uiState) {
            HabitHeatmapStats(
                habit = habit,
                isCompletedToday = uiState.isCompletedToday,
                completedValueToday = uiState.completedValueToday,
                weeklyCompletedCount = uiState.weeklyCompletedCount,
                currentStreak = uiState.currentStreak,
                longestStreak = uiState.longestStreak,
                completionRate30d = uiState.completionRate30d,
                totalCompletions = uiState.totalCompletions,
                completedDates = uiState.completedDates,
                notesByDate = uiState.notesByDate,
                subtaskMasksByDate = uiState.subtaskMasksByDate,
                slipDates = uiState.slipDates,
                isSlippedToday = uiState.isSlippedToday,
                resistedDates = uiState.resistedDates,
                todayQuitState = uiState.todayQuitState,
                heatmap = uiState.heatmap!!
            )
        }
        HabitCalendarSheet(
            stats = heatmapStats,
            today = uiState.today,
            weekStartDay = uiState.weekStartDay,
            onToggleDate = { date -> viewModel.toggleDate(date) },
            onDismiss = { showCalendarSheet = false },
            notesByDate = uiState.notesByDate,
            onSaveNote = { date, note -> viewModel.saveHabitNote(date, note) },
            valuesByDate = uiState.valuesByDate,
            onSetDateValue = { date, value -> viewModel.setProgressOnDate(date, value) },
            subtaskMasksByDate = uiState.subtaskMasksByDate,
            slipDates = uiState.slipDates,
            resistedDates = uiState.resistedDates,
            onToggleSubtask = { date, index -> viewModel.toggleSubtask(date, index) }
        )
    }

    noteEditingDate?.let { date ->
        if (habit != null) {
            CheckInNoteDialog(
                habitName = habit.name,
                date = date,
                initialNote = uiState.notesByDate[date].orEmpty(),
                onDismiss = { noteEditingDate = null },
                onSave = { note ->
                    viewModel.saveHabitNote(date, note)
                    noteEditingDate = null
                }
            )
        }
    }

    if (showDeleteDialog && habit != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "Delete habit?") },
            text = {
                Text(
                    text = "This will permanently delete \"${habit.name}\" and all of its check-in history."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteHabit()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(text = "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    HabitSurfaceCard(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatValue(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}
