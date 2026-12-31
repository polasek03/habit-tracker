package com.example.habit_tracker.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.preferences.GamificationRepository
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.reminder.NoOpReminderScheduler
import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.HeatmapCalculator
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.logic.StreakCalculator
import com.example.habit_tracker.domain.model.DashboardViewMode
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import com.example.habit_tracker.domain.model.HabitSubtask
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.toQuitDayState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class HomeDashboardViewModel(
    private val habitRepository: HabitRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
    private val gamificationRepository: GamificationRepository? = null,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val today: LocalDate = todayProvider()
    private val last5Days: List<LocalDate> = (4L downTo 0L).map { today.minusDays(it) }

    val uiState: StateFlow<HomeDashboardUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeLogsInRange(today.minusWeeks(53), today),
        userPreferencesRepository.preferencesFlow
    ) { activeHabits, logs, prefs ->
        val logsByHabit = logs.groupBy { it.habitId }
        val thirtyDaysStart = today.minusDays(29)
        val customOrderedHabits = ScheduleUtils.sortHabits(
            habits = activeHabits,
            sortMode = HabitSortMode.CUSTOM_ORDER,
            today = today
        )
        val displayHabits = ScheduleUtils.sortHabits(
            habits = activeHabits,
            sortMode = prefs.habitSortMode,
            today = today
        )

        val customOrderedItems = customOrderedHabits.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val completedDates: Set<LocalDate> = habitLogs
                .filter { it.isCompleted }
                .map { it.date }
                .toSet()
            val valuesByDate: Map<LocalDate, Double> = habitLogs
                .associate { it.date to it.completedValue }
            val notesByDate: Map<LocalDate, String> = habitLogs
                .filter { it.note.isNotBlank() }
                .associate { it.date to it.note }
            val subtaskMasksByDate: Map<LocalDate, Int> = habitLogs
                .filter { it.completedSubtaskMask != 0 }
                .associate { it.date to it.completedSubtaskMask }
            val slipDates: Set<LocalDate> = habitLogs
                .filter { habit.type == HabitType.QUIT && it.toQuitDayState() == QuitDayState.SLIPPED }
                .map { it.date }
                .toSet()
            val resistedDates: Set<LocalDate> = habitLogs
                .filter { habit.type == HabitType.QUIT && it.toQuitDayState() == QuitDayState.RESISTED }
                .map { it.date }
                .toSet()
            val todayLog = habitLogs.firstOrNull { it.date == today }
            val completedValueToday = todayLog?.completedValue ?: 0.0
            val todaySubtaskMask = todayLog?.completedSubtaskMask ?: 0
            val todayQuitState = if (habit.type == HabitType.QUIT) {
                todayLog?.toQuitDayState() ?: QuitDayState.CLEAN
            } else {
                QuitDayState.CLEAN
            }
            val isSlippedToday = today in slipDates
            val todayNote = todayLog?.note.orEmpty()
            val isScheduledToday = ScheduleUtils.isScheduledOn(habit, today)
            val weeklyCompletedCount = StreakCalculator.completionsInCurrentWeek(
                completedDates = completedDates,
                today = today,
                weekStartDay = prefs.weekStartDay
            )
            val streaks = StreakCalculator.calculateStreaks(
                habit = habit,
                completedDates = completedDates,
                today = today,
                weekStartDay = prefs.weekStartDay,
                slipDates = slipDates
            )
            val completionRate30d = HeatmapCalculator.calculateCompletionRate(
                scheduledDays = habit.scheduledDays,
                completedDates = completedDates,
                startDate = thirtyDaysStart,
                endDate = today
            )
            val heatmap = when (habit.type) {
                HabitType.MULTITASK -> HeatmapCalculator.buildMultitaskHabitHeatmap(
                    masksByDate = subtaskMasksByDate,
                    totalSubtasks = habit.subtasks.size,
                    today = today,
                    weekStartDay = prefs.weekStartDay
                )
                HabitType.QUIT -> HeatmapCalculator.buildQuitHabitHeatmap(
                    createdAt = habit.createdAt,
                    slipDates = slipDates,
                    resistedDates = resistedDates,
                    today = today,
                    weekStartDay = prefs.weekStartDay
                )
                HabitType.MEASURABLE -> HeatmapCalculator.buildMeasurableHabitHeatmap(
                    valuesByDate = valuesByDate,
                    targetValue = habit.targetValue,
                    today = today,
                    weekStartDay = prefs.weekStartDay
                )
                HabitType.YES_NO -> HeatmapCalculator.buildHabitHeatmap(
                    completedDates = completedDates,
                    today = today,
                    weekStartDay = prefs.weekStartDay
                )
            }

            HomeHabitItem(
                habit = habit,
                isScheduledToday = isScheduledToday,
                isCompletedToday = today in completedDates,
                completedValueToday = completedValueToday,
                weeklyCompletedCount = weeklyCompletedCount,
                currentStreak = streaks.currentStreak,
                longestStreak = streaks.longestStreak,
                completionRate30d = completionRate30d,
                totalCompletions = completedDates.size,
                completedDates = completedDates,
                valuesByDate = valuesByDate,
                notesByDate = notesByDate,
                heatmap = heatmap,
                todayNote = todayNote,
                subtaskMasksByDate = subtaskMasksByDate,
                todaySubtaskMask = todaySubtaskMask,
                slipDates = slipDates,
                isSlippedToday = isSlippedToday,
                resistedDates = resistedDates,
                todayQuitState = todayQuitState
            )
        }

        val itemsById = customOrderedItems.associateBy { it.habit.id }
        val displayItems = displayHabits.mapNotNull { itemsById[it.id] }

        HomeDashboardUiState(
            today = today,
            last5Days = last5Days,
            weekStartDay = prefs.weekStartDay,
            viewMode = prefs.dashboardViewMode,
            sortMode = prefs.habitSortMode,
            habits = displayItems,
            customOrderedHabits = customOrderedItems,
            isLoading = false,
            gamificationEnabled = prefs.gamificationEnabled
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeDashboardUiState(today = today, last5Days = last5Days)
        )

    fun setViewMode(mode: DashboardViewMode) {
        viewModelScope.launch {
            userPreferencesRepository.setDashboardViewMode(mode)
        }
    }

    fun toggleHabitOnDate(habit: Habit, date: LocalDate) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            val awardXp = uiState.value.gamificationEnabled
            when (habit.type) {
                HabitType.MEASURABLE -> {
                    val currentValue = uiState.value.habits
                        .firstOrNull { it.habit.id == habit.id }
                        ?.valuesByDate
                        ?.get(date) ?: 0.0
                    val newValue = currentValue + 1.0
                    habitRepository.adjustHabitProgress(habit.id, date, 1.0, habit.targetValue)
                    if (awardXp) {
                        gamificationRepository?.addXpOnce("${date}:habit:${habit.id}:progress", 5, today)
                        if (newValue >= habit.targetValue) {
                            gamificationRepository?.addXpOnce("${date}:habit:${habit.id}:target", 5, today)
                        }
                    }
                }
                HabitType.QUIT -> {
                    val newState = habitRepository.cycleQuitDayState(habit.id, date)
                    if (newState == QuitDayState.RESISTED && awardXp) {
                        gamificationRepository?.addXpOnce("${date}:quit_resisted:${habit.id}", 15, today)
                    }
                }
                else -> {
                    val completed = habitRepository.toggleHabitCompletion(habit.id, date)
                    if (completed && awardXp) {
                        gamificationRepository?.addXpOnce("${date}:habit:${habit.id}", 10, today)
                    }
                }
            }
        }
    }

    fun toggleHabitSubtask(habit: Habit, date: LocalDate, subtaskIndex: Int) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            val currentMask = uiState.value.habits
                .firstOrNull { it.habit.id == habit.id }
                ?.subtaskMasksByDate
                ?.get(date) ?: 0
            val wasChecked = subtaskIndex in habit.subtasks.indices &&
                (currentMask and (1 shl subtaskIndex)) != 0
            habitRepository.toggleHabitSubtask(habit.id, date, subtaskIndex, habit.subtasks.size)
            if (subtaskIndex in habit.subtasks.indices && !wasChecked && uiState.value.gamificationEnabled) {
                gamificationRepository?.addXpOnce("${date}:subtask:${habit.id}:${subtaskIndex}", 8, today)
            }
        }
    }

    fun setHabitValueOnDate(habit: Habit, date: LocalDate, value: Double) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            habitRepository.setHabitProgress(habit.id, date, value, habit.targetValue)
        }
    }

    fun adjustHabitProgress(habit: Habit, delta: Double) {
        viewModelScope.launch {
            val currentValue = uiState.value.habits
                .firstOrNull { it.habit.id == habit.id }
                ?.completedValueToday ?: 0.0
            val newValue = currentValue + delta
            habitRepository.adjustHabitProgress(habit.id, today, delta, habit.targetValue)
            if (delta > 0 && uiState.value.gamificationEnabled) {
                gamificationRepository?.addXpOnce("${today}:habit:${habit.id}:progress", 5, today)
                if (newValue >= habit.targetValue) {
                    gamificationRepository?.addXpOnce("${today}:habit:${habit.id}:target", 5, today)
                }
            }
        }
    }

    fun saveHabitNote(habitId: Long, date: LocalDate, note: String) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            habitRepository.saveHabitNote(habitId, date, note)
        }
    }

    fun saveHabit(
        existingHabit: Habit?,
        name: String,
        description: String,
        colorHex: Long,
        scheduledDays: Set<DayOfWeek>,
        reminderTime: LocalTime? = null,
        iconName: String = existingHabit?.iconName ?: "check_circle",
        type: HabitType = existingHabit?.type ?: HabitType.YES_NO,
        targetValue: Double = existingHabit?.targetValue ?: 1.0,
        unit: String = existingHabit?.unit ?: "",
        weeklyTarget: Int? = existingHabit?.weeklyTarget,
        subtasks: List<HabitSubtask> = existingHabit?.subtasks.orEmpty()
    ) {
        val trimmedName = name.trim()
        val trimmedDescription = description.trim()
        val trimmedUnit = unit.trim()
        val finalSubtasks = if (type == HabitType.MULTITASK) subtasks else emptyList()
        if (trimmedName.isEmpty() || scheduledDays.isEmpty()) return

        viewModelScope.launch {
            if (existingHabit == null) {
                val newHabit = Habit(
                    name = trimmedName,
                    description = trimmedDescription,
                    type = type,
                    targetValue = targetValue,
                    unit = trimmedUnit,
                    weeklyTarget = weeklyTarget,
                    colorHex = colorHex,
                    iconName = iconName,
                    scheduledDays = scheduledDays,
                    reminderTime = reminderTime,
                    sortOrder = uiState.value.habits.size,
                    createdAt = today,
                    subtasks = finalSubtasks
                )
                val newId = habitRepository.createHabit(newHabit)
                if (reminderTime != null) {
                    reminderScheduler.scheduleReminder(newHabit.copy(id = newId))
                }
            } else {
                val updated = existingHabit.copy(
                    name = trimmedName,
                    description = trimmedDescription,
                    type = type,
                    targetValue = targetValue,
                    unit = trimmedUnit,
                    weeklyTarget = weeklyTarget,
                    colorHex = colorHex,
                    iconName = iconName,
                    scheduledDays = scheduledDays,
                    reminderTime = reminderTime,
                    subtasks = finalSubtasks
                )
                habitRepository.updateHabit(updated)
                if (reminderTime != null) {
                    reminderScheduler.scheduleReminder(updated)
                } else {
                    reminderScheduler.cancelReminder(updated.id)
                }
            }
        }
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.setHabitArchived(habitId, true)
            reminderScheduler.cancelReminder(habitId)
        }
    }

    fun unarchiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.setHabitArchived(habitId, false)
            val habit = habitRepository.observeHabitById(habitId).firstOrNull()
            if (habit != null && habit.reminderTime != null) {
                reminderScheduler.scheduleReminder(habit)
            }
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(habitId)
            habitRepository.deleteHabit(habitId)
        }
    }

    fun reorderHabits(orderedIds: List<Long>) {
        viewModelScope.launch {
            habitRepository.updateHabitOrders(orderedIds)
            userPreferencesRepository.setHabitSortMode(HabitSortMode.CUSTOM_ORDER)
        }
    }

    companion object {
        fun factory(
            habitRepository: HabitRepository,
            userPreferencesRepository: UserPreferencesRepository,
            reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
            gamificationRepository: GamificationRepository? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeDashboardViewModel(
                        habitRepository = habitRepository,
                        userPreferencesRepository = userPreferencesRepository,
                        reminderScheduler = reminderScheduler,
                        gamificationRepository = gamificationRepository
                    ) as T
                }
            }
    }
}
