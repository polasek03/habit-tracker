package com.example.habit_tracker.ui.screens.quests

import androidx.compose.runtime.Immutable
import com.example.habit_tracker.data.preferences.GamificationRepository
import com.example.habit_tracker.domain.logic.RankCalculator
import com.example.habit_tracker.domain.model.CompletedQuestEntry
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.LevelUpEvent
import com.example.habit_tracker.domain.model.Quest
import com.example.habit_tracker.domain.model.RankInfo
import com.example.habit_tracker.domain.model.TrophyBadge
import java.time.DayOfWeek
import java.time.LocalDate

@Immutable
data class ShieldCandidate(
    val habit: Habit,
    val missedDate: LocalDate
)

@Immutable
data class QuestsUiState(
    val rank: RankInfo = RankCalculator.calculateRank(0),
    val streakShields: Int = 1,
    val maxShields: Int = GamificationRepository.MAX_SHIELDS,
    val activeQuests: List<Quest> = emptyList(),
    val trophies: List<TrophyBadge> = emptyList(),
    val shieldCandidates: List<ShieldCandidate> = emptyList(),
    val pendingAutoClaimMessage: String = "",
    val questsCompletedCount: Int = 0,
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val pendingLevelUp: LevelUpEvent? = null,
    val completedQuestHistory: List<CompletedQuestEntry> = emptyList(),
    val isLoading: Boolean = true
)
