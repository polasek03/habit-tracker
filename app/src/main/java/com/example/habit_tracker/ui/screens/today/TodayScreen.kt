package com.example.habit_tracker.ui.screens.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.ui.screens.today.components.AddEditHabitSheet
import com.example.habit_tracker.ui.screens.today.components.ArchivedHabitsSheet
import com.example.habit_tracker.ui.screens.today.components.HabitCard
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateSubtitleFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    modifier: Modifier = Modifier,
    onHabitClick: (Long) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showArchivedSheet by remember { mutableStateOf(false) }
    var habitPendingDelete by remember { mutableStateOf<Habit?>(null) }
    var isReorderMode by remember { mutableStateOf(false) }
    val reorderItems = remember { mutableStateListOf<TodayHabitItem>() }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isReorderMode, uiState.scheduledToday) {
        if (!isReorderMode) {
            reorderItems.clear()
            reorderItems.addAll(uiState.scheduledToday)
        }
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val onArchiveHabit: (Habit) -> Unit = { habit ->
        viewModel.archiveHabit(habit.id)
        coroutineScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Archived '${habit.name}'",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.unarchiveHabit(habit.id)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Today")
                        Text(
                            text = uiState.today.format(DateSubtitleFormatter),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (uiState.scheduledToday.size > 1) {
                        IconButton(onClick = { isReorderMode = !isReorderMode }) {
                            Icon(
                                imageVector = if (isReorderMode) {
                                    Icons.Rounded.Check
                                } else {
                                    Icons.Rounded.SwapVert
                                },
                                contentDescription = if (isReorderMode) {
                                    "Done reordering"
                                } else {
                                    "Reorder habits"
                                }
                            )
                        }
                    }
                    IconButton(onClick = { showArchivedSheet = true }) {
                        if (uiState.archivedHabits.isNotEmpty()) {
                            BadgedBox(
                                badge = {
                                    Badge {
                                        Text(text = uiState.archivedHabits.size.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = "Archived habits"
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = "Archived habits"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (!isReorderMode) {
                FloatingActionButton(
                    onClick = {
                        editingHabit = null
                        showAddEditSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add habit"
                    )
                }
            }
        }
    ) { innerPadding ->
        val rawProgress = if (uiState.totalScheduledCount == 0) {
            0f
        } else {
            uiState.completedCount.toFloat() / uiState.totalScheduledCount
        }
        val animatedProgress by animateFloatAsState(
            targetValue = rawProgress,
            label = "dailyProgress"
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "daily_summary") {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Progress",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${uiState.completedCount} / ${uiState.totalScheduledCount} completed",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            if (uiState.scheduledToday.isEmpty() && uiState.notScheduledToday.isEmpty()) {
                item(key = "empty_all") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "No habits yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tap the + button to create your first daily habit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                if (uiState.scheduledToday.isEmpty()) {
                    item(key = "empty_today") {
                        Text(
                            text = "No habits scheduled today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        )
                    }
                } else if (isReorderMode) {
                    itemsIndexed(
                        items = reorderItems,
                        key = { _, item -> item.habit.id }
                    ) { index, item ->
                        val isDragging = draggingIndex == index
                        val dragHandleModifier = Modifier.pointerInput(item.habit.id) {
                            detectDragGestures(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingIndex = reorderItems.indexOfFirst { it.habit.id == item.habit.id }
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val currentIdx = draggingIndex ?: return@detectDragGestures
                                    dragOffsetY += dragAmount.y
                                    val threshold = with(density) { 68.dp.toPx() }
                                    if (dragOffsetY > threshold && currentIdx < reorderItems.lastIndex) {
                                        val moved = reorderItems.removeAt(currentIdx)
                                        reorderItems.add(currentIdx + 1, moved)
                                        draggingIndex = currentIdx + 1
                                        dragOffsetY -= threshold
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                        val moved = reorderItems.removeAt(currentIdx)
                                        reorderItems.add(currentIdx - 1, moved)
                                        draggingIndex = currentIdx - 1
                                        dragOffsetY += threshold
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    draggingIndex = null
                                    dragOffsetY = 0f
                                    viewModel.reorderScheduledHabits(reorderItems.map { it.habit.id })
                                },
                                onDragCancel = {
                                    draggingIndex = null
                                    dragOffsetY = 0f
                                }
                            )
                        }
                        HabitCard(
                            item = item,
                            showCheckButton = true,
                            onToggle = {},
                            onEdit = {},
                            onArchive = {},
                            onDelete = {},
                            isReorderMode = true,
                            dragHandleModifier = dragHandleModifier,
                            modifier = Modifier
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                        )
                    }
                } else {
                    items(
                        items = uiState.scheduledToday,
                        key = { "scheduled_${it.habit.id}" }
                    ) { item ->
                        HabitCard(
                            item = item,
                            showCheckButton = true,
                            onToggle = { viewModel.toggleHabit(item.habit.id) },
                            onEdit = {
                                editingHabit = item.habit
                                showAddEditSheet = true
                            },
                            onArchive = { onArchiveHabit(item.habit) },
                            onDelete = { habitPendingDelete = item.habit },
                            onClick = { onHabitClick(item.habit.id) },
                            onIncrement = { viewModel.adjustHabitProgress(item.habit, 1.0) },
                            onDecrement = { viewModel.adjustHabitProgress(item.habit, -1.0) },
                            onSetValue = { v -> viewModel.setHabitProgress(item.habit, v) }
                        )
                    }
                }

                if (uiState.notScheduledToday.isNotEmpty()) {
                    item(key = "rest_header") {
                        Text(
                            text = "Not scheduled today",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                        )
                    }
                    items(
                        items = uiState.notScheduledToday,
                        key = { "rest_${it.habit.id}" }
                    ) { item ->
                        HabitCard(
                            item = item,
                            showCheckButton = false,
                            onToggle = {},
                            onEdit = {
                                editingHabit = item.habit
                                showAddEditSheet = true
                            },
                            onArchive = { onArchiveHabit(item.habit) },
                            onDelete = { habitPendingDelete = item.habit },
                            onClick = { onHabitClick(item.habit.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddEditSheet) {
        AddEditHabitSheet(
            existingHabit = editingHabit,
            onDismiss = {
                showAddEditSheet = false
                editingHabit = null
            },
            onSave = { name, description, colorHex, scheduledDays, reminderTime, iconName, type, targetValue, unit, weeklyTarget ->
                viewModel.saveHabit(
                    existingHabit = editingHabit,
                    name = name,
                    description = description,
                    colorHex = colorHex,
                    scheduledDays = scheduledDays,
                    reminderTime = reminderTime,
                    iconName = iconName,
                    type = type,
                    targetValue = targetValue,
                    unit = unit,
                    weeklyTarget = weeklyTarget
                )
                showAddEditSheet = false
                editingHabit = null
            }
        )
    }

    if (showArchivedSheet) {
        ArchivedHabitsSheet(
            archivedHabits = uiState.archivedHabits,
            onDismiss = { showArchivedSheet = false },
            onRestore = { habitId -> viewModel.unarchiveHabit(habitId) },
            onDeleteRequest = { habit -> habitPendingDelete = habit }
        )
    }

    habitPendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            title = { Text(text = "Delete habit?") },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${habit.name}\" and all its history?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteHabit(habit.id)
                        habitPendingDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}
