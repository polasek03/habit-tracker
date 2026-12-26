package com.example.habit_tracker.ui.screens.today

import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.FakeHabitRepository
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val today = LocalDate.of(2026, 12, 24) // Thursday

    private lateinit var repository: FakeHabitRepository
    private lateinit var reminderScheduler: FakeReminderScheduler
    private lateinit var viewModel: TodayViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeHabitRepository()
        reminderScheduler = FakeReminderScheduler()
        viewModel = TodayViewModel(
            habitRepository = repository,
            todayProvider = { today },
            reminderScheduler = reminderScheduler,
            computationDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun activeHabits_splitIntoScheduledTodayAndNotScheduledToday() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        repository.createHabit(
            Habit(
                name = "Daily Drink Water",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today
            )
        )
        repository.createHabit(
            Habit(
                name = "Thursday Review",
                scheduledDays = setOf(DayOfWeek.THURSDAY),
                createdAt = today
            )
        )
        repository.createHabit(
            Habit(
                name = "MWF Workout",
                scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                createdAt = today
            )
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(today, state.today)
        assertEquals(
            listOf("Daily Drink Water", "Thursday Review"),
            state.scheduledToday.map { it.habit.name }
        )
        assertEquals(
            listOf("MWF Workout"),
            state.notScheduledToday.map { it.habit.name }
        )
        assertEquals(2, state.totalScheduledCount)
        assertEquals(0, state.completedCount)

        collectJob.cancel()
    }

    @Test
    fun toggleHabit_updatesCompletionCompletedCountAndCurrentStreak() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Read 20 pages",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today.minusDays(5)
            )
        )
        repository.toggleHabitCompletion(habitId, today.minusDays(1))
        advanceUntilIdle()

        var item = viewModel.uiState.value.scheduledToday.single()
        assertFalse(item.isCompletedToday)
        assertEquals(0, viewModel.uiState.value.completedCount)
        assertEquals(1, item.currentStreak)

        viewModel.toggleHabit(habitId)
        advanceUntilIdle()

        item = viewModel.uiState.value.scheduledToday.single()
        assertTrue(item.isCompletedToday)
        assertEquals(1, viewModel.uiState.value.completedCount)
        assertEquals(2, item.currentStreak)

        viewModel.toggleHabit(habitId)
        advanceUntilIdle()

        item = viewModel.uiState.value.scheduledToday.single()
        assertFalse(item.isCompletedToday)
        assertEquals(0, viewModel.uiState.value.completedCount)
        assertEquals(1, item.currentStreak)

        collectJob.cancel()
    }

    @Test
    fun saveHabit_createsUpdatesAndIgnoresInvalidInputs() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        viewModel.saveHabit(
            existingHabit = null,
            name = "   ",
            description = "Blank name ignored",
            colorHex = 0xFF123456,
            scheduledDays = setOf(DayOfWeek.THURSDAY)
        )
        viewModel.saveHabit(
            existingHabit = null,
            name = "No Days",
            description = "Empty days ignored",
            colorHex = 0xFF123456,
            scheduledDays = emptySet()
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.scheduledToday.isEmpty())
        assertTrue(viewModel.uiState.value.notScheduledToday.isEmpty())

        viewModel.saveHabit(
            existingHabit = null,
            name = "  Meditate  ",
            description = "  10 minutes  ",
            colorHex = 0xFF336699,
            scheduledDays = setOf(DayOfWeek.THURSDAY)
        )
        advanceUntilIdle()

        val created = viewModel.uiState.value.scheduledToday.single().habit
        assertEquals("Meditate", created.name)
        assertEquals("10 minutes", created.description)
        assertEquals(0xFF336699, created.colorHex)
        assertEquals(setOf(DayOfWeek.THURSDAY), created.scheduledDays)
        assertEquals(today, created.createdAt)

        viewModel.saveHabit(
            existingHabit = created,
            name = "Morning Meditation",
            description = "15 minutes",
            colorHex = 0xFFAA5500,
            scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        )
        advanceUntilIdle()

        val updated = viewModel.uiState.value.scheduledToday.single().habit
        assertEquals(created.id, updated.id)
        assertEquals("Morning Meditation", updated.name)
        assertEquals("15 minutes", updated.description)
        assertEquals(0xFFAA5500, updated.colorHex)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), updated.scheduledDays)

        collectJob.cancel()
    }

    @Test
    fun archiveAndUnarchiveHabit_movesBetweenActiveAndArchivedLists() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Journal",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today
            )
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.scheduledToday.size)
        assertTrue(viewModel.uiState.value.archivedHabits.isEmpty())

        viewModel.archiveHabit(habitId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.scheduledToday.isEmpty())
        assertEquals(listOf(habitId), viewModel.uiState.value.archivedHabits.map { it.id })
        assertTrue(viewModel.uiState.value.archivedHabits.single().isArchived)

        viewModel.unarchiveHabit(habitId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.archivedHabits.isEmpty())
        assertEquals(listOf(habitId), viewModel.uiState.value.scheduledToday.map { it.habit.id })
        assertFalse(viewModel.uiState.value.scheduledToday.single().habit.isArchived)

        collectJob.cancel()
    }

    @Test
    fun deleteHabit_removesHabitFromActiveAndArchivedLists() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val activeId = repository.createHabit(
            Habit(
                name = "Active Habit",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today
            )
        )
        val archivedId = repository.createHabit(
            Habit(
                name = "Archived Habit",
                scheduledDays = DayOfWeek.entries.toSet(),
                isArchived = true,
                createdAt = today
            )
        )
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.scheduledToday.size)
        assertEquals(1, viewModel.uiState.value.archivedHabits.size)

        viewModel.deleteHabit(activeId)
        viewModel.deleteHabit(archivedId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.scheduledToday.isEmpty())
        assertTrue(viewModel.uiState.value.notScheduledToday.isEmpty())
        assertTrue(viewModel.uiState.value.archivedHabits.isEmpty())

        collectJob.cancel()
    }

    @Test
    fun saveHabit_withReminderTime_schedulesReminderWithAssignedId() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        val reminderTime = LocalTime.of(8, 30)

        viewModel.saveHabit(
            existingHabit = null,
            name = "Morning Stretch",
            description = "5 minutes",
            colorHex = 0xFF336699,
            scheduledDays = setOf(DayOfWeek.THURSDAY),
            reminderTime = reminderTime
        )
        advanceUntilIdle()

        val created = viewModel.uiState.value.scheduledToday.single().habit
        assertEquals(reminderTime, created.reminderTime)
        val scheduled = reminderScheduler.scheduledHabits.single()
        assertEquals(created.id, scheduled.id)
        assertEquals(reminderTime, scheduled.reminderTime)

        collectJob.cancel()
    }

    @Test
    fun archiveAndUnarchiveHabit_cancelsAndReschedulesReminder() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }
        val reminderTime = LocalTime.of(20, 0)

        val habitWithReminderId = repository.createHabit(
            Habit(
                name = "Evening Journal",
                scheduledDays = DayOfWeek.entries.toSet(),
                reminderTime = reminderTime,
                createdAt = today
            )
        )
        val habitWithoutReminderId = repository.createHabit(
            Habit(
                name = "No Reminder Habit",
                scheduledDays = DayOfWeek.entries.toSet(),
                reminderTime = null,
                createdAt = today
            )
        )
        advanceUntilIdle()

        viewModel.archiveHabit(habitWithReminderId)
        viewModel.archiveHabit(habitWithoutReminderId)
        advanceUntilIdle()

        assertEquals(
            listOf(habitWithReminderId, habitWithoutReminderId),
            reminderScheduler.cancelledHabitIds
        )
        assertTrue(reminderScheduler.scheduledHabits.isEmpty())

        viewModel.unarchiveHabit(habitWithReminderId)
        viewModel.unarchiveHabit(habitWithoutReminderId)
        advanceUntilIdle()

        val rescheduled = reminderScheduler.scheduledHabits.single()
        assertEquals(habitWithReminderId, rescheduled.id)
        assertEquals(reminderTime, rescheduled.reminderTime)

        collectJob.cancel()
    }

    @Test
    fun deleteHabit_cancelsReminder() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Take Vitamins",
                scheduledDays = DayOfWeek.entries.toSet(),
                reminderTime = LocalTime.of(9, 15),
                createdAt = today
            )
        )
        advanceUntilIdle()

        viewModel.deleteHabit(habitId)
        advanceUntilIdle()

        assertEquals(listOf(habitId), reminderScheduler.cancelledHabitIds)

        collectJob.cancel()
    }

    @Test
    fun reorderScheduledHabits_persistsNewOrderInScheduledToday() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val firstId = repository.createHabit(
            Habit(
                name = "First",
                scheduledDays = setOf(DayOfWeek.THURSDAY),
                sortOrder = 0,
                createdAt = today
            )
        )
        val secondId = repository.createHabit(
            Habit(
                name = "Second",
                scheduledDays = setOf(DayOfWeek.THURSDAY),
                sortOrder = 1,
                createdAt = today
            )
        )
        val thirdId = repository.createHabit(
            Habit(
                name = "Third",
                scheduledDays = setOf(DayOfWeek.THURSDAY),
                sortOrder = 2,
                createdAt = today
            )
        )
        advanceUntilIdle()

        assertEquals(
            listOf(firstId, secondId, thirdId),
            viewModel.uiState.value.scheduledToday.map { it.habit.id }
        )

        viewModel.reorderScheduledHabits(listOf(thirdId, firstId, secondId))
        advanceUntilIdle()

        assertEquals(
            listOf(thirdId, firstId, secondId),
            viewModel.uiState.value.scheduledToday.map { it.habit.id }
        )

        collectJob.cancel()
    }

    @Test
    fun saveHabit_withCustomIconName_persistsOnCreate() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        viewModel.saveHabit(
            existingHabit = null,
            name = "Gym Workout",
            description = "Upper body",
            colorHex = 0xFF336699,
            scheduledDays = setOf(DayOfWeek.THURSDAY),
            iconName = "fitness_center"
        )
        advanceUntilIdle()

        val created = viewModel.uiState.value.scheduledToday.single().habit
        assertEquals("fitness_center", created.iconName)

        collectJob.cancel()
    }

    @Test
    fun adjustHabitProgress_incrementsMeasurableHabitAndCompletesAtTarget() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Drink Water",
                type = HabitType.MEASURABLE,
                targetValue = 2.0,
                unit = "liters",
                scheduledDays = DayOfWeek.entries.toSet(),
                createdAt = today
            )
        )
        advanceUntilIdle()

        var item = viewModel.uiState.value.scheduledToday.single()
        assertEquals(habitId, item.habit.id)
        assertEquals(0.0, item.completedValueToday, 0.0001)
        assertFalse(item.isCompletedToday)
        assertEquals(0, viewModel.uiState.value.completedCount)

        viewModel.adjustHabitProgress(item.habit, 1.0)
        advanceUntilIdle()

        item = viewModel.uiState.value.scheduledToday.single()
        assertEquals(1.0, item.completedValueToday, 0.0001)
        assertFalse(item.isCompletedToday)
        assertEquals(0, viewModel.uiState.value.completedCount)

        viewModel.adjustHabitProgress(item.habit, 1.0)
        advanceUntilIdle()

        item = viewModel.uiState.value.scheduledToday.single()
        assertEquals(2.0, item.completedValueToday, 0.0001)
        assertTrue(item.isCompletedToday)
        assertEquals(1, viewModel.uiState.value.completedCount)

        collectJob.cancel()
    }

    @Test
    fun flexibleWeeklyHabit_computesWeeklyCompletedCountAndWeeklyCurrentStreak() = runTest {
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        val habitId = repository.createHabit(
            Habit(
                name = "Workout",
                scheduledDays = DayOfWeek.entries.toSet(),
                weeklyTarget = 3,
                createdAt = today.minusDays(21)
            )
        )

        // Previous week (Mon 2026-12-14 .. Sun 2026-12-20): 3 completions (meets target)
        repository.toggleHabitCompletion(habitId, LocalDate.of(2026, 12, 14))
        repository.toggleHabitCompletion(habitId, LocalDate.of(2026, 12, 16))
        repository.toggleHabitCompletion(habitId, LocalDate.of(2026, 12, 18))

        // Current week (Mon 2026-12-21 .. today Thu 2026-12-24): 2 completions so far (grace period)
        repository.toggleHabitCompletion(habitId, LocalDate.of(2026, 12, 21))
        repository.toggleHabitCompletion(habitId, LocalDate.of(2026, 12, 23))
        advanceUntilIdle()

        var item = viewModel.uiState.value.scheduledToday.single()
        assertEquals(2, item.weeklyCompletedCount)
        assertEquals(1, item.currentStreak)

        // Completing today (3rd completion this week) meets current week target -> streak becomes 2
        viewModel.toggleHabit(habitId)
        advanceUntilIdle()

        item = viewModel.uiState.value.scheduledToday.single()
        assertEquals(3, item.weeklyCompletedCount)
        assertEquals(2, item.currentStreak)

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
