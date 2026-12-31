package com.example.habit_tracker.domain.model

enum class QuitDayState {
    CLEAN,
    RESISTED,
    SLIPPED;

    fun next(): QuitDayState = when (this) {
        CLEAN -> RESISTED
        RESISTED -> SLIPPED
        SLIPPED -> CLEAN
    }
}

fun HabitLog.toQuitDayState(): QuitDayState = when {
    completedValue >= 2.0 && isCompleted -> QuitDayState.RESISTED
    completedValue > 0.0 && !isCompleted -> QuitDayState.SLIPPED
    else -> QuitDayState.CLEAN
}
