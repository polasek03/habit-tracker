package com.example.habit_tracker.domain.logic

import androidx.compose.runtime.Immutable
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Immutable
data class HeatmapCell(
    val date: LocalDate,
    val count: Int,
    val level: Int, // 0..4
    val isFuture: Boolean,
    val subtaskMask: Int = 0,
    val isSlip: Boolean = false,
    val isResisted: Boolean = false
)

@Immutable
data class HeatmapGrid(
    val weeks: List<List<HeatmapCell>>, // outer = week columns (oldest -> newest), inner = 7 days
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weekStartDay: DayOfWeek
)

object HeatmapCalculator {

    fun buildOverallHeatmap(
        habits: List<Habit>,
        completedLogs: List<HabitLog>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
        weeksCount: Int = 52
    ): HeatmapGrid {
        val safeWeeksCount = weeksCount.coerceAtLeast(1)
        val lastWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val firstWeekStart = lastWeekStart.minusWeeks((safeWeeksCount - 1).toLong())
        val endDate = lastWeekStart.plusDays(6)

        val activeHabitIds = habits.mapTo(hashSetOf()) { it.id }
        val countsByDate = completedLogs
            .asSequence()
            .filter { it.isCompleted && it.habitId in activeHabitIds }
            .groupingBy { it.date }
            .eachCount()

        val weeks = List(safeWeeksCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                if (date.isAfter(today)) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = true
                    )
                } else {
                    val count = countsByDate[date] ?: 0
                    val level = if (count == 0) {
                        0
                    } else {
                        val denominator = habits
                            .count { ScheduleUtils.isScheduledOn(it, date) }
                            .coerceAtLeast(1)
                        val ratio = count.toFloat() / denominator
                        when {
                            ratio <= 0.25f -> 1
                            ratio <= 0.50f -> 2
                            ratio <= 0.75f -> 3
                            else -> 4
                        }
                    }
                    HeatmapCell(
                        date = date,
                        count = count,
                        level = level,
                        isFuture = false
                    )
                }
            }
        }

        return HeatmapGrid(
            weeks = weeks,
            startDate = firstWeekStart,
            endDate = endDate,
            weekStartDay = weekStartDay
        )
    }

    fun buildHabitHeatmap(
        completedDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
        weeksCount: Int = 52
    ): HeatmapGrid {
        val safeWeeksCount = weeksCount.coerceAtLeast(1)
        val lastWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val firstWeekStart = lastWeekStart.minusWeeks((safeWeeksCount - 1).toLong())
        val endDate = lastWeekStart.plusDays(6)

        val weeks = List(safeWeeksCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                if (date.isAfter(today)) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = true
                    )
                } else {
                    val isCompleted = date in completedDates
                    HeatmapCell(
                        date = date,
                        count = if (isCompleted) 1 else 0,
                        level = if (isCompleted) 4 else 0,
                        isFuture = false
                    )
                }
            }
        }

        return HeatmapGrid(
            weeks = weeks,
            startDate = firstWeekStart,
            endDate = endDate,
            weekStartDay = weekStartDay
        )
    }

    fun buildMeasurableHabitHeatmap(
        valuesByDate: Map<LocalDate, Double>,
        targetValue: Double,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
        weeksCount: Int = 52
    ): HeatmapGrid {
        val safeWeeksCount = weeksCount.coerceAtLeast(1)
        val lastWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val firstWeekStart = lastWeekStart.minusWeeks((safeWeeksCount - 1).toLong())
        val endDate = lastWeekStart.plusDays(6)

        val weeks = List(safeWeeksCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                if (date.isAfter(today)) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = true
                    )
                } else {
                    val v = valuesByDate[date] ?: 0.0
                    val ratio = v / targetValue.coerceAtLeast(0.0001)
                    val level = when {
                        v <= 0.0 -> 0
                        ratio >= 1.0 -> 4
                        ratio >= 0.75 -> 3
                        ratio >= 0.50 -> 2
                        else -> 1
                    }
                    HeatmapCell(
                        date = date,
                        count = v.toInt(),
                        level = level,
                        isFuture = false
                    )
                }
            }
        }

        return HeatmapGrid(
            weeks = weeks,
            startDate = firstWeekStart,
            endDate = endDate,
            weekStartDay = weekStartDay
        )
    }

    fun buildMultitaskHabitHeatmap(
        masksByDate: Map<LocalDate, Int>,
        totalSubtasks: Int,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
        weeksCount: Int = 52
    ): HeatmapGrid {
        val safeWeeksCount = weeksCount.coerceAtLeast(1)
        val lastWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val firstWeekStart = lastWeekStart.minusWeeks((safeWeeksCount - 1).toLong())
        val endDate = lastWeekStart.plusDays(6)

        val weeks = List(safeWeeksCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                if (date.isAfter(today)) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = true
                    )
                } else {
                    val mask = masksByDate[date] ?: 0
                    val count = Integer.bitCount(mask)
                    val level = when {
                        count == 0 -> 0
                        totalSubtasks > 0 && count >= totalSubtasks -> 4
                        else -> 2
                    }
                    HeatmapCell(
                        date = date,
                        count = count,
                        level = level,
                        isFuture = false,
                        subtaskMask = mask
                    )
                }
            }
        }

        return HeatmapGrid(
            weeks = weeks,
            startDate = firstWeekStart,
            endDate = endDate,
            weekStartDay = weekStartDay
        )
    }

    fun buildQuitHabitHeatmap(
        createdAt: LocalDate,
        slipDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
        weeksCount: Int = 52,
        resistedDates: Set<LocalDate> = emptySet()
    ): HeatmapGrid {
        val safeWeeksCount = weeksCount.coerceAtLeast(1)
        val lastWeekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val firstWeekStart = lastWeekStart.minusWeeks((safeWeeksCount - 1).toLong())
        val endDate = lastWeekStart.plusDays(6)

        val weeks = List(safeWeeksCount) { weekIndex ->
            val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
            List(7) { dayOffset ->
                val date = weekStart.plusDays(dayOffset.toLong())
                if (date.isAfter(today)) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = true
                    )
                } else if (date.isBefore(createdAt)) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = false,
                        isSlip = false,
                        isResisted = false
                    )
                } else if (date in slipDates) {
                    HeatmapCell(
                        date = date,
                        count = 0,
                        level = 0,
                        isFuture = false,
                        isSlip = true,
                        isResisted = false
                    )
                } else if (date in resistedDates) {
                    HeatmapCell(
                        date = date,
                        count = 1,
                        level = 4,
                        isFuture = false,
                        isSlip = false,
                        isResisted = true
                    )
                } else {
                    HeatmapCell(
                        date = date,
                        count = 1,
                        level = 4,
                        isFuture = false,
                        isSlip = false,
                        isResisted = false
                    )
                }
            }
        }

        return HeatmapGrid(
            weeks = weeks,
            startDate = firstWeekStart,
            endDate = endDate,
            weekStartDay = weekStartDay
        )
    }

    fun calculateCompletionRate(
        scheduledDays: Set<DayOfWeek>,
        completedDates: Set<LocalDate>,
        startDate: LocalDate,
        endDate: LocalDate
    ): Float {
        if (scheduledDays.isEmpty() || startDate.isAfter(endDate)) return 0f

        var totalScheduled = 0
        var completedScheduled = 0
        var day = startDate
        while (!day.isAfter(endDate)) {
            if (ScheduleUtils.isScheduledOn(scheduledDays, day)) {
                totalScheduled++
                if (day in completedDates) {
                    completedScheduled++
                }
            }
            day = day.plusDays(1)
        }

        if (totalScheduled == 0) return 0f
        return (completedScheduled.toFloat() / totalScheduled).coerceIn(0f, 1f)
    }
}
