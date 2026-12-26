package com.example.habit_tracker.domain.model

import java.time.DayOfWeek

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ThemePreset(val label: String) {
    NORD_SLATE("Nord Slate"),
    AMOLED_MIDNIGHT("AMOLED Midnight"),
    FOREST_EMERALD("Forest Emerald"),
    SUNSET_TERRACOTTA("Sunset Terracotta"),
    LAVENDER_DUSK("Lavender Dusk")
}

enum class CardStyle(val label: String) {
    ELEVATED("Elevated"),
    OUTLINED("Outlined"),
    TONAL("Tonal")
}

enum class HeatmapCellShape(val label: String) {
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    SHARP("Sharp")
}

enum class DashboardViewMode {
    HEATMAP_GRID,
    FIVE_DAY_MATRIX,
    TODAY_LIST
}

enum class HabitSortMode(val label: String) {
    CUSTOM_ORDER("Custom"),
    SCHEDULE_NEAREST("By Schedule")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePreset: ThemePreset = ThemePreset.NORD_SLATE,
    val useDynamicColor: Boolean = false,
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val cardStyle: CardStyle = CardStyle.ELEVATED,
    val compactMode: Boolean = false,
    val heatmapCellShape: HeatmapCellShape = HeatmapCellShape.ROUNDED,
    val dashboardViewMode: DashboardViewMode = DashboardViewMode.FIVE_DAY_MATRIX,
    val habitSortMode: HabitSortMode = HabitSortMode.CUSTOM_ORDER
)
