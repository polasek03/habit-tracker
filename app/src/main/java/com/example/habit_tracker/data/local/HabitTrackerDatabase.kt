package com.example.habit_tracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.habit_tracker.data.local.dao.HabitDao
import com.example.habit_tracker.data.local.dao.HabitLogDao
import com.example.habit_tracker.data.local.entity.HabitEntity
import com.example.habit_tracker.data.local.entity.HabitLogEntity

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HabitTrackerDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    abstract fun habitLogDao(): HabitLogDao

    companion object {
        private const val DATABASE_NAME = "habit_tracker.db"

        @Volatile
        private var instance: HabitTrackerDatabase? = null

        fun getInstance(context: Context): HabitTrackerDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HabitTrackerDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}
