package com.example.habit_tracker.ui.screens.stats

import androidx.compose.runtime.Immutable
import com.example.habit_tracker.domain.logic.HeatmapGrid
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.QuitDayState
import java.time.DayOfWeek
import java.time.LocalDate

@Immutable
data class HabitHeatmapStats(
    val habit: Habit,
    val isCompletedToday: Boolean,
    val completedValueToday: Double = 0.0,
    val weeklyCompletedCount: Int = 0,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate30d: Float,
    val totalCompletions: Int,
    val completedDates: Set<LocalDate>,
    val notesByDate: Map<LocalDate, String> = emptyMap(),
    val valuesByDate: Map<LocalDate, Double> = emptyMap(),
    val subtaskMasksByDate: Map<LocalDate, Int> = emptyMap(),
    val slipDates: Set<LocalDate> = emptySet(),
    val isSlippedToday: Boolean = false,
    val resistedDates: Set<LocalDate> = emptySet(),
    val todayQuitState: QuitDayState = QuitDayState.CLEAN,
    val heatmap: HeatmapGrid
)

@Immutable
data class StatsUiState(
    val today: LocalDate = LocalDate.now(),
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val overallHeatmap: HeatmapGrid? = null,
    val totalCompletionsThisYear: Int = 0,
    val activeHabitCount: Int = 0,
    val habitStats: List<HabitHeatmapStats> = emptyList(),
    val isLoading: Boolean = true
)
