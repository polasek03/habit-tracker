package com.example.habit_tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.habit_tracker.data.local.entity.HabitLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitLogDao {

    @Query("SELECT * FROM habit_logs WHERE dateEpochDay = :dateEpochDay")
    fun observeLogsForDate(dateEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateEpochDay ASC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getLogForHabitAndDate(habitId: Long, dateEpochDay: Long): HabitLogEntity?

    @Query("SELECT * FROM habit_logs WHERE dateEpochDay = :dateEpochDay")
    suspend fun getLogsForDateOnce(dateEpochDay: Long): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs ORDER BY dateEpochDay ASC")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteLog(habitId: Long, dateEpochDay: Long)
}
