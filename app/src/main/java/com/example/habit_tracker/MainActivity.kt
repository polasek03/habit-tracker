package com.example.habit_tracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habit_tracker.domain.model.UserPreferences
import com.example.habit_tracker.ui.HabitTrackerApp
import com.example.habit_tracker.ui.theme.HabittrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencesFlow = (application as HabitTrackerApplication)
            .container
            .userPreferencesRepository
            .preferencesFlow
        setContent {
            val prefs by preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            HabittrackerTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.useDynamicColor
            ) {
                HabitTrackerApp(
                    appContainer = (application as HabitTrackerApplication).container
                )
            }
        }
    }
}