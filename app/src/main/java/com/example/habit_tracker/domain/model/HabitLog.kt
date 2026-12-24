package com.example.habit_tracker.domain.model

import java.time.LocalDate

data class HabitLog(
    val id: Long = 0,
    val habitId: Long,
    val date: LocalDate,
    val completedValue: Double = 1.0,
    val isCompleted: Boolean = true,
    val completedAtEpochMillis: Long = System.currentTimeMillis()
)
