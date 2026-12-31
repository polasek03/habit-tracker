package com.example.habit_tracker.domain.logic

import kotlin.math.abs

object QuestTextFormatter {

    private val COMMON_VERBS = setOf(
        "read",
        "run",
        "walk",
        "write",
        "drink",
        "meditate",
        "study",
        "code",
        "do",
        "practice",
        "stretch",
        "sleep",
        "eat",
        "learn",
        "cycle",
        "swim",
        "lift",
        "train",
        "journal",
        "clean"
    )

    fun formatVolumeGoal(
        habitName: String,
        totalAmount: Int,
        unit: String,
        timeframe: String = "this week"
    ): String {
        val trimmedName = habitName.trim()
        val trimmedUnit = unit.trim()
        val firstWord = trimmedName.substringBefore(' ').lowercase()
        val startsWithVerb = firstWord in COMMON_VERBS

        return if (trimmedUnit.isBlank()) {
            if (startsWithVerb) {
                "$trimmedName $totalAmount times $timeframe"
            } else {
                "Do $totalAmount ${trimmedName.lowercase()} $timeframe"
            }
        } else {
            if (startsWithVerb) {
                "$trimmedName $totalAmount $trimmedUnit $timeframe"
            } else {
                "$trimmedName: $totalAmount $trimmedUnit $timeframe"
            }
        }
    }

    fun formatNumber(value: Double): String {
        if (value == 0.0) return "0"
        val longVal = value.toLong()
        return if (value == longVal.toDouble() && abs(value) < 1e15) {
            longVal.toString()
        } else {
            value.toString().trimEnd('0').trimEnd('.')
        }
    }
}
