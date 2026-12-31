package com.example.habit_tracker.ui.screens.home

import androidx.compose.runtime.Immutable
import com.example.habit_tracker.domain.logic.HeatmapGrid
import com.example.habit_tracker.domain.model.DashboardViewMode
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import com.example.habit_tracker.domain.model.QuitDayState
import java.time.DayOfWeek
import java.time.LocalDate

@Immutable
data class HomeHabitItem(
    val habit: Habit,
    val isScheduledToday: Boolean,
    val isCompletedToday: Boolean,
    val completedValueToday: Double,
    val weeklyCompletedCount: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate30d: Float,
    val totalCompletions: Int,
    val completedDates: Set<LocalDate>,
    val valuesByDate: Map<LocalDate, Double>,
    val notesByDate: Map<LocalDate, String>,
    val heatmap: HeatmapGrid,
    val todayNote: String,
    val subtaskMasksByDate: Map<LocalDate, Int> = emptyMap(),
    val todaySubtaskMask: Int = 0,
    val slipDates: Set<LocalDate> = emptySet(),
    val isSlippedToday: Boolean = false,
    val resistedDates: Set<LocalDate> = emptySet(),
    val todayQuitState: QuitDayState = QuitDayState.CLEAN
)

@Immutable
data class HomeDashboardUiState(
    val today: LocalDate = LocalDate.now(),
    val last5Days: List<LocalDate> = emptyList(),
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val viewMode: DashboardViewMode = DashboardViewMode.FIVE_DAY_MATRIX,
    val sortMode: HabitSortMode = HabitSortMode.CUSTOM_ORDER,
    val habits: List<HomeHabitItem> = emptyList(),
    val customOrderedHabits: List<HomeHabitItem> = emptyList(),
    val isLoading: Boolean = true,
    val gamificationEnabled: Boolean = true
) {
    val scheduledToday: List<HomeHabitItem>
        get() = habits.filter { it.isScheduledToday }

    val notScheduledToday: List<HomeHabitItem>
        get() = habits.filterNot { it.isScheduledToday }

    val completedTodayCount: Int
        get() = scheduledToday.count { it.isCompletedToday }

    val totalScheduledTodayCount: Int
        get() = scheduledToday.size
}
