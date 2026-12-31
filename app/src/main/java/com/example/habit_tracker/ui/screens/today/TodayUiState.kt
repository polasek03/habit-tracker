package com.example.habit_tracker.ui.screens.today

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.QuitDayState
import java.time.LocalDate

data class TodayHabitItem(
    val habit: Habit,
    val isCompletedToday: Boolean,
    val currentStreak: Int,
    val completedValueToday: Double = 0.0,
    val weeklyCompletedCount: Int = 0,
    val todayNote: String = "",
    val completedSubtaskMask: Int = 0,
    val isSlippedToday: Boolean = false,
    val todayQuitState: QuitDayState = QuitDayState.CLEAN
)

data class TodayUiState(
    val today: LocalDate = LocalDate.now(),
    val scheduledToday: List<TodayHabitItem> = emptyList(),
    val notScheduledToday: List<TodayHabitItem> = emptyList(),
    val archivedHabits: List<Habit> = emptyList(),
    val isLoading: Boolean = true
) {
    val completedCount: Int
        get() = scheduledToday.count { it.isCompletedToday }

    val totalScheduledCount: Int
        get() = scheduledToday.size
}
