package com.example.habit_tracker

import android.app.Application
import com.example.habit_tracker.data.reminder.NotificationHelper
import com.example.habit_tracker.di.AppContainer

class HabitTrackerApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
        container = AppContainer(this)
    }
}
