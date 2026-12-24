package com.example.habit_tracker.domain.model

import java.time.DayOfWeek

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY
)
