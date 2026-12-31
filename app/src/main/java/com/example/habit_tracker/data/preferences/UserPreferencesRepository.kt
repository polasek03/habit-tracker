package com.example.habit_tracker.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.habit_tracker.domain.model.CardStyle
import com.example.habit_tracker.domain.model.DashboardViewMode
import com.example.habit_tracker.domain.model.HabitSortMode
import com.example.habit_tracker.domain.model.HeatmapCellShape
import com.example.habit_tracker.domain.model.ThemeMode
import com.example.habit_tracker.domain.model.ThemePreset
import com.example.habit_tracker.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val HEATMAP_CELL_SHAPE = stringPreferencesKey("heatmap_cell_shape")
        val DASHBOARD_VIEW_MODE = stringPreferencesKey("dashboard_view_mode")
        val HABIT_SORT_MODE = stringPreferencesKey("habit_sort_mode")
        val GAMIFICATION_ENABLED = booleanPreferencesKey("gamification_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val themeMode = prefs[Keys.THEME_MODE]
                ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                ?: ThemeMode.SYSTEM

            val themePreset = prefs[Keys.THEME_PRESET]
                ?.let { raw -> runCatching { ThemePreset.valueOf(raw) }.getOrNull() }
                ?: ThemePreset.NORD_SLATE

            val useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false

            val weekStartDay = prefs[Keys.WEEK_START_DAY]
                ?.let { raw -> runCatching { DayOfWeek.valueOf(raw) }.getOrNull() }
                ?: DayOfWeek.MONDAY

            val cardStyle = prefs[Keys.CARD_STYLE]
                ?.let { raw -> runCatching { CardStyle.valueOf(raw) }.getOrNull() }
                ?: CardStyle.ELEVATED

            val compactMode = prefs[Keys.COMPACT_MODE] ?: false

            val heatmapCellShape = prefs[Keys.HEATMAP_CELL_SHAPE]
                ?.let { raw -> runCatching { HeatmapCellShape.valueOf(raw) }.getOrNull() }
                ?: HeatmapCellShape.ROUNDED

            val dashboardViewMode = prefs[Keys.DASHBOARD_VIEW_MODE]
                ?.let { raw -> runCatching { DashboardViewMode.valueOf(raw) }.getOrNull() }
                ?: DashboardViewMode.FIVE_DAY_MATRIX

            val habitSortMode = prefs[Keys.HABIT_SORT_MODE]
                ?.let { raw -> runCatching { HabitSortMode.valueOf(raw) }.getOrNull() }
                ?: HabitSortMode.CUSTOM_ORDER

            val gamificationEnabled = prefs[Keys.GAMIFICATION_ENABLED] ?: true

            UserPreferences(
                themeMode = themeMode,
                themePreset = themePreset,
                useDynamicColor = useDynamicColor,
                weekStartDay = weekStartDay,
                cardStyle = cardStyle,
                compactMode = compactMode,
                heatmapCellShape = heatmapCellShape,
                dashboardViewMode = dashboardViewMode,
                habitSortMode = habitSortMode,
                gamificationEnabled = gamificationEnabled
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.name
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setWeekStartDay(day: DayOfWeek) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.WEEK_START_DAY] = day.name
        }
    }

    suspend fun setCardStyle(style: CardStyle) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.CARD_STYLE] = style.name
        }
    }

    suspend fun setCompactMode(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.COMPACT_MODE] = enabled
        }
    }

    suspend fun setHeatmapCellShape(shape: HeatmapCellShape) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.HEATMAP_CELL_SHAPE] = shape.name
        }
    }

    suspend fun setDashboardViewMode(mode: DashboardViewMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_VIEW_MODE] = mode.name
        }
    }

    suspend fun setHabitSortMode(mode: HabitSortMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.HABIT_SORT_MODE] = mode.name
        }
    }

    suspend fun setGamificationEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.GAMIFICATION_ENABLED] = enabled
        }
    }
}
