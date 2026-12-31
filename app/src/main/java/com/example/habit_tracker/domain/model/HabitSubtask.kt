package com.example.habit_tracker.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalTime

@Immutable
data class HabitSubtask(
    val title: String,
    val colorHex: Long,
    val targetTime: LocalTime? = null
)
