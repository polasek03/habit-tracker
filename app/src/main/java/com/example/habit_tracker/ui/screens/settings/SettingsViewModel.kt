package com.example.habit_tracker.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.backup.BackupSummary
import com.example.habit_tracker.data.backup.HabitBackupManager
import com.example.habit_tracker.data.preferences.GamificationRepository
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.reminder.NoOpReminderScheduler
import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.RankCalculator
import com.example.habit_tracker.domain.model.CardStyle
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import com.example.habit_tracker.domain.model.HeatmapCellShape
import com.example.habit_tracker.domain.model.RankInfo
import com.example.habit_tracker.domain.model.ThemeMode
import com.example.habit_tracker.domain.model.ThemePreset
import com.example.habit_tracker.domain.model.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

class SettingsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val backupManager: HabitBackupManager,
    private val habitRepository: HabitRepository,
    private val reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
    private val gamificationRepository: GamificationRepository? = null
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = userPreferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val rankInfo: StateFlow<RankInfo> = (gamificationRepository?.recordFlow?.map {
        RankCalculator.calculateRank(it.totalXp)
    } ?: flowOf(RankCalculator.calculateRank(0)))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RankCalculator.calculateRank(0)
        )

    val currentLevel: StateFlow<Int> = (gamificationRepository?.recordFlow?.map {
        RankCalculator.calculateRank(it.totalXp).level
    } ?: flowOf(1))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 1
        )

    val archivedHabits: StateFlow<List<Habit>> = habitRepository.observeArchivedHabits()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun setThemePreset(preset: ThemePreset) {
        viewModelScope.launch {
            userPreferencesRepository.setThemePreset(preset)
        }
    }

    fun setCardStyle(style: CardStyle) {
        viewModelScope.launch {
            userPreferencesRepository.setCardStyle(style)
        }
    }

    fun setCompactMode(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setCompactMode(enabled)
        }
    }

    fun setHeatmapCellShape(shape: HeatmapCellShape) {
        viewModelScope.launch {
            userPreferencesRepository.setHeatmapCellShape(shape)
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setUseDynamicColor(enabled)
        }
    }

    fun setWeekStartDay(day: DayOfWeek) {
        viewModelScope.launch {
            userPreferencesRepository.setWeekStartDay(day)
        }
    }

    fun setHabitSortMode(mode: HabitSortMode) {
        viewModelScope.launch {
            userPreferencesRepository.setHabitSortMode(mode)
        }
    }

    fun setGamificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setGamificationEnabled(enabled)
        }
    }

    fun debugAddXp(delta: Int) {
        viewModelScope.launch {
            gamificationRepository?.addXp(delta)
        }
    }

    fun debugLevelUp() {
        viewModelScope.launch {
            gamificationRepository?.debugAddNextLevel()
        }
    }

    fun debugResetProgress() {
        viewModelScope.launch {
            gamificationRepository?.debugResetProgress()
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

    suspend fun exportBackupJson(): Result<String> = runCatching {
        backupManager.exportJson()
    }

    suspend fun importBackupJson(json: String): Result<BackupSummary> = runCatching {
        backupManager.importJson(json)
    }

    companion object {
        fun factory(
            userPreferencesRepository: UserPreferencesRepository,
            backupManager: HabitBackupManager,
            habitRepository: HabitRepository,
            reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
            gamificationRepository: GamificationRepository? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return SettingsViewModel(
                    userPreferencesRepository = userPreferencesRepository,
                    backupManager = backupManager,
                    habitRepository = habitRepository,
                    reminderScheduler = reminderScheduler,
                    gamificationRepository = gamificationRepository
                ) as T
            }
        }
    }
}
