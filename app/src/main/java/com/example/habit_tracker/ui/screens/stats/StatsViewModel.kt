package com.example.habit_tracker.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.HeatmapCalculator
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.logic.StreakCalculator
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
import java.time.LocalDate

class StatsViewModel(
    private val habitRepository: HabitRepository,
    preferencesFlow: Flow<UserPreferences>,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val today: LocalDate = todayProvider()

    val uiState: StateFlow<StatsUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeLogsInRange(today.minusWeeks(53), today),
        preferencesFlow
    ) { activeHabits, logs, prefs ->
        val activeHabitIds = activeHabits.mapTo(hashSetOf()) { it.id }
        val activeLogs = logs.filter { it.habitId in activeHabitIds }
        val activeCompletedLogs = activeLogs.filter { it.isCompleted }

        val logsByHabit = activeLogs.groupBy { it.habitId }
        val completedDatesByHabit: Map<Long, Set<LocalDate>> = activeCompletedLogs
            .groupBy(
                keySelector = { it.habitId },
                valueTransform = { it.date }
            )
            .mapValues { (_, dates) -> dates.toSet() }

        val thirtyDaysStart = today.minusDays(29)
        val yearStart = today.minusDays(364)

        val sortedActiveHabits = ScheduleUtils.sortHabits(activeHabits, prefs.habitSortMode, today)
        val habitStats = sortedActiveHabits.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val completedDates = completedDatesByHabit[habit.id].orEmpty()
            val notesByDate = habitLogs
                .filter { it.note.isNotBlank() }
                .associate { it.date to it.note }
            val positiveValuesByDate = habitLogs
                .filter { it.completedValue > 0.0 }
                .associate { it.date to it.completedValue }
            val subtaskMasksByDate = habitLogs
                .filter { it.completedSubtaskMask != 0 }
                .associate { it.date to it.completedSubtaskMask }
            val slipDates = if (habit.type == HabitType.QUIT) {
                habitLogs
                    .filter { it.toQuitDayState() == QuitDayState.SLIPPED }
                    .map { it.date }
                    .toSet()
            } else {
                emptySet()
            }
            val resistedDates = if (habit.type == HabitType.QUIT) {
                habitLogs
                    .filter { it.toQuitDayState() == QuitDayState.RESISTED }
                    .map { it.date }
                    .toSet()
            } else {
                emptySet()
            }
            val isSlippedToday = today in slipDates
            val todayLog = habitLogs.firstOrNull { it.date == today }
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
            val streakStats = StreakCalculator.calculateStreaks(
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
                HabitType.MEASURABLE -> {
                    val valuesByDate = habitLogs.associate { it.date to it.completedValue }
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
            HabitHeatmapStats(
                habit = habit,
                isCompletedToday = today in completedDates,
                completedValueToday = completedValueToday,
                weeklyCompletedCount = weeklyCompletedCount,
                currentStreak = streakStats.currentStreak,
                longestStreak = streakStats.longestStreak,
                completionRate30d = completionRate30d,
                totalCompletions = completedDates.size,
                completedDates = completedDates,
                notesByDate = notesByDate,
                valuesByDate = positiveValuesByDate,
                subtaskMasksByDate = subtaskMasksByDate,
                slipDates = slipDates,
                isSlippedToday = isSlippedToday,
                resistedDates = resistedDates,
                todayQuitState = todayQuitState,
                heatmap = heatmap
            )
        }

        val overallHeatmap = HeatmapCalculator.buildOverallHeatmap(
            habits = activeHabits,
            completedLogs = activeCompletedLogs,
            today = today,
            weekStartDay = prefs.weekStartDay
        )

        val totalCompletionsThisYear = activeCompletedLogs.count { log ->
            !log.date.isBefore(yearStart) && !log.date.isAfter(today)
        }

        StatsUiState(
            today = today,
            weekStartDay = prefs.weekStartDay,
            overallHeatmap = overallHeatmap,
            totalCompletionsThisYear = totalCompletionsThisYear,
            activeHabitCount = activeHabits.size,
            habitStats = habitStats,
            isLoading = false
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(today = today)
    )

    fun toggleHabitToday(habitId: Long) {
        val habit = uiState.value.habitStats.firstOrNull { it.habit.id == habitId }?.habit
        viewModelScope.launch {
            when (habit?.type) {
                HabitType.MEASURABLE -> habitRepository.adjustHabitProgress(habitId, today, 1.0, habit.targetValue)
                HabitType.QUIT -> habitRepository.cycleQuitDayState(habitId, today)
                else -> habitRepository.toggleHabitCompletion(habitId, today)
            }
        }
    }

    fun toggleHabitOnDate(habitId: Long, date: LocalDate) {
        if (date.isAfter(today)) return
        val habit = uiState.value.habitStats.firstOrNull { it.habit.id == habitId }?.habit
        viewModelScope.launch {
            if (habit?.type == HabitType.QUIT) {
                habitRepository.cycleQuitDayState(habitId, date)
            } else {
                habitRepository.toggleHabitCompletion(habitId, date)
            }
        }
    }

    fun toggleHabitSubtask(habitId: Long, date: LocalDate, subtaskIndex: Int) {
        if (date.isAfter(today)) return
        val habit = uiState.value.habitStats.firstOrNull { it.habit.id == habitId }?.habit ?: return
        viewModelScope.launch {
            habitRepository.toggleHabitSubtask(habitId, date, subtaskIndex, habit.subtasks.size)
        }
    }

    fun setHabitValueOnDate(habitId: Long, date: LocalDate, value: Double) {
        if (date.isAfter(today)) return
        val habit = uiState.value.habitStats.firstOrNull { it.habit.id == habitId }?.habit ?: return
        viewModelScope.launch {
            habitRepository.setHabitProgress(habitId, date, value, habit.targetValue)
        }
    }

    fun saveHabitNote(habitId: Long, date: LocalDate, note: String) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            habitRepository.saveHabitNote(habitId, date, note)
        }
    }

    companion object {
        fun factory(
            habitRepository: HabitRepository,
            userPreferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StatsViewModel(
                    habitRepository = habitRepository,
                    preferencesFlow = userPreferencesRepository.preferencesFlow
                ) as T
            }
        }
    }
}
