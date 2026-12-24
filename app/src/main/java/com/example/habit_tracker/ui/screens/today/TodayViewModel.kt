package com.example.habit_tracker.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.logic.StreakCalculator
import com.example.habit_tracker.domain.model.Habit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

class TodayViewModel(
    private val habitRepository: HabitRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val today: LocalDate = todayProvider()

    val uiState: StateFlow<TodayUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeArchivedHabits(),
        habitRepository.observeLogsInRange(today.minusDays(365), today)
    ) { activeHabits, archivedHabits, logs ->
        val completedDatesByHabit: Map<Long, Set<LocalDate>> = logs
            .filter { it.isCompleted }
            .groupBy(
                keySelector = { it.habitId },
                valueTransform = { it.date }
            )
            .mapValues { (_, dates) -> dates.toSet() }

        val items = activeHabits.map { habit ->
            val completedDates = completedDatesByHabit[habit.id].orEmpty()
            val streak = StreakCalculator.calculateStreaks(
                scheduledDays = habit.scheduledDays,
                completedDates = completedDates,
                today = today
            ).currentStreak
            TodayHabitItem(
                habit = habit,
                isCompletedToday = today in completedDates,
                currentStreak = streak
            )
        }

        val (scheduledToday, notScheduledToday) = items.partition { item ->
            ScheduleUtils.isScheduledOn(item.habit, today)
        }

        TodayUiState(
            today = today,
            scheduledToday = scheduledToday,
            notScheduledToday = notScheduledToday,
            archivedHabits = archivedHabits,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(today = today)
    )

    fun toggleHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.toggleHabitCompletion(habitId, today)
        }
    }

    fun saveHabit(
        existingHabit: Habit?,
        name: String,
        description: String,
        colorHex: Long,
        scheduledDays: Set<DayOfWeek>
    ) {
        val trimmedName = name.trim()
        val trimmedDescription = description.trim()
        if (trimmedName.isEmpty() || scheduledDays.isEmpty()) return

        viewModelScope.launch {
            if (existingHabit == null) {
                habitRepository.createHabit(
                    Habit(
                        name = trimmedName,
                        description = trimmedDescription,
                        colorHex = colorHex,
                        scheduledDays = scheduledDays,
                        createdAt = today
                    )
                )
            } else {
                habitRepository.updateHabit(
                    existingHabit.copy(
                        name = trimmedName,
                        description = trimmedDescription,
                        colorHex = colorHex,
                        scheduledDays = scheduledDays
                    )
                )
            }
        }
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.setHabitArchived(habitId, true)
        }
    }

    fun unarchiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.setHabitArchived(habitId, false)
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habitId)
        }
    }

    companion object {
        fun factory(habitRepository: HabitRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodayViewModel(habitRepository) as T
                }
            }
    }
}
