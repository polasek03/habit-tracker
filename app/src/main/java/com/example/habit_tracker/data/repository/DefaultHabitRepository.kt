package com.example.habit_tracker.data.repository

import com.example.habit_tracker.data.local.dao.HabitDao
import com.example.habit_tracker.data.local.dao.HabitLogDao
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import com.example.habit_tracker.data.mapper.toDomain
import com.example.habit_tracker.data.mapper.toEntity
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.toQuitDayState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class DefaultHabitRepository(
    private val habitDao: HabitDao,
    private val habitLogDao: HabitLogDao,
    private val onDataChanged: suspend () -> Unit = {}
) : HabitRepository {

    override fun observeActiveHabits(): Flow<List<Habit>> =
        habitDao.observeActiveHabits().map { entities -> entities.map { it.toDomain() } }

    override fun observeArchivedHabits(): Flow<List<Habit>> =
        habitDao.observeArchivedHabits().map { entities -> entities.map { it.toDomain() } }

    override fun observeHabitById(id: Long): Flow<Habit?> =
        habitDao.observeHabitById(id).map { it?.toDomain() }

    override fun observeLogsForDate(date: LocalDate): Flow<List<HabitLog>> =
        habitLogDao.observeLogsForDate(date.toEpochDay())
            .map { entities -> entities.map { it.toDomain() } }

    override fun observeLogsInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>> =
        habitLogDao.observeLogsInRange(startDate.toEpochDay(), endDate.toEpochDay())
            .map { entities -> entities.map { it.toDomain() } }

    override fun observeLogsForHabit(habitId: Long): Flow<List<HabitLog>> =
        habitLogDao.observeLogsForHabit(habitId)
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun getActiveHabitsOnce(): List<Habit> =
        habitDao.getActiveHabitsOnce().map { it.toDomain() }

    override suspend fun getAllHabitsOnce(): List<Habit> =
        habitDao.getAllHabitsOnce().map { it.toDomain() }

    override suspend fun getLogsForDateOnce(date: LocalDate): List<HabitLog> =
        habitLogDao.getLogsForDateOnce(date.toEpochDay()).map { it.toDomain() }

    override suspend fun getAllLogsOnce(): List<HabitLog> =
        habitLogDao.getAllLogsOnce().map { it.toDomain() }

    override suspend fun createHabit(habit: Habit): Long {
        val id = habitDao.insertHabit(habit.toEntity())
        onDataChanged()
        return id
    }

    override suspend fun updateHabit(habit: Habit) {
        habitDao.updateHabit(habit.toEntity())
        onDataChanged()
    }

    override suspend fun setHabitArchived(id: Long, archived: Boolean) {
        habitDao.setArchived(id, archived)
        onDataChanged()
    }

    override suspend fun updateHabitOrders(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            habitDao.updateSortOrder(id, index)
        }
        onDataChanged()
    }

    override suspend fun deleteHabit(id: Long) {
        habitDao.deleteHabitById(id)
        onDataChanged()
    }

    override suspend fun toggleHabitCompletion(habitId: Long, date: LocalDate): Boolean {
        val epochDay = date.toEpochDay()
        val existing = habitLogDao.getLogForHabitAndDate(habitId, epochDay)
        val completed = if (existing != null && existing.isCompleted) {
            habitLogDao.deleteLog(habitId, epochDay)
            false
        } else {
            val log = HabitLogEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                dateEpochDay = epochDay,
                completedValue = 1.0,
                isCompleted = true,
                completedAtEpochMillis = System.currentTimeMillis()
            )
            habitLogDao.upsertLog(log)
            true
        }
        onDataChanged()
        return completed
    }

    override suspend fun setHabitProgress(
        habitId: Long,
        date: LocalDate,
        value: Double,
        targetValue: Double
    ) {
        val epochDay = date.toEpochDay()
        val clamped = value.coerceAtLeast(0.0)
        val existing = habitLogDao.getLogForHabitAndDate(habitId, epochDay)
        if (clamped <= 0.0 && existing?.note.isNullOrBlank()) {
            habitLogDao.deleteLog(habitId, epochDay)
        } else {
            val log = HabitLogEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                dateEpochDay = epochDay,
                completedValue = clamped,
                isCompleted = clamped >= targetValue.coerceAtLeast(0.0001),
                note = existing?.note ?: "",
                completedAtEpochMillis = System.currentTimeMillis()
            )
            habitLogDao.upsertLog(log)
        }
        onDataChanged()
    }

    override suspend fun adjustHabitProgress(
        habitId: Long,
        date: LocalDate,
        delta: Double,
        targetValue: Double
    ) {
        val current = habitLogDao.getLogForHabitAndDate(habitId, date.toEpochDay())
            ?.completedValue ?: 0.0
        setHabitProgress(habitId, date, (current + delta).coerceAtLeast(0.0), targetValue)
    }

    override suspend fun toggleHabitSubtask(
        habitId: Long,
        date: LocalDate,
        subtaskIndex: Int,
        totalSubtasks: Int
    ) {
        val currentMask = habitLogDao.getLogForHabitAndDate(habitId, date.toEpochDay())
            ?.completedSubtaskMask ?: 0
        setHabitSubtaskMask(habitId, date, currentMask xor (1 shl subtaskIndex), totalSubtasks)
    }

    override suspend fun setHabitSubtaskMask(
        habitId: Long,
        date: LocalDate,
        mask: Int,
        totalSubtasks: Int
    ) {
        val epochDay = date.toEpochDay()
        val safeTotal = totalSubtasks.coerceAtLeast(0)
        val fullMask = (1 shl safeTotal) - 1
        val validMask = mask and fullMask
        val existing = habitLogDao.getLogForHabitAndDate(habitId, epochDay)
        if (validMask == 0 && existing?.note.isNullOrBlank()) {
            habitLogDao.deleteLog(habitId, epochDay)
        } else {
            val log = HabitLogEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                dateEpochDay = epochDay,
                completedValue = Integer.bitCount(validMask).toDouble(),
                isCompleted = safeTotal > 0 && validMask == fullMask,
                note = existing?.note ?: "",
                completedSubtaskMask = validMask,
                completedAtEpochMillis = System.currentTimeMillis()
            )
            habitLogDao.upsertLog(log)
        }
        onDataChanged()
    }

    override suspend fun toggleQuitSlip(habitId: Long, date: LocalDate): Boolean {
        val epochDay = date.toEpochDay()
        val existing = habitLogDao.getLogForHabitAndDate(habitId, epochDay)
        val slipped = if (existing != null && existing.completedValue > 0.0 && !existing.isCompleted) {
            if (existing.note.isBlank()) {
                habitLogDao.deleteLog(habitId, epochDay)
            } else {
                habitLogDao.upsertLog(existing.copy(completedValue = 0.0, isCompleted = false))
            }
            false
        } else {
            val log = HabitLogEntity(
                id = existing?.id ?: 0,
                habitId = habitId,
                dateEpochDay = epochDay,
                completedValue = 1.0,
                isCompleted = false,
                note = existing?.note ?: "",
                completedAtEpochMillis = System.currentTimeMillis()
            )
            habitLogDao.upsertLog(log)
            true
        }
        onDataChanged()
        return slipped
    }

    override suspend fun setQuitDayState(habitId: Long, date: LocalDate, state: QuitDayState) {
        val epochDay = date.toEpochDay()
        val existing = habitLogDao.getLogForHabitAndDate(habitId, epochDay)
        when (state) {
            QuitDayState.CLEAN -> {
                if (existing != null) {
                    if (existing.note.isBlank()) {
                        habitLogDao.deleteLog(habitId, epochDay)
                    } else {
                        habitLogDao.upsertLog(existing.copy(completedValue = 0.0, isCompleted = false))
                    }
                }
            }
            QuitDayState.RESISTED -> {
                val log = HabitLogEntity(
                    id = existing?.id ?: 0,
                    habitId = habitId,
                    dateEpochDay = epochDay,
                    completedValue = 2.0,
                    isCompleted = true,
                    note = existing?.note ?: "",
                    completedAtEpochMillis = System.currentTimeMillis()
                )
                habitLogDao.upsertLog(log)
            }
            QuitDayState.SLIPPED -> {
                val log = HabitLogEntity(
                    id = existing?.id ?: 0,
                    habitId = habitId,
                    dateEpochDay = epochDay,
                    completedValue = 1.0,
                    isCompleted = false,
                    note = existing?.note ?: "",
                    completedAtEpochMillis = System.currentTimeMillis()
                )
                habitLogDao.upsertLog(log)
            }
        }
        onDataChanged()
    }

    override suspend fun cycleQuitDayState(habitId: Long, date: LocalDate): QuitDayState {
        val existing = habitLogDao.getLogForHabitAndDate(habitId, date.toEpochDay())
        val current = existing?.toDomain()?.toQuitDayState() ?: QuitDayState.CLEAN
        val next = current.next()
        setQuitDayState(habitId, date, next)
        return next
    }

    override suspend fun saveHabitNote(habitId: Long, date: LocalDate, note: String) {
        val trimmed = note.trim()
        val epochDay = date.toEpochDay()
        val existing = habitLogDao.getLogForHabitAndDate(habitId, epochDay)
        if (existing != null) {
            if (trimmed.isEmpty() && !existing.isCompleted && existing.completedValue <= 0.0) {
                habitLogDao.deleteLog(habitId, epochDay)
            } else {
                habitLogDao.upsertLog(existing.copy(note = trimmed))
            }
        } else if (trimmed.isNotEmpty()) {
            habitLogDao.upsertLog(
                HabitLogEntity(
                    habitId = habitId,
                    dateEpochDay = epochDay,
                    completedValue = 0.0,
                    isCompleted = false,
                    completedAtEpochMillis = System.currentTimeMillis(),
                    note = trimmed
                )
            )
        }
        onDataChanged()
    }

    override suspend fun insertLogDirect(log: HabitLog) {
        habitLogDao.upsertLog(log.toEntity())
        onDataChanged()
    }
}
