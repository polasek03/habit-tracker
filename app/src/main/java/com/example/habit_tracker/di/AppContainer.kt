package com.example.habit_tracker.di

import android.content.Context
import com.example.habit_tracker.data.local.HabitTrackerDatabase
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.reminder.AlarmManagerReminderScheduler
import com.example.habit_tracker.data.reminder.ReminderScheduler
import com.example.habit_tracker.data.repository.DefaultHabitRepository
import com.example.habit_tracker.data.repository.HabitRepository

class AppContainer(context: Context) {

    val database: HabitTrackerDatabase = HabitTrackerDatabase.getInstance(context)

    val habitRepository: HabitRepository = DefaultHabitRepository(
        habitDao = database.habitDao(),
        habitLogDao = database.habitLogDao()
    )

    val userPreferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)

    val reminderScheduler: ReminderScheduler = AlarmManagerReminderScheduler(context)
}
