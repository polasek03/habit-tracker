package com.example.habit_tracker.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habit_tracker.domain.model.DashboardViewMode
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.ui.components.CheckInNoteDialog
import com.example.habit_tracker.ui.components.HabitSubtaskDialog
import com.example.habit_tracker.ui.components.HabitValueDialog
import com.example.habit_tracker.ui.screens.home.components.FiveDayMatrixCard
import com.example.habit_tracker.ui.screens.home.components.FloatingViewSwitcher
import com.example.habit_tracker.ui.screens.home.components.HomeTopBar
import com.example.habit_tracker.ui.screens.quests.QuestsScreen
import com.example.habit_tracker.ui.screens.quests.QuestsViewModel
import com.example.habit_tracker.ui.screens.quests.components.LevelUpDialog
import com.example.habit_tracker.ui.screens.stats.HabitHeatmapStats
import com.example.habit_tracker.ui.screens.stats.components.HabitCalendarSheet
import com.example.habit_tracker.ui.screens.stats.components.HabitHeatmapCard
import com.example.habit_tracker.ui.screens.today.TodayHabitItem
import com.example.habit_tracker.ui.screens.today.components.AddEditHabitSheet
import com.example.habit_tracker.ui.screens.today.components.HabitCard
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeDashboardScreen(
    viewModel: HomeDashboardViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    modifier: Modifier = Modifier,
    questsViewModel: QuestsViewModel? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val questsUiState = questsViewModel?.let { vm ->
        val state by vm.uiState.collectAsStateWithLifecycle()
        state
    }
    val effectiveViewMode = if (!uiState.gamificationEnabled && uiState.viewMode == DashboardViewMode.QUESTS) {
        DashboardViewMode.FIVE_DAY_MATRIX
    } else {
        uiState.viewMode
    }

    var isReorderMode by remember { mutableStateOf(false) }
    var openProgressionOnQuests by remember { mutableStateOf(false) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var calendarHabitId by remember { mutableStateOf<Long?>(null) }
    var noteTarget by remember { mutableStateOf<Pair<HomeHabitItem, LocalDate>?>(null) }
    var valueTarget by remember { mutableStateOf<Pair<HomeHabitItem, LocalDate>?>(null) }
    var subtaskTarget by remember { mutableStateOf<Pair<Long, LocalDate>?>(null) }
    var habitPendingDelete by remember { mutableStateOf<Habit?>(null) }

    val reorderItems = remember { mutableStateListOf<HomeHabitItem>() }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val canReorder = uiState.habits.size > 1

    LaunchedEffect(canReorder) {
        if (!canReorder) {
            isReorderMode = false
        }
    }

    LaunchedEffect(isReorderMode, uiState.customOrderedHabits) {
        if (!isReorderMode) {
            reorderItems.clear()
            reorderItems.addAll(uiState.customOrderedHabits)
        }
    }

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

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 84.dp)
                )
            },
            topBar = {
                HomeTopBar(
                    showReorder = canReorder && effectiveViewMode != DashboardViewMode.QUESTS,
                    isReorderMode = isReorderMode,
                    onSettingsClick = onNavigateToSettings,
                    onToggleReorder = { isReorderMode = !isReorderMode },
                    onAnalyticsClick = onNavigateToAnalytics,
                    onAddClick = {
                        editingHabit = null
                        showAddEditSheet = true
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val pendingAutoClaimMessage = questsUiState?.pendingAutoClaimMessage
                if (uiState.gamificationEnabled && !pendingAutoClaimMessage.isNullOrBlank()) {
                    HabitSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = pendingAutoClaimMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { questsViewModel?.dismissAutoClaimBanner() }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!uiState.isLoading && uiState.habits.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HabitSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "No habits yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Tap + to create your first habit and start tracking.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    editingHabit = null
                                    showAddEditSheet = true
                                },
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(text = "Create Habit")
                            }
                        }
                    }
                }
            } else if (isReorderMode) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "reorder_hint") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Drag handles to reorder all habits",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (uiState.sortMode == HabitSortMode.SCHEDULE_NEAREST) {
                                Text(
                                    text = "Saving switches order to Custom",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = reorderItems,
                        key = { _, item -> "reorder_${item.habit.id}" }
                    ) { index, item ->
                        val isDragging = draggingIndex == index
                        val dragHandleModifier = Modifier.pointerInput(item.habit.id) {
                            detectDragGestures(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    draggingIndex = reorderItems.indexOfFirst {
                                        it.habit.id == item.habit.id
                                    }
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
                                    viewModel.reorderHabits(reorderItems.map { it.habit.id })
                                },
                                onDragCancel = {
                                    draggingIndex = null
                                    dragOffsetY = 0f
                                }
                            )
                        }
                        HabitCard(
                            item = item.toTodayHabitItem(),
                            showCheckButton = false,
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
                }
            } else {
                Crossfade(
                    targetState = effectiveViewMode,
                    modifier = Modifier
                        .fillMaxSize(),
                    label = "dashboardViewMode"
                ) { mode ->
                    when (mode) {
                        DashboardViewMode.FIVE_DAY_MATRIX -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 104.dp
                                )
                            ) {
                                item(key = "five_day_matrix") {
                                    FiveDayMatrixCard(
                                        habits = uiState.habits,
                                        last5Days = uiState.last5Days,
                                        onHabitClick = onNavigateToDetail,
                                        onHabitLongClick = { item ->
                                            noteTarget = item to uiState.today
                                        },
                                        onDayTileClick = { item, date ->
                                            when (item.habit.type) {
                                                HabitType.MEASURABLE -> valueTarget = item to date
                                                HabitType.MULTITASK -> subtaskTarget = item.habit.id to date
                                                else -> viewModel.toggleHabitOnDate(item.habit, date)
                                            }
                                        },
                                        onDayTileLongClick = { item, date ->
                                            noteTarget = item to date
                                        }
                                    )
                                }
                            }
                        }

                        DashboardViewMode.HEATMAP_GRID -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 104.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(
                                    items = uiState.habits,
                                    key = { "heatmap_${it.habit.id}" }
                                ) { item ->
                                    HabitHeatmapCard(
                                        stats = item.toHabitHeatmapStats(),
                                        today = uiState.today,
                                        onToggleToday = {
                                            if (item.habit.type == HabitType.MULTITASK) {
                                                subtaskTarget = item.habit.id to uiState.today
                                            } else {
                                                viewModel.toggleHabitOnDate(item.habit, uiState.today)
                                            }
                                        },
                                        onHeatmapClick = {
                                            calendarHabitId = item.habit.id
                                        },
                                        onHeaderClick = {
                                            onNavigateToDetail(item.habit.id)
                                        }
                                    )
                                }
                            }
                        }

                        DashboardViewMode.TODAY_LIST -> {
                            val rawProgress = if (uiState.totalScheduledTodayCount == 0) {
                                0f
                            } else {
                                uiState.completedTodayCount.toFloat() / uiState.totalScheduledTodayCount
                            }
                            val animatedProgress by animateFloatAsState(
                                targetValue = rawProgress,
                                label = "homeDailyProgress"
                            )

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 104.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "daily_summary") {
                                    HabitSurfaceCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp)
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
                                                    text = "${uiState.completedTodayCount} / ${uiState.totalScheduledTodayCount} completed",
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
                                } else {
                                    items(
                                        items = uiState.scheduledToday,
                                        key = { "scheduled_${it.habit.id}" }
                                    ) { item ->
                                        HabitCard(
                                            item = item.toTodayHabitItem(),
                                            showCheckButton = true,
                                            onToggle = {
                                                viewModel.toggleHabitOnDate(item.habit, uiState.today)
                                            },
                                            onEdit = {
                                                editingHabit = item.habit
                                                showAddEditSheet = true
                                            },
                                            onArchive = { onArchiveHabit(item.habit) },
                                            onDelete = { habitPendingDelete = item.habit },
                                            onClick = { onNavigateToDetail(item.habit.id) },
                                            onLongClick = { noteTarget = item to uiState.today },
                                            onIncrement = {
                                                viewModel.adjustHabitProgress(item.habit, 1.0)
                                            },
                                            onDecrement = {
                                                viewModel.adjustHabitProgress(item.habit, -1.0)
                                            },
                                            onSetValue = { value ->
                                                viewModel.setHabitValueOnDate(item.habit, uiState.today, value)
                                            },
                                            completedSubtaskMask = item.todaySubtaskMask,
                                            isSlippedToday = item.isSlippedToday,
                                            todayQuitState = item.todayQuitState,
                                            onToggleSubtask = { subtaskIndex ->
                                                viewModel.toggleHabitSubtask(item.habit, uiState.today, subtaskIndex)
                                            }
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
                                            item = item.toTodayHabitItem(),
                                            showCheckButton = false,
                                            onToggle = {},
                                            onEdit = {
                                                editingHabit = item.habit
                                                showAddEditSheet = true
                                            },
                                            onArchive = { onArchiveHabit(item.habit) },
                                            onDelete = { habitPendingDelete = item.habit },
                                            onClick = { onNavigateToDetail(item.habit.id) },
                                            onLongClick = { noteTarget = item to uiState.today }
                                        )
                                    }
                                }
                            }
                        }

                        DashboardViewMode.QUESTS -> {
                            questsViewModel?.let { vm ->
                                QuestsScreen(
                                    viewModel = vm,
                                    openProgressionInitially = openProgressionOnQuests,
                                    onProgressionOpened = { openProgressionOnQuests = false }
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        if (!isReorderMode) {
            FloatingViewSwitcher(
                selectedMode = effectiveViewMode,
                onSelectMode = { mode ->
                    isReorderMode = false
                    viewModel.setViewMode(mode)
                },
                showQuestsTab = uiState.gamificationEnabled,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }
    }

    if (showAddEditSheet) {
        AddEditHabitSheet(
            existingHabit = editingHabit,
            onDismiss = {
                showAddEditSheet = false
                editingHabit = null
            },
            onSave = { name, description, colorHex, scheduledDays, reminderTime, iconName, type, targetValue, unit, weeklyTarget, subtasks ->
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
                    weeklyTarget = weeklyTarget,
                    subtasks = subtasks
                )
                showAddEditSheet = false
                editingHabit = null
            }
        )
    }

    val calendarHabit = remember(calendarHabitId, uiState.habits) {
        calendarHabitId?.let { id -> uiState.habits.firstOrNull { it.habit.id == id } }
    }
    if (calendarHabit != null) {
        HabitCalendarSheet(
            stats = calendarHabit.toHabitHeatmapStats(),
            today = uiState.today,
            weekStartDay = uiState.weekStartDay,
            onToggleDate = { date ->
                viewModel.toggleHabitOnDate(calendarHabit.habit, date)
            },
            onDismiss = { calendarHabitId = null },
            notesByDate = calendarHabit.notesByDate,
            onSaveNote = { date, note ->
                viewModel.saveHabitNote(calendarHabit.habit.id, date, note)
            },
            valuesByDate = calendarHabit.valuesByDate,
            onSetDateValue = { date, value ->
                viewModel.setHabitValueOnDate(calendarHabit.habit, date, value)
            },
            subtaskMasksByDate = calendarHabit.subtaskMasksByDate,
            slipDates = calendarHabit.slipDates,
            resistedDates = calendarHabit.resistedDates,
            onToggleSubtask = { date, subtaskIndex ->
                viewModel.toggleHabitSubtask(calendarHabit.habit, date, subtaskIndex)
            }
        )
    }

    subtaskTarget?.let { (habitId, date) ->
        val liveItem = uiState.habits.firstOrNull { it.habit.id == habitId }
        if (liveItem != null) {
            HabitSubtaskDialog(
                habitName = liveItem.habit.name,
                subtasks = liveItem.habit.subtasks,
                date = date,
                completedMask = liveItem.subtaskMasksByDate[date] ?: 0,
                onToggleSubtask = { subtaskIndex ->
                    viewModel.toggleHabitSubtask(liveItem.habit, date, subtaskIndex)
                },
                onDismiss = { subtaskTarget = null }
            )
        } else {
            subtaskTarget = null
        }
    }

    valueTarget?.let { (item, date) ->
        HabitValueDialog(
            habitName = item.habit.name,
            unit = item.habit.unit,
            targetValue = item.habit.targetValue,
            date = date,
            initialValue = item.valuesByDate[date] ?: 0.0,
            onDismiss = { valueTarget = null },
            onSave = { value ->
                viewModel.setHabitValueOnDate(item.habit, date, value)
                valueTarget = null
            }
        )
    }

    noteTarget?.let { (item, date) ->
        CheckInNoteDialog(
            habitName = item.habit.name,
            date = date,
            initialNote = item.notesByDate[date].orEmpty(),
            onDismiss = { noteTarget = null },
            onSave = { note ->
                viewModel.saveHabitNote(item.habit.id, date, note)
                noteTarget = null
            }
        )
    }

    val pendingLevelUp = questsUiState?.pendingLevelUp
    if (uiState.gamificationEnabled && pendingLevelUp != null) {
        LevelUpDialog(
            event = pendingLevelUp,
            nextUnlock = questsUiState.rank.nextUnlock,
            onDismiss = { questsViewModel?.dismissLevelUp() },
            onViewPath = {
                questsViewModel?.dismissLevelUp()
                viewModel.setViewMode(DashboardViewMode.QUESTS)
                openProgressionOnQuests = true
            }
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

private fun HomeHabitItem.toHabitHeatmapStats(): HabitHeatmapStats = HabitHeatmapStats(
    habit = habit,
    isCompletedToday = isCompletedToday,
    completedValueToday = completedValueToday,
    weeklyCompletedCount = weeklyCompletedCount,
    currentStreak = currentStreak,
    longestStreak = longestStreak,
    completionRate30d = completionRate30d,
    totalCompletions = totalCompletions,
    completedDates = completedDates,
    notesByDate = notesByDate,
    valuesByDate = valuesByDate,
    subtaskMasksByDate = subtaskMasksByDate,
    slipDates = slipDates,
    isSlippedToday = isSlippedToday,
    resistedDates = resistedDates,
    todayQuitState = todayQuitState,
    heatmap = heatmap
)

private fun HomeHabitItem.toTodayHabitItem(): TodayHabitItem = TodayHabitItem(
    habit = habit,
    isCompletedToday = isCompletedToday,
    currentStreak = currentStreak,
    completedValueToday = completedValueToday,
    weeklyCompletedCount = weeklyCompletedCount,
    todayNote = todayNote,
    todayQuitState = todayQuitState
)
