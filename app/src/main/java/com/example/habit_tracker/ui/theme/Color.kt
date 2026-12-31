package com.example.habit_tracker.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.habit_tracker.domain.model.ThemePreset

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
    0xFF2563EBL, // Royal Blue
    0xFFEF4444L, // Crimson Red
    0xFF22C55EL, // Vivid Green
    0xFFF59E0BL, // Golden Amber
    0xFF8B5CF6L, // Electric Violet
    0xFF06B6D4L, // Bright Cyan
    0xFFEC4899L, // Hot Pink
    0xFFF97316L, // Vibrant Orange
    0xFF10B981L, // Emerald
    0xFF3B82F6L, // Sky Blue
    0xFF6366F1L, // Indigo
    0xFFA855F7L, // Purple
    0xFF84CC16L, // Lime Green
    0xFF14B8A6L, // Teal
    0xFFEAB308L, // Sunny Yellow
    0xFFF43F5EL  // Rose Red
)

@Immutable
data class ThemePalette(
    val lightColorScheme: ColorScheme,
    val darkColorScheme: ColorScheme,
    val lightHeatmapColors: HeatmapColors,
    val darkHeatmapColors: HeatmapColors,
    val previewColor: Color
)

private val NordSlatePalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = PrimaryLight,
        onPrimary = OnPrimaryLight,
        primaryContainer = PrimaryContainerLight,
        onPrimaryContainer = OnPrimaryContainerLight,
        secondary = SecondaryLight,
        onSecondary = OnSecondaryLight,
        secondaryContainer = SecondaryContainerLight,
        onSecondaryContainer = OnSecondaryContainerLight,
        tertiary = TertiaryLight,
        onTertiary = OnTertiaryLight,
        tertiaryContainer = TertiaryContainerLight,
        onTertiaryContainer = OnTertiaryContainerLight,
        background = BackgroundLight,
        onBackground = OnBackgroundLight,
        surface = SurfaceLight,
        onSurface = OnSurfaceLight,
        surfaceVariant = SurfaceVariantLight,
        onSurfaceVariant = OnSurfaceVariantLight,
        outline = OutlineLight,
        outlineVariant = OutlineVariantLight,
        error = ErrorLight,
        onError = OnErrorLight
    ),
    darkColorScheme = darkColorScheme(
        primary = PrimaryDark,
        onPrimary = OnPrimaryDark,
        primaryContainer = PrimaryContainerDark,
        onPrimaryContainer = OnPrimaryContainerDark,
        secondary = SecondaryDark,
        onSecondary = OnSecondaryDark,
        secondaryContainer = SecondaryContainerDark,
        onSecondaryContainer = OnSecondaryContainerDark,
        tertiary = TertiaryDark,
        onTertiary = OnTertiaryDark,
        tertiaryContainer = TertiaryContainerDark,
        onTertiaryContainer = OnTertiaryContainerDark,
        background = BackgroundDark,
        onBackground = OnBackgroundDark,
        surface = SurfaceDark,
        onSurface = OnSurfaceDark,
        surfaceVariant = SurfaceVariantDark,
        onSurfaceVariant = OnSurfaceVariantDark,
        outline = OutlineDark,
        outlineVariant = OutlineVariantDark,
        error = ErrorDark,
        onError = OnErrorDark
    ),
    lightHeatmapColors = LightHeatmapColors,
    darkHeatmapColors = DarkHeatmapColors,
    previewColor = Color(0xFF577399)
)

private val AmoledMidnightPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF0969DA),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDDF4FF),
        onPrimaryContainer = Color(0xFF052E5B),
        secondary = Color(0xFF424A53),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEAF0F6),
        onSecondaryContainer = Color(0xFF1F2328),
        tertiary = Color(0xFFFE5F55),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDAD6),
        onTertiaryContainer = Color(0xFF410002),
        background = Color(0xFFF6F8FA),
        onBackground = Color(0xFF1F2328),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1F2328),
        surfaceVariant = Color(0xFFEAF0F6),
        onSurfaceVariant = Color(0xFF57606A),
        outline = Color(0xFFD0D7DE),
        outlineVariant = Color(0xFFE1E6EC),
        error = Color(0xFFD1242F),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFF58A6FF),
        onPrimary = Color(0xFF001C3D),
        primaryContainer = Color(0xFF0C2D6B),
        onPrimaryContainer = Color(0xFFD2E4FF),
        secondary = Color(0xFF8B949E),
        onSecondary = Color(0xFF0D1117),
        secondaryContainer = Color(0xFF21262D),
        onSecondaryContainer = Color(0xFFC9D1D9),
        tertiary = Color(0xFFFE5F55),
        onTertiary = Color(0xFF3F0906),
        tertiaryContainer = Color(0xFF7A241E),
        onTertiaryContainer = Color(0xFFFFDAD6),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF0F6FC),
        surface = Color(0xFF11161C),
        onSurface = Color(0xFFF0F6FC),
        surfaceVariant = Color(0xFF1C232B),
        onSurfaceVariant = Color(0xFF9DA7B3),
        outline = Color(0xFF30363D),
        outlineVariant = Color(0xFF21262D),
        error = Color(0xFFFF7B72),
        onError = Color(0xFF490202)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFEBEDF0),
        level1 = Color(0xFFB6E3FF),
        level2 = Color(0xFF54AEFF),
        level3 = Color(0xFF0969DA),
        level4 = Color(0xFF054DA7)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF161B22),
        level1 = Color(0xFF0E3A6D),
        level2 = Color(0xFF1F6FEB),
        level3 = Color(0xFF58A6FF),
        level4 = Color(0xFFA5D6FF)
    ),
    previewColor = Color(0xFF000000)
)

private val ForestEmeraldPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF1F883D),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD2F5DC),
        onPrimaryContainer = Color(0xFF073114),
        secondary = Color(0xFF3C5A46),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDEECE2),
        onSecondaryContainer = Color(0xFF1B2E21),
        tertiary = Color(0xFF2A9D8F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFCFF2ED),
        onTertiaryContainer = Color(0xFF063731),
        background = Color(0xFFF4F9F5),
        onBackground = Color(0xFF16241B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF16241B),
        surfaceVariant = Color(0xFFE3EFE6),
        onSurfaceVariant = Color(0xFF415A49),
        outline = Color(0xFFBCD1C1),
        outlineVariant = Color(0xFFD4E4D8),
        error = Color(0xFFD1242F),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFF3FB950),
        onPrimary = Color(0xFF06290C),
        primaryContainer = Color(0xFF144620),
        onPrimaryContainer = Color(0xFFBDF2C5),
        secondary = Color(0xFF8FBFA0),
        onSecondary = Color(0xFF122618),
        secondaryContainer = Color(0xFF24382A),
        onSecondaryContainer = Color(0xFFD4E8DA),
        tertiary = Color(0xFF56D4C2),
        onTertiary = Color(0xFF05332C),
        tertiaryContainer = Color(0xFF0E4F46),
        onTertiaryContainer = Color(0xFFC7F5EE),
        background = Color(0xFF0E1511),
        onBackground = Color(0xFFEBF5EE),
        surface = Color(0xFF151F19),
        onSurface = Color(0xFFEBF5EE),
        surfaceVariant = Color(0xFF202E25),
        onSurfaceVariant = Color(0xFFA0B9A8),
        outline = Color(0xFF374C3E),
        outlineVariant = Color(0xFF25352B),
        error = Color(0xFFFF7B72),
        onError = Color(0xFF490202)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFEBEDF0),
        level1 = Color(0xFF9BE9A8),
        level2 = Color(0xFF40C463),
        level3 = Color(0xFF30A14E),
        level4 = Color(0xFF216E39)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF161B22),
        level1 = Color(0xFF0E4429),
        level2 = Color(0xFF006D32),
        level3 = Color(0xFF26A641),
        level4 = Color(0xFF39D353)
    ),
    previewColor = Color(0xFF2EA043)
)

private val SunsetTerracottaPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFFD95D39),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDDD2),
        onPrimaryContainer = Color(0xFF441405),
        secondary = Color(0xFF6B4E45),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF2E2DC),
        onSecondaryContainer = Color(0xFF2C1B16),
        tertiary = Color(0xFFF0A202),
        onTertiary = Color(0xFF332000),
        tertiaryContainer = Color(0xFFFFEAB8),
        onTertiaryContainer = Color(0xFF3D2700),
        background = Color(0xFFFCF8F4),
        onBackground = Color(0xFF2A1D18),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2A1D18),
        surfaceVariant = Color(0xFFF3E7DF),
        onSurfaceVariant = Color(0xFF644D44),
        outline = Color(0xFFD9C3B8),
        outlineVariant = Color(0xFFE9DBD2),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFFF855F),
        onPrimary = Color(0xFF4B1504),
        primaryContainer = Color(0xFF7D2E16),
        onPrimaryContainer = Color(0xFFFFDDD2),
        secondary = Color(0xFFCBB1A6),
        onSecondary = Color(0xFF2B1C16),
        secondaryContainer = Color(0xFF3C2B24),
        onSecondaryContainer = Color(0xFFECDBD4),
        tertiary = Color(0xFFF0A202),
        onTertiary = Color(0xFF332000),
        tertiaryContainer = Color(0xFF6C4700),
        onTertiaryContainer = Color(0xFFFFEAB8),
        background = Color(0xFF1A1412),
        onBackground = Color(0xFFF7ECE6),
        surface = Color(0xFF231B18),
        onSurface = Color(0xFFF7ECE6),
        surfaceVariant = Color(0xFF322723),
        onSurfaceVariant = Color(0xFFC7B1A7),
        outline = Color(0xFF56423A),
        outlineVariant = Color(0xFF3C2E28),
        error = Color(0xFFFF897D),
        onError = Color(0xFF410002)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFF0E6DE),
        level1 = Color(0xFFFCD29F),
        level2 = Color(0xFFF4A261),
        level3 = Color(0xFFE76F51),
        level4 = Color(0xFFB84323)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF2B211E),
        level1 = Color(0xFF5E2F1E),
        level2 = Color(0xFF9C4727),
        level3 = Color(0xFFD96B3D),
        level4 = Color(0xFFFFA06B)
    ),
    previewColor = Color(0xFFD95D39)
)

private val LavenderDuskPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF6D5BD0),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE6E0FF),
        onPrimaryContainer = Color(0xFF221266),
        secondary = Color(0xFF5A527A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8E4F3),
        onSecondaryContainer = Color(0xFF1F1A34),
        tertiary = Color(0xFFE05A8D),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E6),
        onTertiaryContainer = Color(0xFF40001D),
        background = Color(0xFFF7F5FF),
        onBackground = Color(0xFF1E1A2E),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1E1A2E),
        surfaceVariant = Color(0xFFECE8F7),
        onSurfaceVariant = Color(0xFF544B6E),
        outline = Color(0xFFCEC7E2),
        outlineVariant = Color(0xFFE2DCF0),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFA89BFF),
        onPrimary = Color(0xFF23116E),
        primaryContainer = Color(0xFF3E2E94),
        onPrimaryContainer = Color(0xFFE6E0FF),
        secondary = Color(0xFFC1B7DE),
        onSecondary = Color(0xFF231C3A),
        secondaryContainer = Color(0xFF322B4A),
        onSecondaryContainer = Color(0xFFE4DDF7),
        tertiary = Color(0xFFE05A8D),
        onTertiary = Color(0xFF46001F),
        tertiaryContainer = Color(0xFF7B2147),
        onTertiaryContainer = Color(0xFFFFD8E6),
        background = Color(0xFF151320),
        onBackground = Color(0xFFEEEBF8),
        surface = Color(0xFF1D1A2B),
        onSurface = Color(0xFFEEEBF8),
        surfaceVariant = Color(0xFF2B263E),
        onSurfaceVariant = Color(0xFFB8B0CE),
        outline = Color(0xFF484061),
        outlineVariant = Color(0xFF322C46),
        error = Color(0xFFFF8989),
        onError = Color(0xFF410002)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFECE8F7),
        level1 = Color(0xFFD0C4FF),
        level2 = Color(0xFFA594F9),
        level3 = Color(0xFF6D5BD0),
        level4 = Color(0xFF4A37A6)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF252038),
        level1 = Color(0xFF3D3173),
        level2 = Color(0xFF5D4BB0),
        level3 = Color(0xFF8C7AE6),
        level4 = Color(0xFFC4B8FF)
    ),
    previewColor = Color(0xFF6D5BD0)
)

private val CyberNeonPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF0097A7),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCFFAFE),
        onPrimaryContainer = Color(0xFF00363D),
        secondary = Color(0xFF334155),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE2E8F0),
        onSecondaryContainer = Color(0xFF0F172A),
        tertiary = Color(0xFFD91B76),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD9EC),
        onTertiaryContainer = Color(0xFF4A0025),
        background = Color(0xFFF3F8FA),
        onBackground = Color(0xFF0E1726),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0E1726),
        surfaceVariant = Color(0xFFE2EEF2),
        onSurfaceVariant = Color(0xFF3B5160),
        outline = Color(0xFFAAC6D2),
        outlineVariant = Color(0xFFCEE0E8),
        error = Color(0xFFD1242F),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFF00E5FF),
        onPrimary = Color(0xFF002026),
        primaryContainer = Color(0xFF004D5A),
        onPrimaryContainer = Color(0xFF9DF2FF),
        secondary = Color(0xFF7DD3FC),
        onSecondary = Color(0xFF0B2536),
        secondaryContainer = Color(0xFF1A2238),
        onSecondaryContainer = Color(0xFFD5E6FA),
        tertiary = Color(0xFFFF2E97),
        onTertiary = Color(0xFF400022),
        tertiaryContainer = Color(0xFF6B0F3D),
        onTertiaryContainer = Color(0xFFFFD9EB),
        background = Color(0xFF090B14),
        onBackground = Color(0xFFEAF7FF),
        surface = Color(0xFF101424),
        onSurface = Color(0xFFEAF7FF),
        surfaceVariant = Color(0xFF1A2036),
        onSurfaceVariant = Color(0xFF9AB2C9),
        outline = Color(0xFF2D3A59),
        outlineVariant = Color(0xFF1E263D),
        error = Color(0xFFFF5C8A),
        onError = Color(0xFF450019)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFE2EEF2),
        level1 = Color(0xFFA5F3FC),
        level2 = Color(0xFF22D3EE),
        level3 = Color(0xFF00ACC1),
        level4 = Color(0xFF007A8C)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF14192B),
        level1 = Color(0xFF00424F),
        level2 = Color(0xFF00798C),
        level3 = Color(0xFF00B8D4),
        level4 = Color(0xFF00E5FF)
    ),
    previewColor = Color(0xFF00E5FF)
)

private val SakuraPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFFEC4899),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFCE7F3),
        onPrimaryContainer = Color(0xFF500724),
        secondary = Color(0xFF835B6C),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF5E6EC),
        onSecondaryContainer = Color(0xFF361D28),
        tertiary = Color(0xFFA855F7),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF3E8FF),
        onTertiaryContainer = Color(0xFF3B0764),
        background = Color(0xFFFFF7FA),
        onBackground = Color(0xFF2B1820),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2B1820),
        surfaceVariant = Color(0xFFF7E7EE),
        onSurfaceVariant = Color(0xFF6B4857),
        outline = Color(0xFFE5C4D2),
        outlineVariant = Color(0xFFF0DCE5),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFF472B6),
        onPrimary = Color(0xFF4A0D2A),
        primaryContainer = Color(0xFF702447),
        onPrimaryContainer = Color(0xFFFCE7F3),
        secondary = Color(0xFFD9B2C2),
        onSecondary = Color(0xFF331B26),
        secondaryContainer = Color(0xFF422733),
        onSecondaryContainer = Color(0xFFF2DCE5),
        tertiary = Color(0xFFC084FC),
        onTertiary = Color(0xFF3B0764),
        tertiaryContainer = Color(0xFF581C87),
        onTertiaryContainer = Color(0xFFF3E8FF),
        background = Color(0xFF1A1216),
        onBackground = Color(0xFFFAEEF3),
        surface = Color(0xFF24191F),
        onSurface = Color(0xFFFAEEF3),
        surfaceVariant = Color(0xFF33232B),
        onSurfaceVariant = Color(0xFFCFAFB9),
        outline = Color(0xFF593E4A),
        outlineVariant = Color(0xFF3D2A33),
        error = Color(0xFFFF8989),
        onError = Color(0xFF410002)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFF5E6EC),
        level1 = Color(0xFFFBCFE8),
        level2 = Color(0xFFF472B6),
        level3 = Color(0xFFDB2777),
        level4 = Color(0xFF9D174D)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF2B1D24),
        level1 = Color(0xFF5E203D),
        level2 = Color(0xFF9D2B61),
        level3 = Color(0xFFDB4E8F),
        level4 = Color(0xFFF9A8D4)
    ),
    previewColor = Color(0xFFEC4899)
)

private val OceanicPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF082F49),
        secondary = Color(0xFF0E7490),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFCFFAFE),
        onSecondaryContainer = Color(0xFF083344),
        tertiary = Color(0xFF0D9488),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF042F2E),
        background = Color(0xFFF0FAFC),
        onBackground = Color(0xFF0C2230),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0C2230),
        surfaceVariant = Color(0xFFDDEDF4),
        onSurfaceVariant = Color(0xFF3A5A6D),
        outline = Color(0xFFB3CFDC),
        outlineVariant = Color(0xFFD0E3EC),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF002B42),
        primaryContainer = Color(0xFF0C4A6E),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = Color(0xFF67E8F9),
        onSecondary = Color(0xFF083344),
        secondaryContainer = Color(0xFF155E75),
        onSecondaryContainer = Color(0xFFCFFAFE),
        tertiary = Color(0xFF2DD4BF),
        onTertiary = Color(0xFF042F2E),
        tertiaryContainer = Color(0xFF115E59),
        onTertiaryContainer = Color(0xFFCCFBF1),
        background = Color(0xFF0A1922),
        onBackground = Color(0xFFE6F4FA),
        surface = Color(0xFF102430),
        onSurface = Color(0xFFE6F4FA),
        surfaceVariant = Color(0xFF1A3342),
        onSurfaceVariant = Color(0xFF9AC0D4),
        outline = Color(0xFF2E5066),
        outlineVariant = Color(0xFF1E394A),
        error = Color(0xFFFF8989),
        onError = Color(0xFF410002)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFDDEDF4),
        level1 = Color(0xFFBAE6FD),
        level2 = Color(0xFF38BDF8),
        level3 = Color(0xFF0284C7),
        level4 = Color(0xFF075985)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF152936),
        level1 = Color(0xFF0B4666),
        level2 = Color(0xFF0277B5),
        level3 = Color(0xFF38BDF8),
        level4 = Color(0xFFBAE6FD)
    ),
    previewColor = Color(0xFF0284C7)
)

private val MonochromeInkPalette = ThemePalette(
    lightColorScheme = lightColorScheme(
        primary = Color(0xFF18181B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE4E4E7),
        onPrimaryContainer = Color(0xFF09090B),
        secondary = Color(0xFF52525B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF4F4F5),
        onSecondaryContainer = Color(0xFF18181B),
        tertiary = Color(0xFF3F3F46),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE4E4E7),
        onTertiaryContainer = Color(0xFF18181B),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF09090B),
        surface = Color(0xFFFAFAFA),
        onSurface = Color(0xFF09090B),
        surfaceVariant = Color(0xFFF4F4F5),
        onSurfaceVariant = Color(0xFF52525B),
        outline = Color(0xFFD4D4D8),
        outlineVariant = Color(0xFFE4E4E7),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF)
    ),
    darkColorScheme = darkColorScheme(
        primary = Color(0xFFFAFAFA),
        onPrimary = Color(0xFF0A0A0A),
        primaryContainer = Color(0xFF27272A),
        onPrimaryContainer = Color(0xFFFAFAFA),
        secondary = Color(0xFFA1A1AA),
        onSecondary = Color(0xFF09090B),
        secondaryContainer = Color(0xFF18181B),
        onSecondaryContainer = Color(0xFFE4E4E7),
        tertiary = Color(0xFFD4D4D8),
        onTertiary = Color(0xFF09090B),
        tertiaryContainer = Color(0xFF27272A),
        onTertiaryContainer = Color(0xFFF4F4F5),
        background = Color(0xFF0A0A0A),
        onBackground = Color(0xFFFAFAFA),
        surface = Color(0xFF141414),
        onSurface = Color(0xFFFAFAFA),
        surfaceVariant = Color(0xFF222224),
        onSurfaceVariant = Color(0xFFA1A1AA),
        outline = Color(0xFF3F3F46),
        outlineVariant = Color(0xFF27272A),
        error = Color(0xFFFF897D),
        onError = Color(0xFF410002)
    ),
    lightHeatmapColors = HeatmapColors(
        empty = Color(0xFFF4F4F5),
        level1 = Color(0xFFD4D4D8),
        level2 = Color(0xFFA1A1AA),
        level3 = Color(0xFF52525B),
        level4 = Color(0xFF18181B)
    ),
    darkHeatmapColors = HeatmapColors(
        empty = Color(0xFF1A1A1C),
        level1 = Color(0xFF3F3F46),
        level2 = Color(0xFF71717A),
        level3 = Color(0xFFA1A1AA),
        level4 = Color(0xFFFAFAFA)
    ),
    previewColor = Color(0xFF18181B)
)

fun paletteFor(preset: ThemePreset): ThemePalette = when (preset) {
    ThemePreset.NORD_SLATE -> NordSlatePalette
    ThemePreset.AMOLED_MIDNIGHT -> AmoledMidnightPalette
    ThemePreset.FOREST_EMERALD -> ForestEmeraldPalette
    ThemePreset.SUNSET_TERRACOTTA -> SunsetTerracottaPalette
    ThemePreset.LAVENDER_DUSK -> LavenderDuskPalette
    ThemePreset.CYBER_NEON -> CyberNeonPalette
    ThemePreset.SAKURA -> SakuraPalette
    ThemePreset.OCEANIC -> OceanicPalette
    ThemePreset.MONOCHROME_INK -> MonochromeInkPalette
}
