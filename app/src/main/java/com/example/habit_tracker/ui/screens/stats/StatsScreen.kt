package com.example.habit_tracker.ui.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.ui.components.HabitSubtaskDialog
import com.example.habit_tracker.ui.screens.stats.components.ContributionHeatmap
import com.example.habit_tracker.ui.screens.stats.components.HabitCalendarSheet
import com.example.habit_tracker.ui.screens.stats.components.HabitHeatmapCard
import com.example.habit_tracker.ui.theme.HabitSurfaceCard
import com.example.habit_tracker.ui.theme.HabitTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedHabitIdForCalendar by remember { mutableStateOf<Long?>(null) }
    var subtaskTargetId by remember { mutableStateOf<Long?>(null) }

    val selectedHabitStats = uiState.habitStats.firstOrNull {
        it.habit.id == selectedHabitIdForCalendar
    }
    val subtaskTargetStats = uiState.habitStats.firstOrNull {
        it.habit.id == subtaskTargetId
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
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
                title = { Text(text = "Stats") }
            )
        }
    ) { innerPadding ->
        if (!uiState.isLoading && uiState.habitStats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                HabitSurfaceCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No habits yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Add habits on the Today tab to see your contribution heatmap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "overall_heatmap") {
                    OverallContributionCard(
                        overallHeatmap = uiState.overallHeatmap,
                        totalCompletionsThisYear = uiState.totalCompletionsThisYear,
                        today = uiState.today
                    )
                }

                item(key = "habits_section_header") {
                    Text(
                        text = "Habits",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(
                    items = uiState.habitStats,
                    key = { it.habit.id }
                ) { stats ->
                    HabitHeatmapCard(
                        stats = stats,
                        today = uiState.today,
                        onToggleToday = {
                            if (stats.habit.type == HabitType.MULTITASK) {
                                subtaskTargetId = stats.habit.id
                            } else {
                                viewModel.toggleHabitToday(stats.habit.id)
                            }
                        },
                        onHeatmapClick = { selectedHabitIdForCalendar = stats.habit.id }
                    )
                }
            }
        }
    }

    if (selectedHabitStats != null) {
        HabitCalendarSheet(
            stats = selectedHabitStats,
            today = uiState.today,
            weekStartDay = uiState.weekStartDay,
            onToggleDate = { date -> viewModel.toggleHabitOnDate(selectedHabitStats.habit.id, date) },
            onDismiss = { selectedHabitIdForCalendar = null },
            notesByDate = selectedHabitStats.notesByDate,
            onSaveNote = { date, note -> viewModel.saveHabitNote(selectedHabitStats.habit.id, date, note) },
            valuesByDate = selectedHabitStats.valuesByDate,
            onSetDateValue = { date, value ->
                viewModel.setHabitValueOnDate(selectedHabitStats.habit.id, date, value)
            },
            subtaskMasksByDate = selectedHabitStats.subtaskMasksByDate,
            slipDates = selectedHabitStats.slipDates,
            resistedDates = selectedHabitStats.resistedDates,
            onToggleSubtask = { date, index ->
                viewModel.toggleHabitSubtask(selectedHabitStats.habit.id, date, index)
            }
        )
    }

    if (subtaskTargetStats != null) {
        HabitSubtaskDialog(
            habitName = subtaskTargetStats.habit.name,
            subtasks = subtaskTargetStats.habit.subtasks,
            date = uiState.today,
            completedMask = subtaskTargetStats.subtaskMasksByDate[uiState.today] ?: 0,
            onToggleSubtask = { index ->
                viewModel.toggleHabitSubtask(subtaskTargetStats.habit.id, uiState.today, index)
            },
            onDismiss = { subtaskTargetId = null }
        )
    }
}

@Composable
private fun OverallContributionCard(
    overallHeatmap: com.example.habit_tracker.domain.logic.HeatmapGrid?,
    totalCompletionsThisYear: Int,
    today: java.time.LocalDate,
    modifier: Modifier = Modifier
) {
    val heatmapColors = HabitTheme.heatmapColors
    val swatches = listOf(
        heatmapColors.empty,
        heatmapColors.level1,
        heatmapColors.level2,
        heatmapColors.level3,
        heatmapColors.level4
    )

    HabitSurfaceCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All Habits",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$totalCompletionsThisYear check-ins this year",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (overallHeatmap != null) {
                ContributionHeatmap(
                    grid = overallHeatmap,
                    today = today,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Less",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                swatches.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(3.dp)
                            )
                    )
                }
                Text(
                    text = "More",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
