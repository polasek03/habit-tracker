package com.example.habit_tracker.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.reminder.NoOpReminderScheduler
import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.logic.StreakCalculator
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSubtask
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.UserPreferences
import com.example.habit_tracker.domain.model.toQuitDayState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

class TodayViewModel(
    private val habitRepository: HabitRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
    preferencesFlow: Flow<UserPreferences> = MutableStateFlow(UserPreferences()),
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val today: LocalDate = todayProvider()

    val uiState: StateFlow<TodayUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeArchivedHabits(),
        habitRepository.observeLogsInRange(today.minusDays(365), today),
        preferencesFlow
    ) { activeHabits, archivedHabits, logs, prefs ->
        val logsByHabit = logs.groupBy { it.habitId }

        val sortedActiveHabits = ScheduleUtils.sortHabits(activeHabits, prefs.habitSortMode, today)
        val items = sortedActiveHabits.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val completedDates: Set<LocalDate> = habitLogs
                .filter { it.isCompleted }
                .map { it.date }
                .toSet()
            val todayLog = habitLogs.firstOrNull { it.date == today }
            val completedValueToday = todayLog?.completedValue ?: 0.0
            val isCompletedToday = todayLog?.isCompleted == true
            val completedSubtaskMask = todayLog?.completedSubtaskMask ?: 0
            val slipDates = if (habit.type == HabitType.QUIT) {
                habitLogs
                    .filter { it.toQuitDayState() == QuitDayState.SLIPPED }
                    .map { it.date }
                    .toSet()
            } else {
                emptySet()
            }
            val isSlippedToday = today in slipDates
            val todayQuitState = if (habit.type == HabitType.QUIT) {
                todayLog?.toQuitDayState() ?: QuitDayState.CLEAN
            } else {
                QuitDayState.CLEAN
            }
            val weeklyCompletedCount = StreakCalculator.completionsInCurrentWeek(
                completedDates = completedDates,
                today = today,
                weekStartDay = prefs.weekStartDay
            )
            val currentStreak = StreakCalculator.calculateStreaks(
                habit = habit,
                completedDates = completedDates,
                today = today,
                weekStartDay = prefs.weekStartDay,
                slipDates = slipDates
            ).currentStreak
            TodayHabitItem(
                habit = habit,
                isCompletedToday = isCompletedToday,
                currentStreak = currentStreak,
                completedValueToday = completedValueToday,
                weeklyCompletedCount = weeklyCompletedCount,
                todayNote = todayLog?.note.orEmpty(),
                completedSubtaskMask = completedSubtaskMask,
                isSlippedToday = isSlippedToday,
                todayQuitState = todayQuitState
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
    }
        .flowOn(computationDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodayUiState(today = today)
        )

    fun toggleHabit(habitId: Long) {
        val habit = (uiState.value.scheduledToday + uiState.value.notScheduledToday)
            .firstOrNull { it.habit.id == habitId }?.habit
        viewModelScope.launch {
            if (habit?.type == HabitType.QUIT) {
                habitRepository.cycleQuitDayState(habitId, today)
            } else {
                habitRepository.toggleHabitCompletion(habitId, today)
            }
        }
    }

    fun toggleHabitSubtask(habit: Habit, subtaskIndex: Int) {
        viewModelScope.launch {
            habitRepository.toggleHabitSubtask(habit.id, today, subtaskIndex, habit.subtasks.size)
        }
    }

    fun adjustHabitProgress(habit: Habit, delta: Double) {
        viewModelScope.launch {
            habitRepository.adjustHabitProgress(habit.id, today, delta, habit.targetValue)
        }
    }

    fun setHabitProgress(habit: Habit, value: Double) {
        viewModelScope.launch {
            habitRepository.setHabitProgress(habit.id, today, value, habit.targetValue)
        }
    }

    fun saveTodayNote(habitId: Long, note: String) {
        viewModelScope.launch {
            habitRepository.saveHabitNote(habitId, today, note)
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
                    sortOrder = uiState.value.scheduledToday.size + uiState.value.notScheduledToday.size,
                    createdAt = today,
                    subtasks = subtasks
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
                    subtasks = subtasks
                )
                habitRepository.updateHabit(updated)
                reminderScheduler.scheduleReminder(updated)
            }
        }
    }

    fun reorderScheduledHabits(orderedScheduledIds: List<Long>) {
        viewModelScope.launch {
            habitRepository.updateHabitOrders(
                orderedScheduledIds + uiState.value.notScheduledToday.map { it.habit.id }
            )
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

    companion object {
        fun factory(
            habitRepository: HabitRepository,
            reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
            userPreferencesRepository: UserPreferencesRepository? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TodayViewModel(
                        habitRepository = habitRepository,
                        reminderScheduler = reminderScheduler,
                        preferencesFlow = userPreferencesRepository?.preferencesFlow
                            ?: MutableStateFlow(UserPreferences())
                    ) as T
                }
            }
    }
}
