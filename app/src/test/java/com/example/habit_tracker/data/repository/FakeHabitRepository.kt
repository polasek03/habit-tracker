package com.example.habit_tracker.data.repository

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.toQuitDayState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class FakeHabitRepository : HabitRepository {

    private val habitsFlow = MutableStateFlow<List<Habit>>(emptyList())
    private val logsFlow = MutableStateFlow<List<HabitLog>>(emptyList())

    private var nextHabitId = 1L
    private var nextLogId = 1L

    private val habitComparator = compareBy<Habit>({ it.sortOrder }, { it.id })

    override fun observeActiveHabits(): Flow<List<Habit>> =
        habitsFlow.map { habits ->
            habits.filterNot { it.isArchived }.sortedWith(habitComparator)
        }

    override fun observeArchivedHabits(): Flow<List<Habit>> =
        habitsFlow.map { habits ->
            habits.filter { it.isArchived }.sortedWith(habitComparator)
        }

    override fun observeHabitById(id: Long): Flow<Habit?> =
        habitsFlow.map { habits -> habits.find { it.id == id } }

    override fun observeLogsForDate(date: LocalDate): Flow<List<HabitLog>> =
        logsFlow.map { logs -> logs.filter { it.date == date } }

    override fun observeLogsInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>> =
        logsFlow.map { logs ->
            logs.filter { it.date in startDate..endDate }
        }

    override fun observeLogsForHabit(habitId: Long): Flow<List<HabitLog>> =
        logsFlow.map { logs -> logs.filter { it.habitId == habitId } }

    override suspend fun getActiveHabitsOnce(): List<Habit> =
        habitsFlow.value.filterNot { it.isArchived }.sortedWith(habitComparator)

    override suspend fun getAllHabitsOnce(): List<Habit> =
        habitsFlow.value.sortedWith(habitComparator)

    override suspend fun getLogsForDateOnce(date: LocalDate): List<HabitLog> =
        logsFlow.value.filter { it.date == date }

    override suspend fun getAllLogsOnce(): List<HabitLog> =
        logsFlow.value.sortedBy { it.date }

    override suspend fun createHabit(habit: Habit): Long {
        val id = nextHabitId++
        val saved = habit.copy(id = id)
        habitsFlow.update { it + saved }
        return id
    }

    override suspend fun updateHabit(habit: Habit) {
        habitsFlow.update { habits ->
            habits.map { existing -> if (existing.id == habit.id) habit else existing }
        }
    }

    override suspend fun setHabitArchived(id: Long, archived: Boolean) {
        habitsFlow.update { habits ->
            habits.map { existing ->
                if (existing.id == id) existing.copy(isArchived = archived) else existing
            }
        }
    }

    override suspend fun updateHabitOrders(orderedIds: List<Long>) {
        val orderById = orderedIds.withIndex().associate { (index, id) -> id to index }
        habitsFlow.update { habits ->
            habits.map { existing ->
                val newOrder = orderById[existing.id]
                if (newOrder != null) existing.copy(sortOrder = newOrder) else existing
            }
        }
    }

    override suspend fun deleteHabit(id: Long) {
        habitsFlow.update { habits -> habits.filterNot { it.id == id } }
        logsFlow.update { logs -> logs.filterNot { it.habitId == id } }
    }

    override suspend fun toggleHabitCompletion(habitId: Long, date: LocalDate): Boolean {
        val existingLog = logsFlow.value.find { it.habitId == habitId && it.date == date }
        return if (existingLog != null) {
            logsFlow.update { logs -> logs.filterNot { it.id == existingLog.id } }
            false
        } else {
            val newLog = HabitLog(
                id = nextLogId++,
                habitId = habitId,
                date = date,
                completedValue = 1.0,
                isCompleted = true
            )
            logsFlow.update { it + newLog }
            true
        }
    }

    override suspend fun setHabitProgress(
        habitId: Long,
        date: LocalDate,
        value: Double,
        targetValue: Double
    ) {
        val clamped = value.coerceAtLeast(0.0)
        val existing = logsFlow.value.find { it.habitId == habitId && it.date == date }
        if (clamped <= 0.0 && existing?.note.isNullOrBlank()) {
            if (existing != null) {
                logsFlow.update { logs -> logs.filterNot { it.id == existing.id } }
            }
        } else {
            val updated = HabitLog(
                id = existing?.id ?: nextLogId++,
                habitId = habitId,
                date = date,
                completedValue = clamped,
                isCompleted = clamped >= targetValue.coerceAtLeast(0.0001),
                note = existing?.note ?: "",
                completedAtEpochMillis = System.currentTimeMillis()
            )
            logsFlow.update { logs ->
                logs.filterNot { it.habitId == habitId && it.date == date } + updated
            }
        }
    }

    override suspend fun adjustHabitProgress(
        habitId: Long,
        date: LocalDate,
        delta: Double,
        targetValue: Double
    ) {
        val current = logsFlow.value.find { it.habitId == habitId && it.date == date }
            ?.completedValue ?: 0.0
        setHabitProgress(habitId, date, (current + delta).coerceAtLeast(0.0), targetValue)
    }

    override suspend fun toggleHabitSubtask(
        habitId: Long,
        date: LocalDate,
        subtaskIndex: Int,
        totalSubtasks: Int
    ) {
        val currentMask = logsFlow.value.find { it.habitId == habitId && it.date == date }
            ?.completedSubtaskMask ?: 0
        setHabitSubtaskMask(habitId, date, currentMask xor (1 shl subtaskIndex), totalSubtasks)
    }

    override suspend fun setHabitSubtaskMask(
        habitId: Long,
        date: LocalDate,
        mask: Int,
        totalSubtasks: Int
    ) {
        val safeTotal = totalSubtasks.coerceAtLeast(0)
        val fullMask = (1 shl safeTotal) - 1
        val validMask = mask and fullMask
        val existing = logsFlow.value.find { it.habitId == habitId && it.date == date }
        if (validMask == 0 && existing?.note.isNullOrBlank()) {
            if (existing != null) {
                logsFlow.update { logs -> logs.filterNot { it.id == existing.id } }
            }
        } else {
            val updated = HabitLog(
                id = existing?.id ?: nextLogId++,
                habitId = habitId,
                date = date,
                completedValue = Integer.bitCount(validMask).toDouble(),
                isCompleted = safeTotal > 0 && validMask == fullMask,
                note = existing?.note ?: "",
                completedSubtaskMask = validMask,
                completedAtEpochMillis = System.currentTimeMillis()
            )
            logsFlow.update { logs ->
                logs.filterNot { it.habitId == habitId && it.date == date } + updated
            }
        }
    }

    override suspend fun toggleQuitSlip(habitId: Long, date: LocalDate): Boolean {
        val existing = logsFlow.value.find { it.habitId == habitId && it.date == date }
        return if (existing != null && existing.completedValue > 0.0 && !existing.isCompleted) {
            if (existing.note.isBlank()) {
                logsFlow.update { logs -> logs.filterNot { it.id == existing.id } }
            } else {
                val updated = existing.copy(completedValue = 0.0, isCompleted = false)
                logsFlow.update { logs ->
                    logs.filterNot { it.id == existing.id } + updated
                }
            }
            false
        } else {
            val updated = HabitLog(
                id = existing?.id ?: nextLogId++,
                habitId = habitId,
                date = date,
                completedValue = 1.0,
                isCompleted = false,
                note = existing?.note ?: "",
                completedAtEpochMillis = System.currentTimeMillis()
            )
            logsFlow.update { logs ->
                logs.filterNot { it.habitId == habitId && it.date == date } + updated
            }
            true
        }
    }

    override suspend fun setQuitDayState(habitId: Long, date: LocalDate, state: QuitDayState) {
        val existing = logsFlow.value.find { it.habitId == habitId && it.date == date }
        when (state) {
            QuitDayState.CLEAN -> {
                if (existing != null) {
                    if (existing.note.isBlank()) {
                        logsFlow.update { logs -> logs.filterNot { it.id == existing.id } }
                    } else {
                        val updated = existing.copy(completedValue = 0.0, isCompleted = false)
                        logsFlow.update { logs ->
                            logs.filterNot { it.id == existing.id } + updated
                        }
                    }
                }
            }
            QuitDayState.RESISTED -> {
                val updated = HabitLog(
                    id = existing?.id ?: nextLogId++,
                    habitId = habitId,
                    date = date,
                    completedValue = 2.0,
                    isCompleted = true,
                    note = existing?.note ?: "",
                    completedAtEpochMillis = System.currentTimeMillis()
                )
                logsFlow.update { logs ->
                    logs.filterNot { it.habitId == habitId && it.date == date } + updated
                }
            }
            QuitDayState.SLIPPED -> {
                val updated = HabitLog(
                    id = existing?.id ?: nextLogId++,
                    habitId = habitId,
                    date = date,
                    completedValue = 1.0,
                    isCompleted = false,
                    note = existing?.note ?: "",
                    completedAtEpochMillis = System.currentTimeMillis()
                )
                logsFlow.update { logs ->
                    logs.filterNot { it.habitId == habitId && it.date == date } + updated
                }
            }
        }
    }

    override suspend fun cycleQuitDayState(habitId: Long, date: LocalDate): QuitDayState {
        val existing = logsFlow.value.find { it.habitId == habitId && it.date == date }
        val current = existing?.toQuitDayState() ?: QuitDayState.CLEAN
        val next = current.next()
        setQuitDayState(habitId, date, next)
        return next
    }

    override suspend fun saveHabitNote(habitId: Long, date: LocalDate, note: String) {
        val trimmed = note.trim()
        val existing = logsFlow.value.find { it.habitId == habitId && it.date == date }
        if (existing != null) {
            if (trimmed.isEmpty() && !existing.isCompleted && existing.completedValue <= 0.0) {
                logsFlow.update { logs -> logs.filterNot { it.id == existing.id } }
            } else {
                val updated = existing.copy(note = trimmed)
                logsFlow.update { logs ->
                    logs.filterNot { it.id == existing.id } + updated
                }
            }
        } else if (trimmed.isNotEmpty()) {
            val newLog = HabitLog(
                id = nextLogId++,
                habitId = habitId,
                date = date,
                completedValue = 0.0,
                isCompleted = false,
                completedAtEpochMillis = System.currentTimeMillis(),
                note = trimmed
            )
            logsFlow.update { it + newLog }
        }
    }

    override suspend fun insertLogDirect(log: HabitLog) {
        val id = if (log.id == 0L) nextLogId++ else log.id
        val saved = log.copy(id = id)
        logsFlow.update { logs ->
            logs.filterNot { it.habitId == saved.habitId && it.date == saved.date } + saved
        }
    }
}
