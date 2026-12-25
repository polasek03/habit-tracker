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
        val streaks = StreakCalculator.calculateStreaks(
            scheduledDays = habit.scheduledDays,
            completedDates = completedDates,
            today = today
        )
        val completionRate30d = HeatmapCalculator.calculateCompletionRate(
            scheduledDays = habit.scheduledDays,
            completedDates = completedDates,
            startDate = today.minusDays(29),
            endDate = today
        )
        val heatmap = HeatmapCalculator.buildHabitHeatmap(
            completedDates = completedDates,
            today = today,
            weekStartDay = prefs.weekStartDay
        )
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
            currentStreak = streaks.currentStreak,
            longestStreak = streaks.longestStreak,
            completionRate30d = completionRate30d,
            totalCompletions = completedDates.size,
            completedDates = completedDates,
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

    fun toggleToday() {
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, today)
        }
    }

    fun toggleDate(date: LocalDate) {
        if (date.isAfter(today)) return
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, date)
        }
    }

    fun updateHabit(
        name: String,
        description: String,
        colorHex: Long,
        iconName: String,
        scheduledDays: Set<DayOfWeek>,
        reminderTime: LocalTime?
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
            reminderTime = reminderTime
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
