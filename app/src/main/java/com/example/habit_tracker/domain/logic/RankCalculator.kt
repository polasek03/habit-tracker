package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.RankInfo
import com.example.habit_tracker.domain.model.RankUnlock

object RankCalculator {

    val unlocks: List<RankUnlock> = listOf(
        RankUnlock(level = 2, title = "Cyber Neon Theme"),
        RankUnlock(level = 3, title = "+1 Streak Shield", grantsShield = true),
        RankUnlock(level = 4, title = "Diamond Heatmap Cells"),
        RankUnlock(level = 5, title = "Sakura Theme"),
        RankUnlock(level = 6, title = "+1 Streak Shield", grantsShield = true),
        RankUnlock(level = 7, title = "Oceanic Theme"),
        RankUnlock(level = 8, title = "Monochrome Ink Theme"),
        RankUnlock(level = 10, title = "+1 Streak Shield", grantsShield = true)
    )

    fun xpRequiredForLevel(level: Int): Int {
        val safeLevel = level.coerceAtLeast(1)
        return 100 + (safeLevel - 1) * 50
    }

    fun titleForLevel(level: Int): String = when (level.coerceAtLeast(1)) {
        1 -> "Starter"
        2 -> "Apprentice"
        3 -> "Builder"
        4 -> "Consistent"
        5 -> "Focused"
        6 -> "Disciplined"
        7 -> "Resilient"
        8 -> "Master"
        else -> "Unstoppable"
    }

    fun calculateRank(totalXp: Int): RankInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        var level = 1
        var remaining = safeXp

        while (true) {
            val needed = xpRequiredForLevel(level)
            if (remaining < needed) {
                return RankInfo(
                    level = level,
                    rankTitle = titleForLevel(level),
                    totalXp = safeXp,
                    xpIntoLevel = remaining,
                    xpForNextLevel = needed,
                    nextUnlock = unlocks.firstOrNull { it.level > level }
                )
            }
            remaining -= needed
            level++
        }
    }

    fun shieldsGrantedBetween(oldLevel: Int, newLevel: Int): Int {
        if (newLevel <= oldLevel) return 0
        return unlocks.count { it.grantsShield && it.level in (oldLevel + 1)..newLevel }
    }

    fun unlocksBetween(oldLevel: Int, newLevel: Int): List<RankUnlock> =
        if (newLevel <= oldLevel) emptyList() else unlocks.filter { it.level in (oldLevel + 1)..newLevel }

    fun unlockForLevel(level: Int): RankUnlock? = unlocks.firstOrNull { it.level == level }

    fun totalXpToReachLevel(level: Int): Int =
        (1 until level.coerceAtLeast(1)).sumOf { lvl -> xpRequiredForLevel(lvl) }
}
