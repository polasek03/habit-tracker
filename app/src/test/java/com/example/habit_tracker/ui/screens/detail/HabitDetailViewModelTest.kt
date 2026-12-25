package com.example.habit_tracker.ui.screens.detail

import com.example.habit_tracker.data.reminder.ReminderScheduler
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class HabitDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val today = LocalDate.of(2026, 12, 24) // Thursday

    private lateinit var repository: FakeHabitRepository
    private lateinit var preferencesFlow: MutableStateFlow<UserPreferences>
    private lateinit var reminderScheduler: FakeReminderScheduler

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeHabitRepository()
        preferencesFlow = MutableStateFlow(UserPreferences())
        reminderScheduler = FakeReminderScheduler()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(habitId: Long): HabitDetailViewModel =
        HabitDetailViewModel(
            habitId = habitId,
            habitRepository = repository,
            preferencesFlow = preferencesFlow,
            reminderScheduler = reminderScheduler,
            todayProvider = { today },
            computationDispatcher = testDispatcher
        )

    @Test
    fun uiState_loadsHabitStatsHeatmapMonthlyBarsAndRecentDates() = runTest {
        val habitId = repository.createHabit(
            Habit(
                name = "Read 20 pages",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(40)
            )
        )
        // 3 consecutive days ending today -> current streak 3, longest streak 3
        repository.toggleHabitCompletion(habitId, today)
        repository.toggleHabitCompletion(habitId, today.minusDays(1))
        repository.toggleHabitCompletion(habitId, today.minusDays(2))

        val viewModel = createViewModel(habitId)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.notFound)
        assertEquals(habitId, state.habit?.id)
        assertEquals("Read 20 pages", state.habit?.name)
        assertTrue(state.isCompletedToday)
        assertEquals(3, state.currentStreak)
        assertEquals(3, state.longestStreak)
        assertEquals(3f / 30f, state.completionRate30d, 0.001f)
        assertEquals(3, state.totalCompletions)
        assertNotNull(state.heatmap)
        assertEquals(52, state.heatmap!!.weeks.size)
        assertEquals(6, state.monthlyBars.size)
        assertEquals(
            listOf(today, today.minusDays(1), today.minusDays(2)),
            state.recentCompletedDates
        )

        collectJob.cancel()
    }

    @Test
    fun toggleToday_flipsIsCompletedTodayAndUpdatesTotalCompletions() = runTest {
        val habitId = repository.createHabit(
            Habit(
                name = "Hydrate",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(5)
            )
        )
        val viewModel = createViewModel(habitId)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCompletedToday)
        assertEquals(0, viewModel.uiState.value.totalCompletions)

        viewModel.toggleToday()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isCompletedToday)
        assertEquals(1, viewModel.uiState.value.totalCompletions)

        viewModel.toggleToday()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCompletedToday)
        assertEquals(0, viewModel.uiState.value.totalCompletions)

        collectJob.cancel()
    }

    @Test
    fun toggleDate_togglesPastDateAndIgnoresFutureDate() = runTest {
        val habitId = repository.createHabit(
            Habit(
                name = "Stretch",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(10)
            )
        )
        val pastDate = today.minusDays(3)
        val futureDate = today.plusDays(1)

        val viewModel = createViewModel(habitId)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        advanceUntilIdle()

        viewModel.toggleDate(pastDate)
        advanceUntilIdle()

        assertTrue(pastDate in viewModel.uiState.value.completedDates)
        assertEquals(1, viewModel.uiState.value.totalCompletions)

        viewModel.toggleDate(pastDate)
        advanceUntilIdle()

        assertFalse(pastDate in viewModel.uiState.value.completedDates)
        assertEquals(0, viewModel.uiState.value.totalCompletions)

        viewModel.toggleDate(futureDate)
        advanceUntilIdle()

        assertFalse(futureDate in viewModel.uiState.value.completedDates)
        assertEquals(0, viewModel.uiState.value.totalCompletions)

        collectJob.cancel()
    }

    @Test
    fun updateHabit_updatesFieldsIncludingIconNameAndReschedulesReminder() = runTest {
        val habitId = repository.createHabit(
            Habit(
                name = "Workout",
                description = "Old description",
                colorHex = 0xFF112233,
                iconName = "check_circle",
                scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                reminderTime = null,
                createdAt = today
            )
        )
        val viewModel = createViewModel(habitId)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        advanceUntilIdle()

        val reminderTime = LocalTime.of(7, 30)
        viewModel.updateHabit(
            name = "  Strength Training  ",
            description = "  45 minutes  ",
            colorHex = 0xFF445566,
            iconName = "fitness_center",
            scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            reminderTime = reminderTime
        )
        advanceUntilIdle()

        val updated = viewModel.uiState.value.habit!!
        assertEquals("Strength Training", updated.name)
        assertEquals("45 minutes", updated.description)
        assertEquals(0xFF445566, updated.colorHex)
        assertEquals("fitness_center", updated.iconName)
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            updated.scheduledDays
        )
        assertEquals(reminderTime, updated.reminderTime)
        assertEquals(updated, reminderScheduler.scheduledHabits.last())

        // Clearing reminderTime delegates updated habit (with null reminderTime) to scheduler
        viewModel.updateHabit(
            name = "Strength Training",
            description = "45 minutes",
            colorHex = 0xFF445566,
            iconName = "fitness_center",
            scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            reminderTime = null
        )
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.habit!!.reminderTime)
        assertNull(reminderScheduler.scheduledHabits.last().reminderTime)

        collectJob.cancel()
    }

    @Test
    fun deleteHabit_removesHabitCancelsReminderAndSetsNotFound() = runTest {
        val habitId = repository.createHabit(
            Habit(
                name = "Temp Habit",
                scheduledDays = DayOfWeek.entries.toSet(),
                reminderTime = LocalTime.of(9, 0),
                createdAt = today
            )
        )
        val viewModel = createViewModel(habitId)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.notFound)

        viewModel.deleteHabit()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notFound)
        assertNull(viewModel.uiState.value.habit)
        assertEquals(listOf(habitId), reminderScheduler.cancelledHabitIds)

        collectJob.cancel()
    }

    private class FakeReminderScheduler : ReminderScheduler {
        val scheduledHabits: MutableList<Habit> = mutableListOf()
        val cancelledHabitIds: MutableList<Long> = mutableListOf()

        override fun scheduleReminder(habit: Habit) {
            scheduledHabits.add(habit)
        }

        override fun cancelReminder(habitId: Long) {
            cancelledHabitIds.add(habitId)
        }

        override suspend fun rescheduleAllReminders(habits: List<Habit>) {
            habits.forEach(::scheduleReminder)
        }
    }
}
