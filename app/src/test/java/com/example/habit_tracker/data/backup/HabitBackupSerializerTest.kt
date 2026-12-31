package com.example.habit_tracker.data.backup

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitSubtask
import com.example.habit_tracker.domain.model.HabitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class HabitBackupSerializerTest {

    @Test
    fun `toJson and fromJson round-trip preserves all habit and log fields`() {
        val habitWithReminder = Habit(
            id = 42L,
            name = "Read Book",
            description = "Read 20 pages before bed",
            type = HabitType.YES_NO,
            targetValue = 20.0,
            unit = "pages",
            colorHex = 0xFF1F6FEB,
            iconName = "menu_book",
            scheduledDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            reminderTime = LocalTime.of(21, 30),
            isArchived = true,
            sortOrder = 3,
            createdAt = LocalDate.of(2025, 1, 15)
        )
        val habitWithoutReminder = Habit(
            id = 7L,
            name = "Meditate",
            description = "10 minutes of mindfulness",
            type = HabitType.YES_NO,
            targetValue = 1.0,
            unit = "session",
            colorHex = 0xFF2EA043,
            iconName = "self_improvement",
            scheduledDays = DayOfWeek.entries.toSet(),
            reminderTime = null,
            isArchived = false,
            sortOrder = 1,
            createdAt = LocalDate.of(2025, 2, 1)
        )
        val log = HabitLog(
            id = 99L,
            habitId = 42L,
            date = LocalDate.of(2025, 3, 10),
            completedValue = 25.5,
            isCompleted = true,
            completedAtEpochMillis = 1741593600000L
        )
        val incompleteLog = HabitLog(
            id = 100L,
            habitId = 7L,
            date = LocalDate.of(2025, 3, 11),
            completedValue = 0.0,
            isCompleted = false,
            completedAtEpochMillis = 1741680000000L
        )

        val json = HabitBackupSerializer.toJson(
            habits = listOf(habitWithReminder, habitWithoutReminder),
            logs = listOf(log, incompleteLog),
            exportedAt = "2025-03-12"
        )
        val payload = HabitBackupSerializer.fromJson(json)

        assertEquals(listOf(habitWithReminder, habitWithoutReminder), payload.habits)
        assertEquals(LocalTime.of(21, 30), payload.habits[0].reminderTime)
        assertNull(payload.habits[1].reminderTime)

        assertEquals(2, payload.logs.size)
        assertEquals(log.copy(id = 0L), payload.logs[0])
        assertEquals(incompleteLog.copy(id = 0L), payload.logs[1])
    }

    @Test
    fun `toJson and fromJson round-trip preserves empty habits and logs`() {
        val json = HabitBackupSerializer.toJson(
            habits = emptyList(),
            logs = emptyList(),
            exportedAt = "2025-03-12"
        )
        val payload = HabitBackupSerializer.fromJson(json)

        assertTrue(payload.habits.isEmpty())
        assertTrue(payload.logs.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson throws IllegalArgumentException on malformed JSON`() {
        HabitBackupSerializer.fromJson("{not valid json")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson throws IllegalArgumentException on unsupported version`() {
        val json = """
            {
              "version": 99,
              "exportedAt": "2025-03-12",
              "habits": [],
              "logs": []
            }
        """.trimIndent()

        HabitBackupSerializer.fromJson(json)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson throws IllegalArgumentException when habits array is missing`() {
        val json = """
            {
              "version": 1,
              "exportedAt": "2025-03-12",
              "logs": []
            }
        """.trimIndent()

        HabitBackupSerializer.fromJson(json)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson throws IllegalArgumentException when logs array is missing`() {
        val json = """
            {
              "version": 1,
              "exportedAt": "2025-03-12",
              "habits": []
            }
        """.trimIndent()

        HabitBackupSerializer.fromJson(json)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fromJson throws IllegalArgumentException when habit name is missing`() {
        val json = """
            {
              "version": 1,
              "exportedAt": "2025-03-12",
              "habits": [
                {
                  "id": 1,
                  "description": "No name provided"
                }
              ],
              "logs": []
            }
        """.trimIndent()

        HabitBackupSerializer.fromJson(json)
    }

    @Test
    fun `toJson and fromJson round-trip preserves measurable fields weeklyTarget and log note`() {
        val measurableHabit = Habit(
            id = 12L,
            name = "Drink Water",
            description = "Hydrate daily",
            type = HabitType.MEASURABLE,
            targetValue = 8.0,
            unit = "glasses",
            weeklyTarget = 5,
            colorHex = 0xFF0288D1,
            iconName = "water_drop",
            scheduledDays = DayOfWeek.entries.toSet(),
            reminderTime = null,
            isArchived = false,
            sortOrder = 0,
            createdAt = LocalDate.of(2026, 12, 1)
        )
        val log = HabitLog(
            id = 55L,
            habitId = 12L,
            date = LocalDate.of(2026, 12, 24),
            completedValue = 6.0,
            isCompleted = false,
            note = "Need two more glasses tonight",
            completedAtEpochMillis = 1766534400000L
        )

        val json = HabitBackupSerializer.toJson(
            habits = listOf(measurableHabit),
            logs = listOf(log),
            exportedAt = "2026-12-24"
        )
        val payload = HabitBackupSerializer.fromJson(json)

        assertEquals(measurableHabit, payload.habits.single())
        assertEquals(HabitType.MEASURABLE, payload.habits.single().type)
        assertEquals(8.0, payload.habits.single().targetValue, 0.0001)
        assertEquals("glasses", payload.habits.single().unit)
        assertEquals(5, payload.habits.single().weeklyTarget)
        assertEquals(log.copy(id = 0L), payload.logs.single())
        assertEquals("Need two more glasses tonight", payload.logs.single().note)
    }

    @Test
    fun `fromJson imports v1 backup without weeklyTarget or note using defaults`() {
        val createdDay = LocalDate.of(2025, 1, 10).toEpochDay()
        val logDay = LocalDate.of(2025, 1, 12).toEpochDay()
        val json = """
            {
              "version": 1,
              "exportedAt": "2025-01-12",
              "habits": [
                {
                  "id": 1,
                  "name": "Stretch",
                  "description": "Morning stretch",
                  "type": "YES_NO",
                  "targetValue": 1.0,
                  "unit": "",
                  "colorHex": 4283921305,
                  "iconName": "check_circle",
                  "scheduledDaysMask": 127,
                  "reminderMinutesOfDay": null,
                  "isArchived": false,
                  "sortOrder": 0,
                  "createdAtEpochDay": $createdDay
                }
              ],
              "logs": [
                {
                  "habitId": 1,
                  "dateEpochDay": $logDay,
                  "completedValue": 1.0,
                  "isCompleted": true,
                  "completedAtEpochMillis": 1736640000000
                }
              ]
            }
        """.trimIndent()

        val payload = HabitBackupSerializer.fromJson(json)

        assertEquals(1, payload.habits.size)
        assertNull(payload.habits.single().weeklyTarget)
        assertEquals(1, payload.logs.size)
        assertEquals("", payload.logs.single().note)
    }

    @Test
    fun `toJson and fromJson round-trip preserves multitask subtasks completedSubtaskMask and quit habit`() {
        val subtasks = listOf(
            HabitSubtask(
                title = "Brush teeth",
                colorHex = 0xFF4CAF50,
                targetTime = LocalTime.of(7, 30)
            ),
            HabitSubtask(
                title = "Floss",
                colorHex = 0xFF2196F3,
                targetTime = null
            )
        )
        val multitaskHabit = Habit(
            id = 21L,
            name = "Morning Routine",
            description = "Start the day right",
            type = HabitType.MULTITASK,
            targetValue = 2.0,
            unit = "",
            weeklyTarget = null,
            colorHex = 0xFF4CAF50,
            iconName = "checklist",
            scheduledDays = DayOfWeek.entries.toSet(),
            reminderTime = LocalTime.of(7, 0),
            isArchived = false,
            sortOrder = 0,
            createdAt = LocalDate.of(2026, 12, 1),
            subtasks = subtasks
        )
        val quitHabit = Habit(
            id = 22L,
            name = "No Soda",
            description = "Avoid sugary drinks",
            type = HabitType.QUIT,
            targetValue = 1.0,
            unit = "",
            weeklyTarget = null,
            colorHex = 0xFFE53935,
            iconName = "block",
            scheduledDays = DayOfWeek.entries.toSet(),
            reminderTime = null,
            isArchived = false,
            sortOrder = 1,
            createdAt = LocalDate.of(2026, 12, 5)
        )
        val multitaskLog = HabitLog(
            id = 70L,
            habitId = 21L,
            date = LocalDate.of(2026, 12, 24),
            completedValue = 1.0,
            isCompleted = false,
            note = "Did first subtask",
            completedSubtaskMask = 0b01,
            completedAtEpochMillis = 1766534400000L
        )
        val quitLog = HabitLog(
            id = 71L,
            habitId = 22L,
            date = LocalDate.of(2026, 12, 24),
            completedValue = 1.0,
            isCompleted = true,
            note = "Slipped at lunch",
            completedSubtaskMask = 0,
            completedAtEpochMillis = 1766550000000L
        )

        val json = HabitBackupSerializer.toJson(
            habits = listOf(multitaskHabit, quitHabit),
            logs = listOf(multitaskLog, quitLog),
            exportedAt = "2026-12-24"
        )
        val payload = HabitBackupSerializer.fromJson(json)

        assertEquals(listOf(multitaskHabit, quitHabit), payload.habits)
        assertEquals(HabitType.MULTITASK, payload.habits[0].type)
        assertEquals(subtasks, payload.habits[0].subtasks)
        assertEquals(LocalTime.of(7, 30), payload.habits[0].subtasks[0].targetTime)
        assertNull(payload.habits[0].subtasks[1].targetTime)
        assertEquals(HabitType.QUIT, payload.habits[1].type)

        assertEquals(listOf(multitaskLog.copy(id = 0L), quitLog.copy(id = 0L)), payload.logs)
        assertEquals(0b01, payload.logs[0].completedSubtaskMask)
        assertEquals(0, payload.logs[1].completedSubtaskMask)
    }

    @Test
    fun `fromJson imports v2 backup without subtasksJson or completedSubtaskMask using defaults`() {
        val createdDay = LocalDate.of(2026, 12, 1).toEpochDay()
        val logDay = LocalDate.of(2026, 12, 10).toEpochDay()
        val json = """
            {
              "version": 1,
              "exportedAt": "2026-12-10",
              "habits": [
                {
                  "id": 5,
                  "name": "Drink Water",
                  "description": "Stay hydrated",
                  "type": "MEASURABLE",
                  "targetValue": 8.0,
                  "unit": "glasses",
                  "weeklyTarget": 5,
                  "colorHex": 4278356177,
                  "iconName": "water_drop",
                  "scheduledDaysMask": 127,
                  "reminderMinutesOfDay": null,
                  "isArchived": false,
                  "sortOrder": 0,
                  "createdAtEpochDay": $createdDay
                }
              ],
              "logs": [
                {
                  "habitId": 5,
                  "dateEpochDay": $logDay,
                  "completedValue": 6.0,
                  "isCompleted": false,
                  "note": "Almost there",
                  "completedAtEpochMillis": 1765324800000
                }
              ]
            }
        """.trimIndent()

        val payload = HabitBackupSerializer.fromJson(json)

        assertEquals(1, payload.habits.size)
        assertTrue(payload.habits.single().subtasks.isEmpty())
        assertEquals(1, payload.logs.size)
        assertEquals(0, payload.logs.single().completedSubtaskMask)
    }
}
