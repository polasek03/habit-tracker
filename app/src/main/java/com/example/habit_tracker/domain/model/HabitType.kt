package com.example.habit_tracker.domain.model

/**
 * Defines how a habit is tracked.
 *
 * Currently only yes/no completion is supported. This enum leaves room for a
 * future `MEASURABLE` extension (e.g., pages read, liters of water).
 */
enum class HabitType {
    YES_NO,
    MEASURABLE,
    MULTITASK,
    QUIT
}
