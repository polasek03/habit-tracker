package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HeatmapCalculatorTest {

    private val today = LocalDate.of(2026, 12, 24) // Thursday

    @Test
    fun buildOverallHeatmap_andBuildHabitHeatmap_defaultTo52WeeksBy7Days() {
        val overallGrid = HeatmapCalculator.buildOverallHeatmap(
            habits = emptyList(),
            completedLogs = emptyList(),
            today = today
        )
        val habitGrid = HeatmapCalculator.buildHabitHeatmap(
            completedDates = emptySet(),
            today = today
        )

        assertEquals(52, overallGrid.weeks.size)
        assertTrue(overallGrid.weeks.all { it.size == 7 })
        assertEquals(52, habitGrid.weeks.size)
        assertTrue(habitGrid.weeks.all { it.size == 7 })
    }

    @Test
    fun weekStartDay_alignsFirstCellOfEveryWeekForMondayAndSunday() {
        val mondayOverall = HeatmapCalculator.buildOverallHeatmap(
            habits = emptyList(),
            completedLogs = emptyList(),
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val sundayOverall = HeatmapCalculator.buildOverallHeatmap(
            habits = emptyList(),
            completedLogs = emptyList(),
            today = today,
            weekStartDay = DayOfWeek.SUNDAY
        )
        val mondayHabit = HeatmapCalculator.buildHabitHeatmap(
            completedDates = emptySet(),
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val sundayHabit = HeatmapCalculator.buildHabitHeatmap(
            completedDates = emptySet(),
            today = today,
            weekStartDay = DayOfWeek.SUNDAY
        )

        assertEquals(DayOfWeek.MONDAY, mondayOverall.weekStartDay)
        assertTrue(mondayOverall.weeks.all { it.first().date.dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(DayOfWeek.SUNDAY, sundayOverall.weekStartDay)
        assertTrue(sundayOverall.weeks.all { it.first().date.dayOfWeek == DayOfWeek.SUNDAY })

        assertEquals(DayOfWeek.MONDAY, mondayHabit.weekStartDay)
        assertTrue(mondayHabit.weeks.all { it.first().date.dayOfWeek == DayOfWeek.MONDAY })
        assertEquals(DayOfWeek.SUNDAY, sundayHabit.weekStartDay)
        assertTrue(sundayHabit.weeks.all { it.first().date.dayOfWeek == DayOfWeek.SUNDAY })
    }

    @Test
    fun futureCellsInFinalWeek_haveIsFutureTrueCountZeroAndLevelZero() {
        val habit = Habit(
            id = 1L,
            name = "Daily Habit",
            scheduledDays = DayOfWeek.entries.toSet(),
            createdAt = today.minusDays(30)
        )
        val futureDate = today.plusDays(1) // Friday in final week
        val overallGrid = HeatmapCalculator.buildOverallHeatmap(
            habits = listOf(habit),
            completedLogs = listOf(
                HabitLog(id = 1L, habitId = 1L, date = futureDate, isCompleted = true)
            ),
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val habitGrid = HeatmapCalculator.buildHabitHeatmap(
            completedDates = setOf(futureDate),
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )

        val overallFutureCells = overallGrid.weeks.last().filter { it.date.isAfter(today) }
        val overallNonFutureCells = overallGrid.weeks.last().filterNot { it.date.isAfter(today) }
        assertEquals(3, overallFutureCells.size) // Fri, Sat, Sun
        assertTrue(overallFutureCells.all { it.isFuture && it.count == 0 && it.level == 0 })
        assertTrue(overallNonFutureCells.none { it.isFuture })

        val habitFutureCells = habitGrid.weeks.last().filter { it.date.isAfter(today) }
        val habitNonFutureCells = habitGrid.weeks.last().filterNot { it.date.isAfter(today) }
        assertEquals(3, habitFutureCells.size)
        assertTrue(habitFutureCells.all { it.isFuture && it.count == 0 && it.level == 0 })
        assertTrue(habitNonFutureCells.none { it.isFuture })
    }

    @Test
    fun buildOverallHeatmap_mapsCompletionRatiosToLevels0Through4() {
        val habits = (1L..4L).map { id ->
            Habit(
                id = id,
                name = "Habit $id",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(30)
            )
        }

        val day0 = today.minusDays(4) // 0 / 4 -> level 0
        val day1 = today.minusDays(3) // 1 / 4 -> level 1
        val day2 = today.minusDays(2) // 2 / 4 -> level 2
        val day3 = today.minusDays(1) // 3 / 4 -> level 3
        val day4 = today              // 4 / 4 -> level 4

        var nextLogId = 1L
        val logs = buildList {
            add(HabitLog(id = nextLogId++, habitId = 1L, date = day1, isCompleted = true))

            add(HabitLog(id = nextLogId++, habitId = 1L, date = day2, isCompleted = true))
            add(HabitLog(id = nextLogId++, habitId = 2L, date = day2, isCompleted = true))

            add(HabitLog(id = nextLogId++, habitId = 1L, date = day3, isCompleted = true))
            add(HabitLog(id = nextLogId++, habitId = 2L, date = day3, isCompleted = true))
            add(HabitLog(id = nextLogId++, habitId = 3L, date = day3, isCompleted = true))

            (1L..4L).forEach { habitId ->
                add(HabitLog(id = nextLogId++, habitId = habitId, date = day4, isCompleted = true))
            }
        }

        val grid = HeatmapCalculator.buildOverallHeatmap(
            habits = habits,
            completedLogs = logs,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val cellsByDate = grid.weeks.flatten().associateBy { it.date }

        assertEquals(0, cellsByDate.getValue(day0).count)
        assertEquals(0, cellsByDate.getValue(day0).level)

        assertEquals(1, cellsByDate.getValue(day1).count)
        assertEquals(1, cellsByDate.getValue(day1).level)

        assertEquals(2, cellsByDate.getValue(day2).count)
        assertEquals(2, cellsByDate.getValue(day2).level)

        assertEquals(3, cellsByDate.getValue(day3).count)
        assertEquals(3, cellsByDate.getValue(day3).level)

        assertEquals(4, cellsByDate.getValue(day4).count)
        assertEquals(4, cellsByDate.getValue(day4).level)
    }

    @Test
    fun buildHabitHeatmap_producesLevel4ForCompletedAndLevel0ForUncompleted() {
        val completedDate = today.minusDays(2)
        val uncompletedDate = today.minusDays(1)

        val grid = HeatmapCalculator.buildHabitHeatmap(
            completedDates = setOf(completedDate, today),
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val cellsByDate = grid.weeks.flatten().associateBy { it.date }

        val completedCell = cellsByDate.getValue(completedDate)
        assertEquals(1, completedCell.count)
        assertEquals(4, completedCell.level)
        assertFalse(completedCell.isFuture)

        val todayCell = cellsByDate.getValue(today)
        assertEquals(1, todayCell.count)
        assertEquals(4, todayCell.level)
        assertFalse(todayCell.isFuture)

        val uncompletedCell = cellsByDate.getValue(uncompletedDate)
        assertEquals(0, uncompletedCell.count)
        assertEquals(0, uncompletedCell.level)
        assertFalse(uncompletedCell.isFuture)
    }

    @Test
    fun calculateCompletionRate_respectsScheduledDaysAndReturnsZeroWhenNoneScheduled() {
        val start = LocalDate.of(2026, 12, 14) // Monday
        val end = LocalDate.of(2026, 12, 20)   // Sunday
        val scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

        // Complete Mon, Wed (2 of 3 scheduled) plus Tue (unscheduled, should be ignored)
        val completedDates = setOf(
            LocalDate.of(2026, 12, 14), // Monday
            LocalDate.of(2026, 12, 15), // Tuesday (unscheduled)
            LocalDate.of(2026, 12, 16)  // Wednesday
        )

        val rate = HeatmapCalculator.calculateCompletionRate(
            scheduledDays = scheduledDays,
            completedDates = completedDates,
            startDate = start,
            endDate = end
        )
        assertEquals(2f / 3f, rate, 0.0001f)

        // Range contains only Tuesday & Thursday; habit scheduled on Monday & Friday -> 0 scheduled days
        val noScheduledInRangeRate = HeatmapCalculator.calculateCompletionRate(
            scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
            completedDates = setOf(LocalDate.of(2026, 12, 15)),
            startDate = LocalDate.of(2026, 12, 15), // Tuesday
            endDate = LocalDate.of(2026, 12, 17)    // Thursday
        )
        assertEquals(0f, noScheduledInRangeRate, 0.0001f)
    }

    @Test
    fun buildMeasurableHabitHeatmap_mapsValuesAgainstTargetToLevels0Through4() {
        val day0 = today.minusDays(5) // 0.0 (0%) -> level 0
        val day1 = today.minusDays(4) // 2.0 (25%) -> level 1
        val day2 = today.minusDays(3) // 4.0 (50%) -> level 2
        val day3 = today.minusDays(2) // 6.0 (75%) -> level 3
        val day4 = today.minusDays(1) // 8.0 (100%) -> level 4
        val day5 = today              // 10.0 (125%) -> level 4

        val grid = HeatmapCalculator.buildMeasurableHabitHeatmap(
            valuesByDate = mapOf(
                day0 to 0.0,
                day1 to 2.0,
                day2 to 4.0,
                day3 to 6.0,
                day4 to 8.0,
                day5 to 10.0
            ),
            targetValue = 8.0,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val cellsByDate = grid.weeks.flatten().associateBy { it.date }

        assertEquals(0, cellsByDate.getValue(day0).level)
        assertEquals(1, cellsByDate.getValue(day1).level)
        assertEquals(2, cellsByDate.getValue(day2).level)
        assertEquals(3, cellsByDate.getValue(day3).level)
        assertEquals(4, cellsByDate.getValue(day4).level)
        assertEquals(4, cellsByDate.getValue(day5).level)
    }

    @Test
    fun buildMultitaskHabitHeatmap_preservesSubtaskMaskAndMapsLevels() {
        val noneDone = today.minusDays(2)    // mask 0b000 (0/3) -> level 0
        val partialDone = today.minusDays(1) // mask 0b101 (2/3) -> level 2
        val allDone = today                  // mask 0b111 (3/3) -> level 4

        val grid = HeatmapCalculator.buildMultitaskHabitHeatmap(
            masksByDate = mapOf(
                noneDone to 0b000,
                partialDone to 0b101,
                allDone to 0b111
            ),
            totalSubtasks = 3,
            today = today,
            weekStartDay = DayOfWeek.MONDAY
        )
        val cellsByDate = grid.weeks.flatten().associateBy { it.date }

        val noneCell = cellsByDate.getValue(noneDone)
        assertEquals(0b000, noneCell.subtaskMask)
        assertEquals(0, noneCell.count)
        assertEquals(0, noneCell.level)

        val partialCell = cellsByDate.getValue(partialDone)
        assertEquals(0b101, partialCell.subtaskMask)
        assertEquals(2, partialCell.count)
        assertEquals(2, partialCell.level)

        val allCell = cellsByDate.getValue(allDone)
        assertEquals(0b111, allCell.subtaskMask)
        assertEquals(3, allCell.count)
        assertEquals(4, allCell.level)
    }

    @Test
    fun buildQuitHabitHeatmap_distinguishesPreCreationCleanResistedAndSlipDays() {
        val createdAt = today.minusDays(4)
        val beforeCreation = createdAt.minusDays(1)
        val cleanDay = today.minusDays(3)
        val resistedDay = today.minusDays(2)
        val slipDay = today.minusDays(1)

        val grid = HeatmapCalculator.buildQuitHabitHeatmap(
            createdAt = createdAt,
            slipDates = setOf(slipDay),
            today = today,
            weekStartDay = DayOfWeek.MONDAY,
            resistedDates = setOf(resistedDay)
        )
        val cellsByDate = grid.weeks.flatten().associateBy { it.date }

        val preCreationCell = cellsByDate.getValue(beforeCreation)
        assertEquals(0, preCreationCell.level)
        assertFalse(preCreationCell.isSlip)
        assertFalse(preCreationCell.isResisted)
        assertFalse(preCreationCell.isFuture)

        val cleanCell = cellsByDate.getValue(cleanDay)
        assertEquals(4, cleanCell.level)
        assertEquals(1, cleanCell.count)
        assertFalse(cleanCell.isSlip)
        assertFalse(cleanCell.isResisted)
        assertFalse(cleanCell.isFuture)

        val resistedCell = cellsByDate.getValue(resistedDay)
        assertEquals(4, resistedCell.level)
        assertEquals(1, resistedCell.count)
        assertTrue(resistedCell.isResisted)
        assertFalse(resistedCell.isSlip)
        assertFalse(resistedCell.isFuture)

        val slipCell = cellsByDate.getValue(slipDay)
        assertEquals(0, slipCell.level)
        assertEquals(0, slipCell.count)
        assertTrue(slipCell.isSlip)
        assertFalse(slipCell.isResisted)
        assertFalse(slipCell.isFuture)

        val todayCell = cellsByDate.getValue(today)
        assertEquals(4, todayCell.level)
        assertFalse(todayCell.isSlip)
        assertFalse(todayCell.isResisted)
    }
}
