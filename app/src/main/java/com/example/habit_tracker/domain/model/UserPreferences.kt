package com.example.habit_tracker.domain.model

import java.time.DayOfWeek

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ThemePreset(val label: String, val requiredLevel: Int = 1) {
    NORD_SLATE("Nord Slate", 1),
    AMOLED_MIDNIGHT("AMOLED Midnight", 1),
    FOREST_EMERALD("Forest Emerald", 1),
    SUNSET_TERRACOTTA("Sunset Terracotta", 1),
    LAVENDER_DUSK("Lavender Dusk", 1),
    CYBER_NEON("Cyber Neon", 2),
    SAKURA("Sakura", 5),
    OCEANIC("Oceanic", 7),
    MONOCHROME_INK("Monochrome Ink", 8)
}

enum class CardStyle(val label: String) {
    ELEVATED("Elevated"),
    OUTLINED("Outlined"),
    TONAL("Tonal")
}

enum class HeatmapCellShape(val label: String, val requiredLevel: Int = 1) {
    ROUNDED("Rounded", 1),
    CIRCLE("Circle", 1),
    SHARP("Sharp", 1),
    DIAMOND("Diamond", 4)
}

enum class DashboardViewMode {
    HEATMAP_GRID,
    FIVE_DAY_MATRIX,
    TODAY_LIST,
    QUESTS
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
    val habitSortMode: HabitSortMode = HabitSortMode.CUSTOM_ORDER,
    val gamificationEnabled: Boolean = true
)
