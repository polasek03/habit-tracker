package com.example.habit_tracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String,
    val type: String,
    val targetValue: Double,
    val unit: String,
    val weeklyTarget: Int? = null,
    val colorHex: Long,
    val iconName: String,
    val scheduledDaysMask: Int,
    val reminderMinutesOfDay: Int?,
    val isArchived: Boolean,
    val sortOrder: Int,
    val createdAtEpochDay: Long,
    val subtasksJson: String = ""
)
