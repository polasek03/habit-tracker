package com.example.habit_tracker.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.reminder.NoOpReminderScheduler
import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.HeatmapCalculator
import com.example.habit_tracker.domain.logic.MonthlyStatsCalculator
import com.example.habit_tracker.domain.logic.StreakCalculator
import com.example.habit_tracker.domain.model.HabitSubtask
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.UserPreferences
import com.example.habit_tracker.domain.model.toQuitDayState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class HabitDetailViewModel(
    private val habitId: Long,
    private val habitRepository: HabitRepository,
    preferencesFlow: Flow<UserPreferences>,
    private val reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val today: LocalDate = todayProvider()

    val uiState: StateFlow<HabitDetailUiState> = combine(
        habitRepository.observeHabitById(habitId),
        habitRepository.observeLogsForHabit(habitId),
        preferencesFlow
    ) { habit, logs, prefs ->
        if (habit == null) {
            return@combine HabitDetailUiState(
                today = today,
                isLoading = false,
                notFound = true
            )
        }

        val completedDates = logs.filter { it.isCompleted }.map { it.date }.toSet()
        val notesByDate = logs
            .filter { it.note.isNotBlank() }
            .associate { it.date to it.note }
        val positiveValuesByDate = logs
            .filter { it.completedValue > 0.0 }
            .associate { it.date to it.completedValue }
        val subtaskMasksByDate = logs
            .filter { it.completedSubtaskMask != 0 }
            .associate { it.date to it.completedSubtaskMask }
        val todaySubtaskMask = subtaskMasksByDate[today] ?: 0
        val slipDates = if (habit.type == HabitType.QUIT) {
            logs
                .filter { it.toQuitDayState() == QuitDayState.SLIPPED }
                .map { it.date }
                .toSet()
        } else {
            emptySet()
        }
        val resistedDates = if (habit.type == HabitType.QUIT) {
            logs
                .filter { it.toQuitDayState() == QuitDayState.RESISTED }
                .map { it.date }
                .toSet()
        } else {
            emptySet()
        }
        val isSlippedToday = today in slipDates
        val todayLog = logs.firstOrNull { it.date == today }
        val todayQuitState = if (habit.type == HabitType.QUIT) {
            todayLog?.toQuitDayState() ?: QuitDayState.CLEAN
        } else {
            QuitDayState.CLEAN
        }
        val completedValueToday = todayLog?.completedValue ?: 0.0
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
            startDate = today.minusDays(29),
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
            HabitType.MEASURABLE -> {
                val valuesByDate = logs.associate { it.date to it.completedValue }
                HeatmapCalculator.buildMeasurableHabitHeatmap(
                    valuesByDate = valuesByDate,
                    targetValue = habit.targetValue,
                    today = today,
                    weekStartDay = prefs.weekStartDay
                )
            }
            else -> HeatmapCalculator.buildHabitHeatmap(
                completedDates = completedDates,
                today = today,
                weekStartDay = prefs.weekStartDay
            )
        }
        val monthlyBars = MonthlyStatsCalculator.calculateLastMonths(
            scheduledDays = habit.scheduledDays,
            completedDates = completedDates,
            today = today
        )
        val recentCompletedDates = completedDates.sortedDescending().take(15)

        HabitDetailUiState(
            habit = habit,
            today = today,
            weekStartDay = prefs.weekStartDay,
            isCompletedToday = today in completedDates,
            completedValueToday = completedValueToday,
            weeklyCompletedCount = weeklyCompletedCount,
            currentStreak = streaks.currentStreak,
            longestStreak = streaks.longestStreak,
            completionRate30d = completionRate30d,
            totalCompletions = completedDates.size,
            completedDates = completedDates,
            notesByDate = notesByDate,
            valuesByDate = positiveValuesByDate,
            subtaskMasksByDate = subtaskMasksByDate,
            todaySubtaskMask = todaySubtaskMask,
            slipDates = slipDates,
            isSlippedToday = isSlippedToday,
            resistedDates = resistedDates,
            todayQuitState = todayQuitState,
            heatmap = heatmap,
            monthlyBars = monthlyBars,
            recentCompletedDates = recentCompletedDates,
            isLoading = false,
            notFound = false
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HabitDetailUiState(today = today)
        )

    fun setQuitStateToday(state: QuitDayState) {
        viewModelScope.launch {
            habitRepository.setQuitDayState(habitId, today, state)
        }
    }

    fun toggleToday() {
        val habit = uiState.value.habit
        viewModelScope.launch {
            if (habit?.type == HabitType.QUIT) {
                habitRepository.cycleQuitDayState(habitId, today)
            } else {
                habitRepository.toggleHabitCompletion(habitId, today)
            }
        }
    }

    fun toggleDate(date: LocalDate) {
        if (date.isAfter(today)) return
        val habit = uiState.value.habit
        viewModelScope.launch {
            if (habit?.type == HabitType.QUIT) {
                habitRepository.cycleQuitDayState(habitId, date)
            } else {
                habitRepository.toggleHabitCompletion(habitId, date)
            }
        }
    }

    fun toggleSubtask(date: LocalDate, subtaskIndex: Int) {
        if (date.isAfter(today)) return
        val habit = uiState.value.habit ?: return
        viewModelScope.launch {
            habitRepository.toggleHabitSubtask(habitId, date, subtaskIndex, habit.subtasks.size)
        }
    }

    fun saveHabitNote(date: LocalDate, note: String) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            habitRepository.saveHabitNote(habitId, date, note)
        }
    }

    fun adjustTodayProgress(delta: Double) {
        val habit = uiState.value.habit ?: return
        viewModelScope.launch {
            habitRepository.adjustHabitProgress(habitId, today, delta, habit.targetValue)
        }
    }

    fun setTodayProgress(value: Double) {
        val habit = uiState.value.habit ?: return
        viewModelScope.launch {
            habitRepository.setHabitProgress(habitId, today, value, habit.targetValue)
        }
    }

    fun setProgressOnDate(date: LocalDate, value: Double) {
        if (date.isAfter(today)) return
        val habit = uiState.value.habit ?: return
        viewModelScope.launch {
            habitRepository.setHabitProgress(habitId, date, value, habit.targetValue)
        }
    }

    fun updateHabit(
        name: String,
        description: String,
        colorHex: Long,
        iconName: String,
        scheduledDays: Set<DayOfWeek>,
        reminderTime: LocalTime?,
        type: HabitType = uiState.value.habit?.type ?: HabitType.YES_NO,
        targetValue: Double = uiState.value.habit?.targetValue ?: 1.0,
        unit: String = uiState.value.habit?.unit ?: "",
        weeklyTarget: Int? = uiState.value.habit?.weeklyTarget,
        subtasks: List<HabitSubtask> = uiState.value.habit?.subtasks.orEmpty()
    ) {
        val trimmedName = name.trim()
        val trimmedDescription = description.trim()
        if (trimmedName.isBlank() || scheduledDays.isEmpty()) return

        val current = uiState.value.habit ?: return
        val updated = current.copy(
            name = trimmedName,
            description = trimmedDescription,
            colorHex = colorHex,
            iconName = iconName,
            scheduledDays = scheduledDays,
            reminderTime = reminderTime,
            type = type,
            targetValue = targetValue,
            unit = unit,
            weeklyTarget = weeklyTarget,
            subtasks = subtasks
        )

        viewModelScope.launch {
            habitRepository.updateHabit(updated)
            reminderScheduler.scheduleReminder(updated)
        }
    }

    fun archiveHabit() {
        viewModelScope.launch {
            habitRepository.setHabitArchived(habitId, true)
            reminderScheduler.cancelReminder(habitId)
        }
    }

    fun deleteHabit() {
        viewModelScope.launch {
            reminderScheduler.cancelReminder(habitId)
            habitRepository.deleteHabit(habitId)
        }
    }

    companion object {
        fun factory(
            habitId: Long,
            habitRepository: HabitRepository,
            userPreferencesRepository: UserPreferencesRepository,
            reminderScheduler: ReminderScheduler = NoOpReminderScheduler
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HabitDetailViewModel(
                    habitId = habitId,
                    habitRepository = habitRepository,
                    preferencesFlow = userPreferencesRepository.preferencesFlow,
                    reminderScheduler = reminderScheduler
                ) as T
            }
        }
    }
}
