package com.example.habit_tracker.data.mapper

import com.example.habit_tracker.data.local.entity.HabitEntity
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitType
import java.time.LocalDate
import java.time.LocalTime

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    description = description,
    type = runCatching { HabitType.valueOf(type) }.getOrDefault(HabitType.YES_NO),
    targetValue = targetValue,
    unit = unit,
    weeklyTarget = weeklyTarget,
    colorHex = colorHex,
    iconName = iconName,
    scheduledDays = ScheduleUtils.bitmaskToDays(scheduledDaysMask),
    reminderTime = reminderMinutesOfDay?.let { LocalTime.of(it / 60, it % 60) },
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAt = LocalDate.ofEpochDay(createdAtEpochDay)
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    description = description,
    type = type.name,
    targetValue = targetValue,
    unit = unit,
    weeklyTarget = weeklyTarget,
    colorHex = colorHex,
    iconName = iconName,
    scheduledDaysMask = ScheduleUtils.daysToBitmask(scheduledDays),
    reminderMinutesOfDay = reminderTime?.let { it.hour * 60 + it.minute },
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAtEpochDay = createdAt.toEpochDay()
)

fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
    id = id,
    habitId = habitId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    completedValue = completedValue,
    isCompleted = isCompleted,
    note = note,
    completedAtEpochMillis = completedAtEpochMillis
)

fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    id = id,
    habitId = habitId,
    dateEpochDay = date.toEpochDay(),
    completedValue = completedValue,
    isCompleted = isCompleted,
    note = note,
    completedAtEpochMillis = completedAtEpochMillis
)
