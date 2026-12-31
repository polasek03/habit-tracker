package com.example.habit_tracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.habit_tracker.data.local.dao.HabitDao
import com.example.habit_tracker.data.local.dao.HabitLogDao
import com.example.habit_tracker.data.local.entity.HabitEntity
import com.example.habit_tracker.data.local.entity.HabitLogEntity

@Database(
    entities = [HabitEntity::class, HabitLogEntity::class],
    version = 3,
    exportSchema = false
)
abstract class HabitTrackerDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    abstract fun habitLogDao(): HabitLogDao

    companion object {
        private const val DATABASE_NAME = "habit_tracker.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN weeklyTarget INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN subtasksJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN completedSubtaskMask INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: HabitTrackerDatabase? = null

        fun getInstance(context: Context): HabitTrackerDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HabitTrackerDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
