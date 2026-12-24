package com.example.habit_tracker.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.HeatmapCalculator
import com.example.habit_tracker.domain.logic.StreakCalculator
import com.example.habit_tracker.domain.model.UserPreferences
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
        val activeCompletedLogs = logs.filter { it.isCompleted && it.habitId in activeHabitIds }

        val completedDatesByHabit: Map<Long, Set<LocalDate>> = activeCompletedLogs
            .groupBy(
                keySelector = { it.habitId },
                valueTransform = { it.date }
            )
            .mapValues { (_, dates) -> dates.toSet() }

        val thirtyDaysStart = today.minusDays(29)
        val yearStart = today.minusDays(364)

        val habitStats = activeHabits.map { habit ->
            val completedDates = completedDatesByHabit[habit.id].orEmpty()
            val streakStats = StreakCalculator.calculateStreaks(
                scheduledDays = habit.scheduledDays,
                completedDates = completedDates,
                today = today
            )
            val completionRate30d = HeatmapCalculator.calculateCompletionRate(
                scheduledDays = habit.scheduledDays,
                completedDates = completedDates,
                startDate = thirtyDaysStart,
                endDate = today
            )
            val heatmap = HeatmapCalculator.buildHabitHeatmap(
                completedDates = completedDates,
                today = today,
                weekStartDay = prefs.weekStartDay
            )
            HabitHeatmapStats(
                habit = habit,
                isCompletedToday = today in completedDates,
                currentStreak = streakStats.currentStreak,
                longestStreak = streakStats.longestStreak,
                completionRate30d = completionRate30d,
                totalCompletions = completedDates.size,
                completedDates = completedDates,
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
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, today)
        }
    }

    fun toggleHabitOnDate(habitId: Long, date: LocalDate) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, date)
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
