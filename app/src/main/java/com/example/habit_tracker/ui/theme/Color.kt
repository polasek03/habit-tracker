package com.example.habit_tracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light palette (GitHub-inspired clean neutral + emerald accent)
val EmeraldPrimaryLight = Color(0xFF1F883D)
val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
val EmeraldPrimaryContainerLight = Color(0xFFDAFBE1)
val EmeraldOnPrimaryContainerLight = Color(0xFF0A3D1B)

val EmeraldSecondaryLight = Color(0xFF57606A)
val EmeraldOnSecondaryLight = Color(0xFFFFFFFF)
val EmeraldSecondaryContainerLight = Color(0xFFEFF1F3)
val EmeraldOnSecondaryContainerLight = Color(0xFF24292F)

val EmeraldTertiaryLight = Color(0xFF0969DA)
val EmeraldOnTertiaryLight = Color(0xFFFFFFFF)
val EmeraldTertiaryContainerLight = Color(0xFFDDF4FF)
val EmeraldOnTertiaryContainerLight = Color(0xFF053874)

val BackgroundLight = Color(0xFFF6F8FA)
val OnBackgroundLight = Color(0xFF1F2328)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF1F2328)
val SurfaceVariantLight = Color(0xFFEBEDF0)
val OnSurfaceVariantLight = Color(0xFF57606A)
val OutlineLight = Color(0xFFD0D7DE)
val OutlineVariantLight = Color(0xFFE5E9ED)

// Dark palette (GitHub Dark-inspired neutral + vibrant emerald accent)
val EmeraldPrimaryDark = Color(0xFF3FB950)
val EmeraldOnPrimaryDark = Color(0xFF06210E)
val EmeraldPrimaryContainerDark = Color(0xFF0E4429)
val EmeraldOnPrimaryContainerDark = Color(0xFFA7F3B5)

val EmeraldSecondaryDark = Color(0xFF8B949E)
val EmeraldOnSecondaryDark = Color(0xFF161B22)
val EmeraldSecondaryContainerDark = Color(0xFF21262D)
val EmeraldOnSecondaryContainerDark = Color(0xFFC9D1D9)

val EmeraldTertiaryDark = Color(0xFF58A6FF)
val EmeraldOnTertiaryDark = Color(0xFF032147)
val EmeraldTertiaryContainerDark = Color(0xFF0C2D6B)
val EmeraldOnTertiaryContainerDark = Color(0xFFC6E2FF)

val BackgroundDark = Color(0xFF0D1117)
val OnBackgroundDark = Color(0xFFE6EDF3)
val SurfaceDark = Color(0xFF161B22)
val OnSurfaceDark = Color(0xFFE6EDF3)
val SurfaceVariantDark = Color(0xFF21262D)
val OnSurfaceVariantDark = Color(0xFF8B949E)
val OutlineDark = Color(0xFF30363D)
val OutlineVariantDark = Color(0xFF21262D)

@Immutable
data class HeatmapColors(
    val empty: Color,
    val level1: Color,
    val level2: Color,
    val level3: Color,
    val level4: Color
)

val LightHeatmapColors = HeatmapColors(
    empty = Color(0xFFEBEDF0),
    level1 = Color(0xFF9BE9A8),
    level2 = Color(0xFF40C463),
    level3 = Color(0xFF30A14E),
    level4 = Color(0xFF216E39)
)

val DarkHeatmapColors = HeatmapColors(
    empty = Color(0xFF161B22),
    level1 = Color(0xFF0E4429),
    level2 = Color(0xFF006D32),
    level3 = Color(0xFF26A641),
    level4 = Color(0xFF39D353)
)