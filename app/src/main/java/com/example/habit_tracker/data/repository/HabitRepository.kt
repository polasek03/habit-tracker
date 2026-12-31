package com.example.habit_tracker.data.repository

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.QuitDayState
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeActiveHabits(): Flow<List<Habit>>
    fun observeArchivedHabits(): Flow<List<Habit>>
    fun observeHabitById(id: Long): Flow<Habit?>
    fun observeLogsForDate(date: LocalDate): Flow<List<HabitLog>>
    fun observeLogsInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>>
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLog>>
    suspend fun getActiveHabitsOnce(): List<Habit>
    suspend fun getAllHabitsOnce(): List<Habit>
    suspend fun getLogsForDateOnce(date: LocalDate): List<HabitLog>
    suspend fun getAllLogsOnce(): List<HabitLog>
    suspend fun createHabit(habit: Habit): Long
    suspend fun updateHabit(habit: Habit)
    suspend fun setHabitArchived(id: Long, archived: Boolean)
    suspend fun updateHabitOrders(orderedIds: List<Long>)
    suspend fun deleteHabit(id: Long)
    suspend fun toggleHabitCompletion(habitId: Long, date: LocalDate): Boolean
    suspend fun setHabitProgress(habitId: Long, date: LocalDate, value: Double, targetValue: Double)
    suspend fun adjustHabitProgress(habitId: Long, date: LocalDate, delta: Double, targetValue: Double)
    suspend fun toggleHabitSubtask(habitId: Long, date: LocalDate, subtaskIndex: Int, totalSubtasks: Int)
    suspend fun setHabitSubtaskMask(habitId: Long, date: LocalDate, mask: Int, totalSubtasks: Int)
    suspend fun toggleQuitSlip(habitId: Long, date: LocalDate): Boolean
    suspend fun setQuitDayState(habitId: Long, date: LocalDate, state: QuitDayState)
    suspend fun cycleQuitDayState(habitId: Long, date: LocalDate): QuitDayState
    suspend fun saveHabitNote(habitId: Long, date: LocalDate, note: String)
    suspend fun insertLogDirect(log: HabitLog)
}
