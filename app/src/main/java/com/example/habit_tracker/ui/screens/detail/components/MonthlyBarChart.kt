package com.example.habit_tracker.ui.screens.detail.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.habit_tracker.domain.logic.MonthlyCompletionBar

@Composable
fun MonthlyBarChart(
    bars: List<MonthlyCompletionBar>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (bars.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val countTextColor = MaterialTheme.colorScheme.onSurface
    val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val countTextStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        color = countTextColor
    )
    val labelTextStyle = MaterialTheme.typography.labelSmall.copy(
        color = labelTextColor
    )

    val maxValue = remember(bars) {
        maxOf(1, bars.maxOfOrNull { it.completedCount } ?: 1)
    }

    val measuredCounts = remember(bars, countTextStyle) {
        bars.map { bar ->
            textMeasurer.measure(
                text = bar.completedCount.toString(),
                style = countTextStyle
            )
        }
    }
    val measuredLabels = remember(bars, labelTextStyle) {
        bars.map { bar ->
            textMeasurer.measure(
                text = bar.label,
                style = labelTextStyle
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(156.dp)
    ) {
        val count = bars.size
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.48f).coerceAtMost(32.dp.toPx())
        val cornerRadiusPx = 6.dp.toPx()
        val cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        val maxCountHeight = measuredCounts.maxOfOrNull { it.size.height.toFloat() } ?: 0f
        val maxLabelHeight = measuredLabels.maxOfOrNull { it.size.height.toFloat() } ?: 0f
        val topPadding = maxCountHeight + 6.dp.toPx()
        val bottomPadding = maxLabelHeight + 8.dp.toPx()
        val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(0f)
        val chartBottom = topPadding + chartHeight

        bars.forEachIndexed { index, bar ->
            val centerX = slotWidth * index + slotWidth / 2f
            val barLeft = centerX - barWidth / 2f

            // Subtle rounded background track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(barLeft, topPadding),
                size = Size(barWidth, chartHeight),
                cornerRadius = cornerRadius
            )

            // Filled completion bar
            val ratio = (bar.completedCount.toFloat() / maxValue).coerceIn(0f, 1f)
            if (bar.completedCount > 0 && chartHeight > 0f) {
                val fillHeight = (chartHeight * ratio).coerceAtLeast(cornerRadiusPx)
                    .coerceAtMost(chartHeight)
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(barLeft, chartBottom - fillHeight),
                    size = Size(barWidth, fillHeight),
                    cornerRadius = cornerRadius
                )
            }

            // Numeric completedCount centered above each bar
            val countLayout = measuredCounts[index]
            drawText(
                textLayoutResult = countLayout,
                topLeft = Offset(
                    x = centerX - countLayout.size.width / 2f,
                    y = 0f
                )
            )

            // Short month label centered below each bar
            val labelLayout = measuredLabels[index]
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(
                    x = centerX - labelLayout.size.width / 2f,
                    y = chartBottom + 8.dp.toPx()
                )
            )
        }
    }
}
