package com.example.habit_tracker.data.mapper

import com.example.habit_tracker.data.local.entity.HabitEntity
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class HabitMappersTest {

    @Test
    fun `Habit round-trips through HabitEntity preserving all fields with non-null reminderTime`() {
        val scheduled = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val original = Habit(
            id = 42L,
            name = "Read Book",
            description = "Read 20 pages before bed",
            type = HabitType.YES_NO,
            targetValue = 20.0,
            unit = "pages",
            colorHex = 0xFF1F6FEB,
            iconName = "menu_book",
            scheduledDays = scheduled,
            reminderTime = LocalTime.of(8, 30),
            isArchived = true,
            sortOrder = 3,
            createdAt = LocalDate.of(2025, 1, 15)
        )

        val entity = original.toEntity()
        val roundTripped = entity.toDomain()

        assertEquals(ScheduleUtils.daysToBitmask(scheduled), entity.scheduledDaysMask)
        assertEquals(8 * 60 + 30, entity.reminderMinutesOfDay)
        assertEquals(original, roundTripped)
    }

    @Test
    fun `Habit round-trips through HabitEntity preserving null reminderTime`() {
        val original = Habit(
            id = 7L,
            name = "Meditate",
            description = "10 minutes of mindfulness",
            type = HabitType.YES_NO,
            targetValue = 1.0,
            unit = "",
            colorHex = 0xFF2EA043,
            iconName = "self_improvement",
            scheduledDays = DayOfWeek.entries.toSet(),
            reminderTime = null,
            isArchived = false,
            sortOrder = 0,
            createdAt = LocalDate.of(2025, 2, 1)
        )

        val entity = original.toEntity()
        val roundTripped = entity.toDomain()

        assertNull(entity.reminderMinutesOfDay)
        assertEquals(original, roundTripped)
    }

    @Test
    fun `HabitEntity with unknown type safely falls back to YES_NO`() {
        val entity = HabitEntity(
            id = 1L,
            name = "Drink Water",
            description = "",
            type = "UNKNOWN_FUTURE_TYPE",
            targetValue = 2.0,
            unit = "liters",
            colorHex = 0xFF2EA043,
            iconName = "water_drop",
            scheduledDaysMask = 0b1111111,
            reminderMinutesOfDay = null,
            isArchived = false,
            sortOrder = 0,
            createdAtEpochDay = LocalDate.of(2025, 1, 1).toEpochDay()
        )

        val domain = entity.toDomain()

        assertEquals(HabitType.YES_NO, domain.type)
    }

    @Test
    fun `HabitLog round-trips through HabitLogEntity preserving all fields`() {
        val original = HabitLog(
            id = 99L,
            habitId = 42L,
            date = LocalDate.of(2025, 3, 10),
            completedValue = 25.5,
            isCompleted = true,
            completedAtEpochMillis = 1741593600000L
        )

        val entity: HabitLogEntity = original.toEntity()
        val roundTripped = entity.toDomain()

        assertEquals(original.date.toEpochDay(), entity.dateEpochDay)
        assertEquals(original, roundTripped)
    }
}
