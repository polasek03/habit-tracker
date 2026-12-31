package com.example.habit_tracker.domain.model

import androidx.compose.runtime.Immutable

enum class QuestPeriod {
    DAILY,
    WEEKLY,
    CHALLENGE
}

enum class QuestKind {
    PERFECT_DAY,
    DAILY_MOMENTUM,
    FULL_SWEEP,
    QUIT_STAY_STRONG,
    VOLUME_RUN,
    PERFECT_WEEK,
    NO_ZERO_DAYS,
    COMBO_WEEK,
    IRON_WILL,
    QUIET_MIND,
    STREAK_LADDER,
    CONSISTENCY_RUN,
    WEAKEST_LINK,
    CLEAN_MILESTONE
}

@Immutable
data class Quest(
    val id: String,
    val period: QuestPeriod,
    val kind: QuestKind,
    val habitId: Long?,
    val subtaskIndex: Int? = null,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val xpReward: Int,
    val isClaimed: Boolean = false,
    val periodKey: String
) {
    val isCompleted: Boolean get() = progress >= target
}

@Immutable
data class RankUnlock(
    val level: Int,
    val title: String,
    val grantsShield: Boolean = false
)

@Immutable
data class RankInfo(
    val level: Int,
    val rankTitle: String,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
    val nextUnlock: RankUnlock?
)

@Immutable
data class TrophyBadge(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val isUnlocked: Boolean
)

@Immutable
data class AutoClaimResult(
    val claimedCount: Int,
    val totalXpAwarded: Int,
    val message: String
)

@Immutable
data class LevelUpEvent(
    val oldLevel: Int,
    val newLevel: Int,
    val newRankTitle: String,
    val unlockedRewards: List<RankUnlock>
)

@Immutable
data class CompletedQuestEntry(
    val id: String,
    val title: String,
    val period: QuestPeriod,
    val xpReward: Int,
    val completedDate: String,
    val wasAutoClaimed: Boolean = false
)
