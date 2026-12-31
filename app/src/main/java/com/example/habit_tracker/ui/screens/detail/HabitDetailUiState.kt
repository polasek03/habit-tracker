package com.example.habit_tracker.ui.screens.detail

import androidx.compose.runtime.Immutable
import com.example.habit_tracker.domain.logic.HeatmapGrid
import com.example.habit_tracker.domain.logic.MonthlyCompletionBar
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.QuitDayState
import java.time.DayOfWeek
import java.time.LocalDate

@Immutable
data class HabitDetailUiState(
    val habit: Habit? = null,
    val today: LocalDate = LocalDate.now(),
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val isCompletedToday: Boolean = false,
    val completedValueToday: Double = 0.0,
    val weeklyCompletedCount: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val completionRate30d: Float = 0f,
    val totalCompletions: Int = 0,
    val completedDates: Set<LocalDate> = emptySet(),
    val notesByDate: Map<LocalDate, String> = emptyMap(),
    val valuesByDate: Map<LocalDate, Double> = emptyMap(),
    val subtaskMasksByDate: Map<LocalDate, Int> = emptyMap(),
    val todaySubtaskMask: Int = 0,
    val slipDates: Set<LocalDate> = emptySet(),
    val isSlippedToday: Boolean = false,
    val resistedDates: Set<LocalDate> = emptySet(),
    val todayQuitState: QuitDayState = QuitDayState.CLEAN,
    val heatmap: HeatmapGrid? = null,
    val monthlyBars: List<MonthlyCompletionBar> = emptyList(),
    val recentCompletedDates: List<LocalDate> = emptyList(),
    val isLoading: Boolean = true,
    val notFound: Boolean = false
)
