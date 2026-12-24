package com.example.habit_tracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light palette (Custom Coolors palette: Slate Charcoal #495867, Steel Blue #577399,
// Powder Blue #BDD5EA, Ghost White #F7F7FF, Coral Red #FE5F55)
val PrimaryLight = Color(0xFF577399)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFBDD5EA)
val OnPrimaryContainerLight = Color(0xFF1F2D3D)

val SecondaryLight = Color(0xFF495867)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDCE5EE)
val OnSecondaryContainerLight = Color(0xFF232E38)

val TertiaryLight = Color(0xFFFE5F55)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFFDAD6)
val OnTertiaryContainerLight = Color(0xFF410002)

val BackgroundLight = Color(0xFFF7F7FF)
val OnBackgroundLight = Color(0xFF232B33)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF232B33)
val SurfaceVariantLight = Color(0xFFE6ECF4)
val OnSurfaceVariantLight = Color(0xFF495867)
val OutlineLight = Color(0xFFC3D0DE)
val OutlineVariantLight = Color(0xFFDAE3ED)
val ErrorLight = Color(0xFFD93832)
val OnErrorLight = Color(0xFFFFFFFF)

// Dark palette (Custom Coolors palette)
val PrimaryDark = Color(0xFFBDD5EA)
val OnPrimaryDark = Color(0xFF1C2C3C)
val PrimaryContainerDark = Color(0xFF3A506B)
val OnPrimaryContainerDark = Color(0xFFE1EEF9)

val SecondaryDark = Color(0xFF9FB4C7)
val OnSecondaryDark = Color(0xFF1E2933)
val SecondaryContainerDark = Color(0xFF33414F)
val OnSecondaryContainerDark = Color(0xFFDCE6F0)

val TertiaryDark = Color(0xFFFF7A72)
val OnTertiaryDark = Color(0xFF4C0D0A)
val TertiaryContainerDark = Color(0xFF7A241E)
val OnTertiaryContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF161C23)
val OnBackgroundDark = Color(0xFFF7F7FF)
val SurfaceDark = Color(0xFF1E2630)
val OnSurfaceDark = Color(0xFFF7F7FF)
val SurfaceVariantDark = Color(0xFF2B3642)
val OnSurfaceVariantDark = Color(0xFFB5C4D4)
val OutlineDark = Color(0xFF495867)
val OutlineVariantDark = Color(0xFF2F3B47)
val ErrorDark = Color(0xFFFF7A72)
val OnErrorDark = Color(0xFF4C0D0A)

@Immutable
data class HeatmapColors(
    val empty: Color,
    val level1: Color,
    val level2: Color,
    val level3: Color,
    val level4: Color
)

val LightHeatmapColors = HeatmapColors(
    empty = Color(0xFFE6ECF4),
    level1 = Color(0xFFBDD5EA),
    level2 = Color(0xFF8AAAD0),
    level3 = Color(0xFF577399),
    level4 = Color(0xFF495867)
)

val DarkHeatmapColors = HeatmapColors(
    empty = Color(0xFF232C35),
    level1 = Color(0xFF364656),
    level2 = Color(0xFF4D6684),
    level3 = Color(0xFF7798BF),
    level4 = Color(0xFFBDD5EA)
)

val HabitColorPresets: List<Long> = listOf(
    0xFF577399L, // Steel Blue
    0xFFFE5F55L, // Coral Red
    0xFF495867L, // Slate Charcoal
    0xFF2A9D8FL, // Teal
    0xFFE9A825L, // Amber
    0xFF7C6CF6L, // Violet
    0xFF2EA043L, // Emerald
    0xFFE05A8DL, // Rose
    0xFF3B82F6L, // Sky Blue
    0xFFF97316L, // Tangerine
    0xFF14B8A6L, // Mint Teal
    0xFFA855F7L, // Amethyst
    0xFF65A30DL, // Olive Lime
    0xFFEC4899L, // Magenta
    0xFF0EA5E9L, // Cerulean
    0xFF8B5E3CL  // Warm Espresso
)
