package com.example.habit_tracker.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class Habit(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val type: HabitType = HabitType.YES_NO,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val weeklyTarget: Int? = null,
    val colorHex: Long = 0xFF577399,
    val iconName: String = "check_circle",
    val scheduledDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val reminderTime: LocalTime? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: LocalDate = LocalDate.now(),
    val subtasks: List<HabitSubtask> = emptyList()
)
