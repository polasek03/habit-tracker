package com.example.habit_tracker.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.backup.BackupSummary
import com.example.habit_tracker.data.backup.HabitBackupManager
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.domain.model.ThemeMode
import com.example.habit_tracker.domain.model.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

class SettingsViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val backupManager: HabitBackupManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = userPreferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            userPreferencesRepository.setThemeMode(mode)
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

    suspend fun exportBackupJson(): Result<String> = runCatching {
        backupManager.exportJson()
    }

    suspend fun importBackupJson(json: String): Result<BackupSummary> = runCatching {
        backupManager.importJson(json)
    }

    companion object {
        fun factory(
            userPreferencesRepository: UserPreferencesRepository,
            backupManager: HabitBackupManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return SettingsViewModel(
                    userPreferencesRepository = userPreferencesRepository,
                    backupManager = backupManager
                ) as T
            }
        }
    }
}
