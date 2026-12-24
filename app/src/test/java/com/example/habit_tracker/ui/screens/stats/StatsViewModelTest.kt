package com.example.habit_tracker.ui.screens.stats

import com.example.habit_tracker.data.repository.FakeHabitRepository
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val today = LocalDate.of(2026, 12, 24) // Thursday

    private lateinit var repository: FakeHabitRepository
    private lateinit var preferencesFlow: MutableStateFlow<UserPreferences>
    private lateinit var viewModel: StatsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeHabitRepository()
        preferencesFlow = MutableStateFlow(UserPreferences())
        viewModel = StatsViewModel(
            habitRepository = repository,
            preferencesFlow = preferencesFlow,
            todayProvider = { today },
            computationDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_computesOverallHeatmapYearlyTotalStreaksRateAndCompletedToday() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val dailyHabitId = repository.createHabit(
            Habit(
                name = "Read",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(60)
            )
        )
        val thursdayHabitId = repository.createHabit(
            Habit(
                name = "Weekly Review",
                scheduledDays = setOf(DayOfWeek.THURSDAY),
                createdAt = today.minusDays(60)
            )
        )

        // Daily habit: completed 4 days in a row ending today (within last 30 days)
        (0L..3L).forEach { offset ->
            repository.toggleHabitCompletion(dailyHabitId, today.minusDays(offset))
        }
        // Thursday habit: completed last Thursday only (not today)
        repository.toggleHabitCompletion(thursdayHabitId, today.minusWeeks(1))

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(today, state.today)
        assertEquals(2, state.activeHabitCount)
        val overallHeatmap = state.overallHeatmap
        assertNotNull(overallHeatmap)
        assertEquals(52, overallHeatmap!!.weeks.size)
        assertTrue(overallHeatmap.weeks.all { it.size == 7 })
        assertEquals(5, state.totalCompletionsThisYear)

        val dailyStats = state.habitStats.first { it.habit.id == dailyHabitId }
        assertTrue(dailyStats.isCompletedToday)
        assertEquals(4, dailyStats.currentStreak)
        assertEquals(4, dailyStats.longestStreak)
        assertEquals(4, dailyStats.totalCompletions)
        assertEquals(4f / 30f, dailyStats.completionRate30d, 0.0001f)

        val thursdayStats = state.habitStats.first { it.habit.id == thursdayHabitId }
        assertFalse(thursdayStats.isCompletedToday)
        assertEquals(1, thursdayStats.currentStreak)
        assertEquals(1, thursdayStats.longestStreak)
        assertEquals(1, thursdayStats.totalCompletions)

        val todayCell = overallHeatmap.weeks.flatten().first { it.date == today }
        assertEquals(1, todayCell.count)
        assertEquals(2, todayCell.level) // 1 / 2 scheduled habits = 0.50 -> level 2

        collectJob.cancel()
    }

    @Test
    fun toggleHabitToday_flipsIsCompletedTodayAndUpdatesTotalsAndCurrentStreak() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Meditate",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(10)
            )
        )
        repository.toggleHabitCompletion(habitId, today.minusDays(1))
        advanceUntilIdle()

        var stats = viewModel.uiState.value.habitStats.single()
        assertFalse(stats.isCompletedToday)
        assertEquals(1, stats.totalCompletions)
        assertEquals(1, stats.currentStreak)

        viewModel.toggleHabitToday(habitId)
        advanceUntilIdle()

        stats = viewModel.uiState.value.habitStats.single()
        assertTrue(stats.isCompletedToday)
        assertEquals(2, stats.totalCompletions)
        assertEquals(2, stats.currentStreak)

        viewModel.toggleHabitToday(habitId)
        advanceUntilIdle()

        stats = viewModel.uiState.value.habitStats.single()
        assertFalse(stats.isCompletedToday)
        assertEquals(1, stats.totalCompletions)
        assertEquals(1, stats.currentStreak)

        collectJob.cancel()
    }

    @Test
    fun toggleHabitOnDate_togglesPastDateAndUpdatesCompletedDatesAndLongestStreak() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Exercise",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(30)
            )
        )
        val day1 = today.minusDays(10)
        val day2 = today.minusDays(9)
        val day3 = today.minusDays(8)

        repository.toggleHabitCompletion(habitId, day1)
        repository.toggleHabitCompletion(habitId, day3)
        advanceUntilIdle()

        var stats = viewModel.uiState.value.habitStats.single()
        assertEquals(setOf(day1, day3), stats.completedDates)
        assertEquals(1, stats.longestStreak)

        // Fill the gap to form a 3-day streak
        viewModel.toggleHabitOnDate(habitId, day2)
        advanceUntilIdle()

        stats = viewModel.uiState.value.habitStats.single()
        assertEquals(setOf(day1, day2, day3), stats.completedDates)
        assertEquals(3, stats.longestStreak)

        // Toggle day2 back off to break the streak
        viewModel.toggleHabitOnDate(habitId, day2)
        advanceUntilIdle()

        stats = viewModel.uiState.value.habitStats.single()
        assertEquals(setOf(day1, day3), stats.completedDates)
        assertEquals(1, stats.longestStreak)

        collectJob.cancel()
    }

    @Test
    fun toggleHabitOnDate_ignoresFutureDate() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Journal",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(5)
            )
        )
        advanceUntilIdle()

        val futureDate = today.plusDays(1)
        viewModel.toggleHabitOnDate(habitId, futureDate)
        advanceUntilIdle()

        val stats = viewModel.uiState.value.habitStats.single()
        assertTrue(stats.completedDates.isEmpty())
        assertEquals(0, stats.totalCompletions)
        assertEquals(0, viewModel.uiState.value.totalCompletionsThisYear)

        collectJob.cancel()
    }
}
