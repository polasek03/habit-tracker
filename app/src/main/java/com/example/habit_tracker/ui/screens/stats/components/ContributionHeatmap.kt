package com.example.habit_tracker.ui.screens.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habit_tracker.domain.logic.HeatmapCell
import com.example.habit_tracker.domain.logic.HeatmapGrid
import com.example.habit_tracker.ui.theme.HabitTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val CellSize = 12.dp
private val CellSpacing = 3.dp
private val CellShape = RoundedCornerShape(3.dp)
private val MonthLabelHeight = 16.dp
private val LabelRowIndices = setOf(0, 2, 4, 6)

@Composable
fun ContributionHeatmap(
    grid: HeatmapGrid,
    today: LocalDate,
    singleHabitColor: Color? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val heatmapColors = HabitTheme.heatmapColors
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = maxOf(0, grid.weeks.lastIndex)
    )

    LaunchedEffect(grid.weeks.size) {
        if (grid.weeks.isNotEmpty()) {
            listState.scrollToItem(maxOf(0, grid.weeks.lastIndex))
        }
    }

    val weekdayLabels = remember(grid.weekStartDay) {
        val locale = Locale.getDefault()
        List(7) { offset ->
            val day: DayOfWeek = grid.weekStartDay.plus(offset.toLong())
            day.getDisplayName(TextStyle.SHORT, locale)
        }
    }

    val containerModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Row(
        modifier = containerModifier,
        verticalAlignment = Alignment.Top
    ) {
        // Fixed left weekday label column
        Column(
            modifier = Modifier.padding(end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(CellSpacing)
        ) {
            Spacer(modifier = Modifier.height(MonthLabelHeight))
            weekdayLabels.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier.height(CellSize),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (index in LabelRowIndices) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Horizontally scrollable week columns
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(CellSpacing)
        ) {
            itemsIndexed(
                items = grid.weeks,
                key = { index, week -> week.firstOrNull()?.date?.toEpochDay() ?: index.toLong() }
            ) { weekIndex, week ->
                val monthLabel = remember(weekIndex, week) {
                    val targetDate = week.firstOrNull { it.date.dayOfMonth == 1 }?.date
                        ?: if (weekIndex == 0) week.firstOrNull()?.date else null
                    targetDate?.month?.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(CellSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(CellSize)
                            .height(MonthLabelHeight),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (monthLabel != null) {
                            Text(
                                text = monthLabel,
                                modifier = Modifier.wrapContentWidth(
                                    align = Alignment.Start,
                                    unbounded = true
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                    }

                    week.forEach { cell ->
                        HeatmapDayCell(
                            cell = cell,
                            isToday = cell.date == today,
                            singleHabitColor = singleHabitColor,
                            emptyColor = heatmapColors.empty,
                            level1Color = heatmapColors.level1,
                            level2Color = heatmapColors.level2,
                            level3Color = heatmapColors.level3,
                            level4Color = heatmapColors.level4
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatmapDayCell(
    cell: HeatmapCell,
    isToday: Boolean,
    singleHabitColor: Color?,
    emptyColor: Color,
    level1Color: Color,
    level2Color: Color,
    level3Color: Color,
    level4Color: Color
) {
    val fillColor = when {
        cell.isFuture -> Color.Transparent
        singleHabitColor != null -> if (cell.level > 0) singleHabitColor else emptyColor
        else -> when (cell.level) {
            0 -> emptyColor
            1 -> level1Color
            2 -> level2Color
            3 -> level3Color
            else -> level4Color
        }
    }

    val borderModifier = when {
        isToday -> {
            val todayBorderColor = if (cell.level == 0) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            Modifier.border(width = 1.5.dp, color = todayBorderColor, shape = CellShape)
        }
        cell.isFuture -> {
            Modifier.border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f),
                shape = CellShape
            )
        }
        else -> Modifier
    }

    Box(
        modifier = Modifier
            .size(CellSize)
            .clip(CellShape)
            .background(fillColor)
            .then(borderModifier)
    )
}
