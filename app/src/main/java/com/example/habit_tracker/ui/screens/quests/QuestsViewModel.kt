package com.example.habit_tracker.ui.screens.quests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.habit_tracker.data.preferences.GamificationRepository
import com.example.habit_tracker.data.preferences.UserPreferencesRepository
import com.example.habit_tracker.data.repository.HabitRepository
import com.example.habit_tracker.domain.logic.QuestEngine
import com.example.habit_tracker.domain.logic.RankCalculator
import com.example.habit_tracker.domain.logic.ScheduleUtils
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.LevelUpEvent
import com.example.habit_tracker.domain.model.Quest
import com.example.habit_tracker.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class QuestsViewModel(
    private val habitRepository: HabitRepository,
    private val gamificationRepository: GamificationRepository,
    preferencesFlow: Flow<UserPreferences>,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val today: LocalDate = todayProvider()
    private var lastSyncedKey: Pair<String, String>? = null

    val uiState: StateFlow<QuestsUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeLogsInRange(today.minusWeeks(53), today),
        gamificationRepository.recordFlow,
        preferencesFlow
    ) { activeHabits, logs, record, prefs ->
        val activeQuests = QuestEngine.generateActiveQuests(
            habits = activeHabits,
            logs = logs,
            today = today,
            weekStartDay = prefs.weekStartDay,
            claimedIds = record.claimedQuestIds
        )

        val dailyKey = today.toString()
        val weeklyKey = today.with(TemporalAdjusters.previousOrSame(prefs.weekStartDay)).toString()
        val syncKey = dailyKey to weeklyKey

        if (lastSyncedKey != syncKey && activeHabits.isNotEmpty()) {
            lastSyncedKey = syncKey
            viewModelScope.launch {
                gamificationRepository.syncAndAutoClaimIfNeeded(
                    activeQuests = activeQuests,
                    habits = activeHabits,
                    logs = logs,
                    today = today,
                    weekStartDay = prefs.weekStartDay
                )
            }
        }

        val rank = RankCalculator.calculateRank(record.totalXp)

        val yesterday = today.minusDays(1)
        val shieldCandidates = activeHabits
            .filter { habit ->
                (habit.type == HabitType.YES_NO || habit.type == HabitType.MEASURABLE) &&
                    habit.weeklyTarget == null &&
                    ScheduleUtils.isScheduledOn(habit, yesterday) &&
                    logs.none { it.habitId == habit.id && it.date == yesterday && it.isCompleted }
            }
            .map { habit -> ShieldCandidate(habit = habit, missedDate = yesterday) }

        val trophies = QuestEngine.evaluateTrophies(
            habits = activeHabits,
            logs = logs,
            questsCompletedCount = record.questsCompletedCount,
            today = today,
            weekStartDay = prefs.weekStartDay
        )

        val pendingLevelUp = if (record.pendingLevelUpTo > record.pendingLevelUpFrom && record.pendingLevelUpFrom > 0) {
            LevelUpEvent(
                oldLevel = record.pendingLevelUpFrom,
                newLevel = record.pendingLevelUpTo,
                newRankTitle = RankCalculator.titleForLevel(record.pendingLevelUpTo),
                unlockedRewards = RankCalculator.unlocksBetween(record.pendingLevelUpFrom, record.pendingLevelUpTo)
            )
        } else {
            null
        }

        QuestsUiState(
            rank = rank,
            streakShields = record.streakShields,
            maxShields = GamificationRepository.MAX_SHIELDS,
            activeQuests = activeQuests,
            trophies = trophies,
            shieldCandidates = shieldCandidates,
            pendingAutoClaimMessage = record.pendingAutoClaimMessage,
            questsCompletedCount = record.questsCompletedCount,
            weekStartDay = prefs.weekStartDay,
            pendingLevelUp = pendingLevelUp,
            completedQuestHistory = record.completedQuestHistory,
            isLoading = false
        )
    }
        .flowOn(computationDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = QuestsUiState()
        )

    fun claimQuest(quest: Quest) {
        viewModelScope.launch {
            gamificationRepository.claimQuest(
                questId = quest.id,
                xpReward = quest.xpReward,
                title = quest.title,
                period = quest.period,
                completedDate = today.toString()
            )
        }
    }

    fun dismissLevelUp() {
        viewModelScope.launch {
            gamificationRepository.dismissLevelUpEvent()
        }
    }

    fun useStreakShield(candidate: ShieldCandidate) {
        viewModelScope.launch {
            if (gamificationRepository.consumeStreakShield()) {
                habitRepository.setHabitProgress(
                    habitId = candidate.habit.id,
                    date = candidate.missedDate,
                    value = candidate.habit.targetValue,
                    targetValue = candidate.habit.targetValue
                )
                habitRepository.saveHabitNote(
                    habitId = candidate.habit.id,
                    date = candidate.missedDate,
                    note = "Protected with Streak Shield"
                )
            }
        }
    }

    fun dismissAutoClaimBanner() {
        viewModelScope.launch {
            gamificationRepository.dismissAutoClaimMessage()
        }
    }

    companion object {
        fun factory(
            habitRepository: HabitRepository,
            gamificationRepository: GamificationRepository,
            userPreferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(QuestsViewModel::class.java)) {
                    return QuestsViewModel(
                        habitRepository = habitRepository,
                        gamificationRepository = gamificationRepository,
                        preferencesFlow = userPreferencesRepository.preferencesFlow
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
