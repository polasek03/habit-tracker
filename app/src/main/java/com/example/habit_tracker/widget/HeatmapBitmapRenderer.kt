package com.example.habit_tracker.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.habit_tracker.domain.logic.HeatmapGrid
import java.time.LocalDate
import kotlin.math.roundToInt

object HeatmapBitmapRenderer {

    fun renderHabitHeatmapBitmap(
        grid: HeatmapGrid,
        habitColorArgb: Int,
        emptyColorArgb: Int,
        todayBorderArgb: Int,
        today: LocalDate,
        weeksToShow: Int = 16,
        widthPx: Int = 640,
        heightPx: Int = 240
    ): Bitmap {
        val safeWidth = widthPx.coerceAtLeast(1)
        val safeHeight = heightPx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val weeks = grid.weeks.takeLast(weeksToShow.coerceAtLeast(1))
        if (weeks.isEmpty()) return bitmap

        val cols = weeks.size
        val rows = 7
        val pad = 4f
        val gap = 6f

        val availWidth = (safeWidth - pad * 2f - gap * (cols - 1)).coerceAtLeast(1f)
        val availHeight = (safeHeight - pad * 2f - gap * (rows - 1)).coerceAtLeast(1f)
        val cellSize = minOf(availWidth / cols, availHeight / rows).coerceAtLeast(2f)

        val gridWidth = cols * cellSize + (cols - 1) * gap
        val gridHeight = rows * cellSize + (rows - 1) * gap
        val startX = (safeWidth - gridWidth) / 2f
        val startY = (safeHeight - gridHeight) / 2f
        val cornerRadius = (cellSize * 0.22f).coerceAtLeast(2f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = todayBorderArgb
            strokeWidth = (cellSize * 0.10f).coerceIn(2f, 4f)
        }
        val rect = RectF()

        weeks.forEachIndexed { colIndex, week ->
            val left = startX + colIndex * (cellSize + gap)
            week.forEachIndexed { rowIndex, cell ->
                val top = startY + rowIndex * (cellSize + gap)
                rect.set(left, top, left + cellSize, top + cellSize)

                val baseColor = when (cell.level) {
                    0 -> emptyColorArgb
                    1 -> blendArgb(emptyColorArgb, habitColorArgb, 0.30f)
                    2 -> blendArgb(emptyColorArgb, habitColorArgb, 0.55f)
                    3 -> blendArgb(emptyColorArgb, habitColorArgb, 0.78f)
                    else -> habitColorArgb
                }

                fillPaint.color = baseColor
                if (cell.isFuture) {
                    fillPaint.alpha = (Color.alpha(baseColor) * 0.35f).roundToInt()
                }
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)

                if (cell.date == today) {
                    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
                }
            }
        }

        return bitmap
    }

    private fun blendArgb(fromColor: Int, toColor: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inverse = 1f - t
        val a = (Color.alpha(fromColor) * inverse + Color.alpha(toColor) * t).roundToInt()
        val r = (Color.red(fromColor) * inverse + Color.red(toColor) * t).roundToInt()
        val g = (Color.green(fromColor) * inverse + Color.green(toColor) * t).roundToInt()
        val b = (Color.blue(fromColor) * inverse + Color.blue(toColor) * t).roundToInt()
        return Color.argb(a, r, g, b)
    }
}
