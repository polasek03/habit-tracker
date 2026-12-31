package com.example.habit_tracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.habit_tracker.domain.model.CardStyle
import com.example.habit_tracker.domain.model.HeatmapCellShape
import com.example.habit_tracker.domain.model.ThemeMode
import com.example.habit_tracker.domain.model.ThemePreset

@Immutable
data class AppAppearance(
    val cardStyle: CardStyle = CardStyle.ELEVATED,
    val compactMode: Boolean = false,
    val heatmapCellShape: HeatmapCellShape = HeatmapCellShape.ROUNDED
)

val LocalHeatmapColors = staticCompositionLocalOf { LightHeatmapColors }
val LocalAppAppearance = staticCompositionLocalOf { AppAppearance() }

object HabitTheme {
    val heatmapColors: HeatmapColors
        @Composable get() = LocalHeatmapColors.current

    val appearance: AppAppearance
        @Composable get() = LocalAppAppearance.current
}

@Composable
fun HabittrackerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePreset: ThemePreset = ThemePreset.NORD_SLATE,
    dynamicColor: Boolean = false,
    appearance: AppAppearance = AppAppearance(),
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = paletteFor(themePreset)

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> palette.darkColorScheme
        else -> palette.lightColorScheme
    }

    val heatmapColors = if (darkTheme) palette.darkHeatmapColors else palette.lightHeatmapColors

    CompositionLocalProvider(
        LocalHeatmapColors provides heatmapColors,
        LocalAppAppearance provides appearance
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}