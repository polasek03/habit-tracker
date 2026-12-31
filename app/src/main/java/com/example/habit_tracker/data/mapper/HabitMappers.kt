package com.example.habit_tracker.data.mapper

import com.example.habit_tracker.data.local.entity.HabitEntity
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitSubtask
import com.example.habit_tracker.domain.model.HabitType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

fun encodeSubtasks(subtasks: List<HabitSubtask>): String {
    if (subtasks.isEmpty()) return ""
    val array = JSONArray()
    subtasks.forEach { subtask ->
        val obj = JSONObject().apply {
            put("title", subtask.title)
            put("colorHex", subtask.colorHex)
            put(
                "targetMinutesOfDay",
                subtask.targetTime?.let { it.hour * 60 + it.minute } ?: JSONObject.NULL
            )
        }
        array.put(obj)
    }
    return array.toString()
}

fun decodeSubtasks(json: String): List<HabitSubtask> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(json)
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title", "")
                val colorHex = obj.optLong("colorHex", 0xFF577399)
                val targetTime = if (obj.has("targetMinutesOfDay") && !obj.isNull("targetMinutesOfDay")) {
                    val minutes = obj.optInt("targetMinutesOfDay", -1)
                    if (minutes in 0..1439) LocalTime.of(minutes / 60, minutes % 60) else null
                } else {
                    null
                }
                add(
                    HabitSubtask(
                        title = title,
                        colorHex = colorHex,
                        targetTime = targetTime
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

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
    createdAt = LocalDate.ofEpochDay(createdAtEpochDay),
    subtasks = decodeSubtasks(subtasksJson)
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
    createdAtEpochDay = createdAt.toEpochDay(),
    subtasksJson = encodeSubtasks(subtasks)
)

fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
    id = id,
    habitId = habitId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    completedValue = completedValue,
    isCompleted = isCompleted,
    note = note,
    completedSubtaskMask = completedSubtaskMask,
    completedAtEpochMillis = completedAtEpochMillis
)

fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    id = id,
    habitId = habitId,
    dateEpochDay = date.toEpochDay(),
    completedValue = completedValue,
    isCompleted = isCompleted,
    note = note,
    completedSubtaskMask = completedSubtaskMask,
    completedAtEpochMillis = completedAtEpochMillis
)
