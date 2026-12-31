package com.example.habit_tracker.ui.screens.settings

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habit_tracker.domain.model.CardStyle
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitSortMode
import com.example.habit_tracker.domain.model.HeatmapCellShape
import com.example.habit_tracker.domain.model.ThemeMode
import com.example.habit_tracker.domain.model.ThemePreset
import com.example.habit_tracker.ui.screens.today.components.ArchivedHabitsSheet
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import com.example.habit_tracker.ui.theme.paletteFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val rankInfo by viewModel.rankInfo.collectAsStateWithLifecycle()
    val currentLevel by viewModel.currentLevel.collectAsStateWithLifecycle()
    val archivedHabits by viewModel.archivedHabits.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isDebugBuild = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showArchivedSheet by remember { mutableStateOf(false) }
    var habitPendingDelete by remember { mutableStateOf<Habit?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val exportResult = viewModel.exportBackupJson()
            exportResult.fold(
                onSuccess = { json ->
                    val writeResult = withContext(Dispatchers.IO) {
                        runCatching {
                            val stream = context.contentResolver.openOutputStream(uri)
                                ?: throw IOException("Unable to open destination file.")
                            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                                writer.write(json)
                            }
                        }
                    }
                    writeResult.fold(
                        onSuccess = {
                            snackbarHostState.showSnackbar("Backup exported")
                        },
                        onFailure = { error ->
                            snackbarHostState.showSnackbar(
                                error.message ?: "Failed to write backup file."
                            )
                        }
                    )
                },
                onFailure = { error ->
                    snackbarHostState.showSnackbar(
                        error.message ?: "Failed to export backup."
                    )
                }
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Unable to open selected file.")
                    stream.bufferedReader(Charsets.UTF_8).use { reader ->
                        reader.readText()
                    }
                }
            }
            readResult.fold(
                onSuccess = { json ->
                    val importResult = viewModel.importBackupJson(json)
                    importResult.fold(
                        onSuccess = { summary ->
                            snackbarHostState.showSnackbar(
                                "Imported ${summary.habitsCount} habits & ${summary.logsCount} check-ins"
                            )
                        },
                        onFailure = { error ->
                            snackbarHostState.showSnackbar(
                                error.message ?: "Failed to import backup."
                            )
                        }
                    )
                },
                onFailure = { error ->
                    snackbarHostState.showSnackbar(
                        error.message ?: "Failed to read backup file."
                    )
                }
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                title = { Text(text = "Settings") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard(title = "Appearance") {
                Text(
                    text = "Theme mode",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val themeOptions = listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark"
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    themeOptions.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = themeOptions.size
                            ),
                            selected = preferences.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(text = label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Theme preset",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ThemePreset.entries.forEach { preset ->
                        val previewColor = paletteFor(preset).previewColor
                        val isLocked = preferences.gamificationEnabled && preset.requiredLevel > currentLevel
                        FilterChip(
                            selected = preferences.themePreset == preset,
                            enabled = !isLocked,
                            onClick = { viewModel.setThemePreset(preset) },
                            label = {
                                Text(
                                    text = if (isLocked) {
                                        "${preset.label} · Lv. ${preset.requiredLevel}"
                                    } else {
                                        preset.label
                                    }
                                )
                            },
                            leadingIcon = {
                                if (isLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(previewColor)
                                    )
                                }
                            }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Card style",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CardStyle.entries.forEachIndexed { index, style ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = CardStyle.entries.size
                            ),
                            selected = preferences.cardStyle == style,
                            onClick = { viewModel.setCardStyle(style) },
                            label = { Text(text = style.label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Heatmap shape",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HeatmapCellShape.entries.forEach { shape ->
                        val isLocked = preferences.gamificationEnabled && shape.requiredLevel > currentLevel
                        FilterChip(
                            selected = preferences.heatmapCellShape == shape,
                            enabled = !isLocked,
                            onClick = { viewModel.setHeatmapCellShape(shape) },
                            label = {
                                Text(
                                    text = if (isLocked) {
                                        "${shape.label} · Lv. ${shape.requiredLevel}"
                                    } else {
                                        shape.label
                                    }
                                )
                            },
                            leadingIcon = {
                                if (isLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    val tint = MaterialTheme.colorScheme.primary
                                    when (shape) {
                                        HeatmapCellShape.ROUNDED -> Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(tint)
                                        )
                                        HeatmapCellShape.CIRCLE -> Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(tint)
                                        )
                                        HeatmapCellShape.SHARP -> Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RectangleShape)
                                                .background(tint)
                                        )
                                        HeatmapCellShape.DIAMOND -> Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .rotate(45f)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(tint)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setCompactMode(!preferences.compactMode) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Compact mode",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tighter card spacing to show more habits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.compactMode,
                        onCheckedChange = { viewModel.setCompactMode(it) }
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setUseDynamicColor(!preferences.useDynamicColor) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Dynamic color",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Match wallpaper colors (Material You)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.useDynamicColor,
                            onCheckedChange = { viewModel.setUseDynamicColor(it) }
                        )
                    }
                }
            }

            SectionCard(title = "Habits") {
                Text(
                    text = "Habit Order",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HabitSortMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = HabitSortMode.entries.size
                            ),
                            selected = preferences.habitSortMode == mode,
                            onClick = { viewModel.setHabitSortMode(mode) },
                            label = { Text(text = mode.label) }
                        )
                    }
                }
                Text(
                    text = "Custom: drag to arrange · By Schedule: nearest upcoming habits first",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setGamificationEnabled(!preferences.gamificationEnabled) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Quests & Gamification",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "XP, adaptive quests, streak shields & unlockables",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.gamificationEnabled,
                        onCheckedChange = { viewModel.setGamificationEnabled(it) }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ActionRow(
                    title = "Archived Habits",
                    subtitle = "${archivedHabits.size} archived",
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showArchivedSheet = true }
                )
            }

            SectionCard(title = "Calendar & Heatmap") {
                Text(
                    text = "Week starts on",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val weekOptions = listOf(
                    DayOfWeek.MONDAY to "Monday",
                    DayOfWeek.SUNDAY to "Sunday"
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    weekOptions.forEachIndexed { index, (day, label) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = weekOptions.size
                            ),
                            selected = preferences.weekStartDay == day,
                            onClick = { viewModel.setWeekStartDay(day) },
                            label = { Text(text = label) }
                        )
                    }
                }
            }

            SectionCard(title = "Data & Backup") {
                ActionRow(
                    title = "Export Backup (JSON)",
                    subtitle = "Save habits and check-ins to a local JSON file",
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        exportLauncher.launch("habit-tracker-backup-${LocalDate.now()}.json")
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                ActionRow(
                    title = "Import Backup (JSON)",
                    subtitle = "Restore habits and check-ins from a JSON backup",
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                )
            }

            SectionCard(title = "About") {
                Text(
                    text = "Habit Tracker v1.0",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "100% local & private — all data stays on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isDebugBuild) {
                SectionCard(title = "Debug · Gamification") {
                    Text(
                        text = "Level ${rankInfo.level} · ${rankInfo.rankTitle} (${rankInfo.totalXp} XP)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.debugAddXp(50) }
                        ) {
                            Text(text = "+50 XP")
                        }
                        FilledTonalButton(
                            onClick = {
                                viewModel.debugLevelUp()
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Leveled up! Return home to view popup")
                                }
                            }
                        ) {
                            Text(text = "+1 Level")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.debugResetProgress()
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Gamification progress reset")
                                }
                            }
                        ) {
                            Text(text = "Reset XP")
                        }
                    }
                }
            }
        }
    }

    if (showArchivedSheet) {
        ArchivedHabitsSheet(
            archivedHabits = archivedHabits,
            onDismiss = { showArchivedSheet = false },
            onRestore = { habitId -> viewModel.unarchiveHabit(habitId) },
            onDeleteRequest = { habit -> habitPendingDelete = habit }
        )
    }

    habitPendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            title = { Text(text = "Delete habit?") },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${habit.name}\" and all its history?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteHabit(habit.id)
                        habitPendingDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    HabitSurfaceCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        icon()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        trailing?.invoke()
    }
}
