package com.example.habit_tracker.ui.screens.stats.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habit_tracker.domain.logic.HeatmapGrid
import com.example.habit_tracker.domain.model.HeatmapCellShape
import com.example.habit_tracker.ui.theme.HabitTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val CellSize = 12.dp
private val CellSpacing = 3.dp
private val CellCornerRadius = 3.dp
private val MonthLabelHeight = 16.dp
private val LabelRowIndices = setOf(0, 2, 4, 6)

@Composable
fun ContributionHeatmap(
    grid: HeatmapGrid,
    today: LocalDate,
    singleHabitColor: Color? = null,
    subtaskColors: List<Color> = emptyList(),
    isQuitHabit: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val heatmapColors = HabitTheme.heatmapColors
    val cellShape = HabitTheme.appearance.heatmapCellShape
    val scrollState = rememberScrollState()
    val cellPath = remember { Path() }
    var hasScrolledToEnd by remember(grid.weeks.size) { mutableStateOf(false) }

    LaunchedEffect(scrollState.maxValue, grid.weeks.size) {
        if (!hasScrolledToEnd && scrollState.maxValue > 0) {
            scrollState.scrollTo(scrollState.maxValue)
            hasScrolledToEnd = true
        }
    }

    val weekdayLabels = remember(grid.weekStartDay) {
        val locale = Locale.getDefault()
        List(7) { offset ->
            val day: DayOfWeek = grid.weekStartDay.plus(offset.toLong())
            day.getDisplayName(TextStyle.SHORT, locale)
        }
    }

    val monthLabels: List<Pair<Int, String>> = remember(grid.weeks) {
        val locale = Locale.getDefault()
        grid.weeks.mapIndexedNotNull { weekIndex, week ->
            val targetDate = week.firstOrNull { it.date.dayOfMonth == 1 }?.date
                ?: if (weekIndex == 0) week.firstOrNull()?.date else null
            targetDate?.month?.getDisplayName(TextStyle.SHORT, locale)?.let { label ->
                weekIndex to label
            }
        }
    }

    val monthLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val textMeasurer = rememberTextMeasurer()
    val measuredLabels = remember(monthLabels, monthLabelStyle, textMeasurer) {
        monthLabels.map { (weekIndex, label) ->
            weekIndex to textMeasurer.measure(text = label, style = monthLabelStyle, maxLines = 1)
        }
    }

    val emptyColor = heatmapColors.empty
    val level1Color = heatmapColors.level1
    val level2Color = heatmapColors.level2
    val level3Color = heatmapColors.level3
    val level4Color = heatmapColors.level4
    val futureBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f)
    val todayEmptyBorderColor = MaterialTheme.colorScheme.tertiary
    val todayFilledBorderColor = MaterialTheme.colorScheme.onSurface

    val weekCount = grid.weeks.size
    val totalWidth = (CellSize * weekCount) + (CellSpacing * maxOf(0, weekCount - 1)) + 16.dp
    val totalHeight = MonthLabelHeight + CellSpacing + (CellSize * 7) + (CellSpacing * 6)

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

        // Horizontally scrollable hardware-accelerated heatmap canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState)
        ) {
            Canvas(
                modifier = Modifier
                    .width(totalWidth)
                    .height(totalHeight)
            ) {
                val cellSizePx = CellSize.toPx()
                val cellSpacingPx = CellSpacing.toPx()
                val stepPx = cellSizePx + cellSpacingPx
                val topOffsetPx = MonthLabelHeight.toPx() + cellSpacingPx
                val cornerRadiusPx = when (cellShape) {
                    HeatmapCellShape.ROUNDED -> CellCornerRadius.toPx()
                    HeatmapCellShape.CIRCLE -> cellSizePx / 2f
                    HeatmapCellShape.SHARP -> 0f
                }
                val cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                val cellSize = Size(cellSizePx, cellSizePx)

                val futureStrokeWidthPx = 0.5.dp.toPx()
                val futureStrokeHalfPx = futureStrokeWidthPx / 2f
                val futureStroke = Stroke(width = futureStrokeWidthPx)
                val futureStrokeSize = Size(
                    cellSizePx - futureStrokeWidthPx,
                    cellSizePx - futureStrokeWidthPx
                )

                val todayStrokeWidthPx = 1.5.dp.toPx()
                val todayStrokeHalfPx = todayStrokeWidthPx / 2f
                val todayStroke = Stroke(width = todayStrokeWidthPx)
                val todayStrokeSize = Size(
                    cellSizePx - todayStrokeWidthPx,
                    cellSizePx - todayStrokeWidthPx
                )

                measuredLabels.forEach { (weekIndex, textLayoutResult) ->
                    drawText(
                        textLayoutResult = textLayoutResult,
                        topLeft = Offset(x = weekIndex * stepPx, y = 0f)
                    )
                }

                grid.weeks.forEachIndexed { weekIndex, week ->
                    val x = weekIndex * stepPx
                    week.forEachIndexed { dayIndex, cell ->
                        val topLeft = Offset(x = x, y = topOffsetPx + dayIndex * stepPx)

                        if (cell.isFuture) {
                            drawRoundRect(
                                color = futureBorderColor,
                                topLeft = Offset(
                                    x = topLeft.x + futureStrokeHalfPx,
                                    y = topLeft.y + futureStrokeHalfPx
                                ),
                                size = futureStrokeSize,
                                cornerRadius = cornerRadius,
                                style = futureStroke
                            )
                        } else if (isQuitHabit && cell.isSlip) {
                            drawRoundRect(
                                color = Color(0xFFFE5F55),
                                topLeft = topLeft,
                                size = cellSize,
                                cornerRadius = cornerRadius
                            )
                        } else {
                            val activeColors = if (subtaskColors.isNotEmpty() && cell.subtaskMask != 0) {
                                buildList {
                                    subtaskColors.forEachIndexed { bit, color ->
                                        if ((cell.subtaskMask and (1 shl bit)) != 0) {
                                            add(color)
                                        }
                                    }
                                }
                            } else {
                                emptyList()
                            }

                            if (activeColors.size == 1) {
                                drawRoundRect(
                                    color = activeColors[0],
                                    topLeft = topLeft,
                                    size = cellSize,
                                    cornerRadius = cornerRadius
                                )
                            } else if (activeColors.size >= 2) {
                                cellPath.reset()
                                cellPath.addRoundRect(
                                    RoundRect(
                                        left = topLeft.x,
                                        top = topLeft.y,
                                        right = topLeft.x + cellSizePx,
                                        bottom = topLeft.y + cellSizePx,
                                        cornerRadius = cornerRadius
                                    )
                                )
                                clipPath(cellPath) {
                                    val bandWidth = cellSizePx / activeColors.size
                                    activeColors.forEachIndexed { idx, bandColor ->
                                        drawRect(
                                            color = bandColor,
                                            topLeft = Offset(x = topLeft.x + idx * bandWidth, y = topLeft.y),
                                            size = Size(width = bandWidth, height = cellSizePx)
                                        )
                                    }
                                }
                            } else {
                                val fillColor = if (singleHabitColor != null) {
                                    when (cell.level) {
                                        0 -> emptyColor
                                        1 -> lerp(emptyColor, singleHabitColor, 0.30f)
                                        2 -> lerp(emptyColor, singleHabitColor, 0.55f)
                                        3 -> lerp(emptyColor, singleHabitColor, 0.78f)
                                        else -> singleHabitColor
                                    }
                                } else {
                                    when (cell.level) {
                                        0 -> emptyColor
                                        1 -> level1Color
                                        2 -> level2Color
                                        3 -> level3Color
                                        else -> level4Color
                                    }
                                }
                                drawRoundRect(
                                    color = fillColor,
                                    topLeft = topLeft,
                                    size = cellSize,
                                    cornerRadius = cornerRadius
                                )
                            }
                        }

                        if (cell.date == today) {
                            val todayBorderColor = if (cell.level == 0) {
                                todayEmptyBorderColor
                            } else {
                                todayFilledBorderColor
                            }
                            drawRoundRect(
                                color = todayBorderColor,
                                topLeft = Offset(
                                    x = topLeft.x + todayStrokeHalfPx,
                                    y = topLeft.y + todayStrokeHalfPx
                                ),
                                size = todayStrokeSize,
                                cornerRadius = cornerRadius,
                                style = todayStroke
                            )
                        }
                    }
                }
            }
        }
    }
}
