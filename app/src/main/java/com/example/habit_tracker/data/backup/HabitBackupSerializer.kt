package com.example.habit_tracker.data.backup

import com.example.habit_tracker.data.mapper.decodeSubtasks
import com.example.habit_tracker.data.mapper.encodeSubtasks
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class BackupPayload(
    val habits: List<Habit>,
    val logs: List<HabitLog>
)

data class BackupSummary(
    val habitsCount: Int,
    val logsCount: Int
)

object HabitBackupSerializer {

    private const val BACKUP_VERSION = 1

    fun toJson(
        habits: List<Habit>,
        logs: List<HabitLog>,
        exportedAt: String = LocalDate.now().toString()
    ): String {
        val habitsArray = JSONArray()
        habits.forEach { habit ->
            val obj = JSONObject().apply {
                put("id", habit.id)
                put("name", habit.name)
                put("description", habit.description)
                put("type", habit.type.name)
                put("targetValue", habit.targetValue)
                put("unit", habit.unit)
                put("weeklyTarget", habit.weeklyTarget ?: JSONObject.NULL)
                put("colorHex", habit.colorHex)
                put("iconName", habit.iconName)
                put("scheduledDaysMask", ScheduleUtils.daysToBitmask(habit.scheduledDays))
                put(
                    "reminderMinutesOfDay",
                    habit.reminderTime?.let { it.hour * 60 + it.minute } ?: JSONObject.NULL
                )
                put("isArchived", habit.isArchived)
                put("sortOrder", habit.sortOrder)
                put("createdAtEpochDay", habit.createdAt.toEpochDay())
                put("subtasksJson", encodeSubtasks(habit.subtasks))
            }
            habitsArray.put(obj)
        }

        val logsArray = JSONArray()
        logs.forEach { log ->
            val obj = JSONObject().apply {
                put("habitId", log.habitId)
                put("dateEpochDay", log.date.toEpochDay())
                put("completedValue", log.completedValue)
                put("isCompleted", log.isCompleted)
                put("note", log.note)
                put("completedSubtaskMask", log.completedSubtaskMask)
                put("completedAtEpochMillis", log.completedAtEpochMillis)
            }
            logsArray.put(obj)
        }

        val root = JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("exportedAt", exportedAt)
            put("habits", habitsArray)
            put("logs", logsArray)
        }
        return root.toString(2)
    }

    fun fromJson(json: String): BackupPayload {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Malformed backup JSON.", e)
        }

        val version = if (root.has("version") && !root.isNull("version")) {
            root.optInt("version", -1)
        } else {
            throw IllegalArgumentException("Missing backup version.")
        }
        if (version != BACKUP_VERSION) {
            throw IllegalArgumentException("Unsupported backup version: $version.")
        }

        val habitsArray = root.optJSONArray("habits")
            ?: throw IllegalArgumentException("Missing required 'habits' array.")
        val logsArray = root.optJSONArray("logs")
            ?: throw IllegalArgumentException("Missing required 'logs' array.")

        val habits = buildList(habitsArray.length()) {
            for (i in 0 until habitsArray.length()) {
                val obj = habitsArray.optJSONObject(i)
                    ?: throw IllegalArgumentException("Invalid habit entry at index $i.")
                if (!obj.has("name") || obj.isNull("name")) {
                    throw IllegalArgumentException("Habit at index $i is missing required 'name' field.")
                }
                val name = obj.optString("name")
                if (name.isBlank()) {
                    throw IllegalArgumentException("Habit at index $i has an empty 'name' field.")
                }

                val typeRaw = obj.optString("type", HabitType.YES_NO.name)
                val type = runCatching { HabitType.valueOf(typeRaw) }.getOrDefault(HabitType.YES_NO)

                val allDaysMask = ScheduleUtils.daysToBitmask(DayOfWeek.entries.toSet())
                val mask = obj.optInt("scheduledDaysMask", allDaysMask)
                val scheduledDays = ScheduleUtils.bitmaskToDays(mask)

                val reminderTime = if (obj.has("reminderMinutesOfDay") && !obj.isNull("reminderMinutesOfDay")) {
                    val minutes = obj.optInt("reminderMinutesOfDay", -1)
                    if (minutes in 0..1439) LocalTime.of(minutes / 60, minutes % 60) else null
                } else {
                    null
                }

                val createdAtEpochDay = obj.optLong("createdAtEpochDay", LocalDate.now().toEpochDay())

                add(
                    Habit(
                        id = obj.optLong("id", 0L),
                        name = name,
                        description = obj.optString("description", ""),
                        type = type,
                        targetValue = obj.optDouble("targetValue", 1.0),
                        unit = obj.optString("unit", ""),
                        weeklyTarget = if (obj.isNull("weeklyTarget")) null else obj.optInt("weeklyTarget").takeIf { it > 0 },
                        colorHex = obj.optLong("colorHex", 0xFF577399),
                        iconName = obj.optString("iconName", "check_circle"),
                        scheduledDays = scheduledDays,
                        reminderTime = reminderTime,
                        isArchived = obj.optBoolean("isArchived", false),
                        sortOrder = obj.optInt("sortOrder", 0),
                        createdAt = LocalDate.ofEpochDay(createdAtEpochDay),
                        subtasks = decodeSubtasks(obj.optString("subtasksJson", ""))
                    )
                )
            }
        }

        val logs = buildList(logsArray.length()) {
            for (i in 0 until logsArray.length()) {
                val obj = logsArray.optJSONObject(i)
                    ?: throw IllegalArgumentException("Invalid log entry at index $i.")
                if (!obj.has("habitId") || obj.isNull("habitId") || !obj.has("dateEpochDay") || obj.isNull("dateEpochDay")) {
                    throw IllegalArgumentException("Log at index $i is missing required fields.")
                }

                add(
                    HabitLog(
                        id = 0L,
                        habitId = obj.optLong("habitId"),
                        date = LocalDate.ofEpochDay(obj.optLong("dateEpochDay")),
                        completedValue = obj.optDouble("completedValue", 1.0),
                        isCompleted = obj.optBoolean("isCompleted", true),
                        note = obj.optString("note", ""),
                        completedSubtaskMask = obj.optInt("completedSubtaskMask", 0),
                        completedAtEpochMillis = obj.optLong(
                            "completedAtEpochMillis",
                            System.currentTimeMillis()
                        )
                    )
                )
            }
        }

        return BackupPayload(habits = habits, logs = logs)
    }
}
