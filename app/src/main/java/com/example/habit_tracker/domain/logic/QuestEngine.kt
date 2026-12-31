package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.Quest
import com.example.habit_tracker.domain.model.QuestKind
import com.example.habit_tracker.domain.model.QuestPeriod
import com.example.habit_tracker.domain.model.QuitDayState
import com.example.habit_tracker.domain.model.TrophyBadge
import com.example.habit_tracker.domain.model.toQuitDayState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object QuestEngine {

    private val STREAK_MILESTONES = listOf(3, 5, 7, 14, 30)
    private val CLEAN_MILESTONES = listOf(3, 7, 14, 30)

    fun generateActiveQuests(
        habits: List<Habit>,
        logs: List<HabitLog>,
        today: LocalDate,
        weekStartDay: DayOfWeek,
        claimedIds: Set<String>
    ): List<Quest> {
        val activeHabits = habits.filter { !it.isArchived }
        if (activeHabits.isEmpty()) return emptyList()

        val weekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val dailyKey = today.toString()
        val weeklyKey = weekStart.toString()

        val quests = mutableListOf<Quest>()

        // 1. Daily Quest
        val dailyQuest = buildDailyQuest(activeHabits, today, dailyKey, claimedIds)
        quests.add(
            dailyQuest.copy(
                progress = evaluateQuestProgress(dailyQuest, activeHabits, logs, today, weekStartDay)
            )
        )

        // 2. Weekly Quest
        val weeklyQuest = buildWeeklyQuest(activeHabits, weekStart, weeklyKey, claimedIds)
        quests.add(
            weeklyQuest.copy(
                progress = evaluateQuestProgress(weeklyQuest, activeHabits, logs, today, weekStartDay)
            )
        )

        // 3. Challenge Quest
        val challengeQuest = buildChallengeQuest(activeHabits, logs, today, weekStart, weeklyKey, claimedIds)
        quests.add(
            challengeQuest.copy(
                progress = evaluateQuestProgress(challengeQuest, activeHabits, logs, today, weekStartDay)
            )
        )

        return quests
    }

    fun evaluateQuestProgress(
        quest: Quest,
        habits: List<Habit>,
        logs: List<HabitLog>,
        today: LocalDate,
        weekStartDay: DayOfWeek
    ): Int {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(weekStartDay))
        val weekEnd = weekStart.plusDays(6)
        val habitById = habits.associateBy { it.id }

        val rawProgress = when (quest.kind) {
            QuestKind.FULL_SWEEP -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                val log = logs.firstOrNull { it.habitId == habit.id && it.date == today } ?: return 0
                countCompletedSubtasks(habit, log)
            }

            QuestKind.PERFECT_DAY -> {
                val scheduledToday = habits.filter { ScheduleUtils.isScheduledOn(it, today) }
                if (scheduledToday.isEmpty()) return 0
                scheduledToday.count { habit -> isHabitDoneOn(habit, logs, today) }
            }

            QuestKind.DAILY_MOMENTUM -> {
                if (habits.any { habit -> isHabitDoneOn(habit, logs, today) }) 1 else 0
            }

            QuestKind.QUIT_STAY_STRONG -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                if (isQuitDayClean(habit, logs, today)) 1 else 0
            }

            QuestKind.VOLUME_RUN -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                logs.filter {
                    it.habitId == habit.id && !it.date.isBefore(weekStart) && !it.date.isAfter(weekEnd)
                }.sumOf { it.completedValue }.toInt()
            }

            QuestKind.IRON_WILL -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                logs.count {
                    it.habitId == habit.id &&
                        !it.date.isBefore(weekStart) &&
                        !it.date.isAfter(weekEnd) &&
                        it.toQuitDayState() == QuitDayState.RESISTED
                }
            }

            QuestKind.QUIET_MIND -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                var cleanDays = 0
                var day = weekStart
                val endDay = minOf(today, weekEnd)
                while (!day.isAfter(endDay)) {
                    if (!day.isBefore(habit.createdAt) && isQuitDayClean(habit, logs, day)) {
                        cleanDays++
                    }
                    day = day.plusDays(1)
                }
                cleanDays
            }

            QuestKind.COMBO_WEEK -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                logs.count {
                    it.habitId == habit.id &&
                        !it.date.isBefore(weekStart) &&
                        !it.date.isAfter(weekEnd) &&
                        isFullSweep(habit, it)
                }
            }

            QuestKind.PERFECT_WEEK -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                var completed = 0
                var day = weekStart
                while (!day.isAfter(weekEnd)) {
                    if (ScheduleUtils.isScheduledOn(habit, day) && isHabitDoneOn(habit, logs, day)) {
                        completed++
                    }
                    day = day.plusDays(1)
                }
                completed
            }

            QuestKind.NO_ZERO_DAYS -> {
                val activeDates = mutableSetOf<LocalDate>()
                var day = weekStart
                while (!day.isAfter(weekEnd)) {
                    if (habits.any { habit -> isHabitDoneOn(habit, logs, day) }) {
                        activeDates.add(day)
                    }
                    day = day.plusDays(1)
                }
                activeDates.size
            }

            QuestKind.STREAK_LADDER -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                val completedDates = completedDatesFor(habit, logs)
                StreakCalculator.calculateStreaks(habit, completedDates, today, weekStartDay).currentStreak
            }

            QuestKind.CONSISTENCY_RUN -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                val completedDates = logs.filter {
                    it.habitId == habit.id && (it.isCompleted || it.completedValue >= habit.targetValue)
                }.map { it.date }.toSet()
                consecutiveDaysEndingAtOrBefore(completedDates, today)
            }

            QuestKind.WEAKEST_LINK -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                val subtaskIdx = quest.subtaskIndex ?: return 0
                logs.count {
                    it.habitId == habit.id &&
                        !it.date.isBefore(weekStart) &&
                        !it.date.isAfter(weekEnd) &&
                        isSubtaskDone(it, subtaskIdx)
                }
            }

            QuestKind.CLEAN_MILESTONE -> {
                val habit = quest.habitId?.let { habitById[it] } ?: return 0
                val slipDates = slipDatesFor(habit, logs)
                StreakCalculator.calculateQuitStreaks(habit.createdAt, slipDates, today).currentStreak
            }
        }

        return rawProgress.coerceAtLeast(0)
    }

    fun evaluateTrophies(
        habits: List<Habit>,
        logs: List<HabitLog>,
        questsCompletedCount: Int,
        today: LocalDate,
        weekStartDay: DayOfWeek
    ): List<TrophyBadge> {
        val completedLogs = logs.filter { it.isCompleted }
        val hasFirstStep = completedLogs.isNotEmpty()

        val maxStreak = habits.maxOfOrNull { habit ->
            if (habit.type == HabitType.QUIT) {
                StreakCalculator.calculateQuitStreaks(habit.createdAt, slipDatesFor(habit, logs), today).longestStreak
            } else {
                StreakCalculator.calculateStreaks(
                    habit = habit,
                    completedDates = completedDatesFor(habit, logs),
                    today = today,
                    weekStartDay = weekStartDay
                ).longestStreak
            }
        } ?: 0

        val hasIronWill = logs.any { log ->
            val habit = habits.firstOrNull { it.id == log.habitId }
            habit?.type == HabitType.QUIT && log.toQuitDayState() == QuitDayState.RESISTED
        }

        val hasFullSweep = logs.any { log ->
            val habit = habits.firstOrNull { it.id == log.habitId }
            habit != null && habit.type == HabitType.MULTITASK && isFullSweep(habit, log)
        }

        val allLogDates = logs.map { it.date }.toSet()
        val hasPerfectDay = allLogDates.any { date ->
            val scheduled = habits.filter { !it.isArchived && ScheduleUtils.isScheduledOn(it, date) }
            scheduled.size >= 2 && scheduled.all { habit -> isHabitDoneOn(habit, logs, date) }
        }

        return listOf(
            TrophyBadge(
                id = "first_step",
                title = "First Step",
                description = "Complete your first habit check-in.",
                iconName = "flag",
                isUnlocked = hasFirstStep
            ),
            TrophyBadge(
                id = "streak_7",
                title = "7-Day Streak",
                description = "Maintain a 7-day streak on any habit.",
                iconName = "local_fire_department",
                isUnlocked = maxStreak >= 7
            ),
            TrophyBadge(
                id = "streak_30",
                title = "30-Day Legend",
                description = "Reach a 30-day streak on any habit.",
                iconName = "emoji_events",
                isUnlocked = maxStreak >= 30
            ),
            TrophyBadge(
                id = "checkins_100",
                title = "100 Check-Ins",
                description = "Complete 100 total habit check-ins.",
                iconName = "verified",
                isUnlocked = completedLogs.size >= 100
            ),
            TrophyBadge(
                id = "iron_will",
                title = "Iron Will",
                description = "Resist a craving on a quit habit.",
                iconName = "shield",
                isUnlocked = hasIronWill
            ),
            TrophyBadge(
                id = "full_sweep",
                title = "Full Sweep",
                description = "Complete all subtasks of a multitask habit in one day.",
                iconName = "done_all",
                isUnlocked = hasFullSweep
            ),
            TrophyBadge(
                id = "perfect_day",
                title = "Perfect Day",
                description = "Complete every scheduled habit on a single day.",
                iconName = "wb_sunny",
                isUnlocked = hasPerfectDay
            ),
            TrophyBadge(
                id = "quest_hunter",
                title = "Quest Hunter",
                description = "Complete 5 quests.",
                iconName = "workspace_premium",
                isUnlocked = questsCompletedCount >= 5
            )
        )
    }

    private fun buildDailyQuest(
        activeHabits: List<Habit>,
        today: LocalDate,
        periodKey: String,
        claimedIds: Set<String>
    ): Quest {
        val scheduledToday = activeHabits.filter { ScheduleUtils.isScheduledOn(it, today) }
        val multitaskHabit = scheduledToday.firstOrNull { it.type == HabitType.MULTITASK && it.subtasks.isNotEmpty() }
            ?: activeHabits.firstOrNull { it.type == HabitType.MULTITASK && it.subtasks.isNotEmpty() }

        return when {
            multitaskHabit != null -> {
                val id = questId(QuestPeriod.DAILY, QuestKind.FULL_SWEEP, multitaskHabit.id, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.DAILY,
                    kind = QuestKind.FULL_SWEEP,
                    habitId = multitaskHabit.id,
                    title = "Full Sweep: ${multitaskHabit.name}",
                    description = "Complete all ${multitaskHabit.subtasks.size} subtasks today.",
                    progress = 0,
                    target = multitaskHabit.subtasks.size,
                    xpReward = 50,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }

            scheduledToday.size >= 2 -> {
                val id = questId(QuestPeriod.DAILY, QuestKind.PERFECT_DAY, null, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.DAILY,
                    kind = QuestKind.PERFECT_DAY,
                    habitId = null,
                    title = "Perfect Day",
                    description = "Complete all ${scheduledToday.size} scheduled habits today.",
                    progress = 0,
                    target = scheduledToday.size,
                    xpReward = 45,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }

            else -> {
                val id = questId(QuestPeriod.DAILY, QuestKind.DAILY_MOMENTUM, null, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.DAILY,
                    kind = QuestKind.DAILY_MOMENTUM,
                    habitId = null,
                    title = "Check in today",
                    description = "Complete at least 1 habit today.",
                    progress = 0,
                    target = 1,
                    xpReward = 40,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }
        }
    }

    private fun buildWeeklyQuest(
        activeHabits: List<Habit>,
        weekStart: LocalDate,
        periodKey: String,
        claimedIds: Set<String>
    ): Quest {
        val availableTypes = activeHabits.map { it.type }.distinct()
        val epochWeek = Math.floorMod(weekStart.toEpochDay(), availableTypes.size.toLong()).toInt()
        val chosenType = availableTypes[epochWeek]
        val candidates = activeHabits.filter { it.type == chosenType }
        val habit = candidates[Math.floorMod(weekStart.toEpochDay(), candidates.size.toLong()).toInt()]

        return when (chosenType) {
            HabitType.MEASURABLE -> {
                val multiplier = habit.weeklyTarget ?: 5
                val weeklyTotal = maxOf(1, (habit.targetValue * multiplier).toInt())
                val id = questId(QuestPeriod.WEEKLY, QuestKind.VOLUME_RUN, habit.id, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.WEEKLY,
                    kind = QuestKind.VOLUME_RUN,
                    habitId = habit.id,
                    title = "Volume Run: ${habit.name}",
                    description = QuestTextFormatter.formatVolumeGoal(habit.name, weeklyTotal, habit.unit),
                    progress = 0,
                    target = weeklyTotal,
                    xpReward = 90,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }

            HabitType.QUIT -> {
                val useIronWill = Math.floorMod(weekStart.toEpochDay(), 2L) == 0L
                if (useIronWill) {
                    val id = questId(QuestPeriod.WEEKLY, QuestKind.IRON_WILL, habit.id, periodKey)
                    Quest(
                        id = id,
                        period = QuestPeriod.WEEKLY,
                        kind = QuestKind.IRON_WILL,
                        habitId = habit.id,
                        title = "Iron Will: ${habit.name}",
                        description = "Log 2 Resisted days without slipping this week.",
                        progress = 0,
                        target = 2,
                        xpReward = 95,
                        isClaimed = id in claimedIds,
                        periodKey = periodKey
                    )
                } else {
                    val id = questId(QuestPeriod.WEEKLY, QuestKind.QUIET_MIND, habit.id, periodKey)
                    Quest(
                        id = id,
                        period = QuestPeriod.WEEKLY,
                        kind = QuestKind.QUIET_MIND,
                        habitId = habit.id,
                        title = "Quiet Mind: ${habit.name}",
                        description = "Stay clean for 5 days this week.",
                        progress = 0,
                        target = 5,
                        xpReward = 85,
                        isClaimed = id in claimedIds,
                        periodKey = periodKey
                    )
                }
            }

            HabitType.MULTITASK -> {
                val id = questId(QuestPeriod.WEEKLY, QuestKind.COMBO_WEEK, habit.id, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.WEEKLY,
                    kind = QuestKind.COMBO_WEEK,
                    habitId = habit.id,
                    title = "Combo Week: ${habit.name}",
                    description = "Complete 3 Full Sweeps this week.",
                    progress = 0,
                    target = 3,
                    xpReward = 100,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }

            HabitType.YES_NO -> {
                val usePerfectWeek = Math.floorMod(weekStart.toEpochDay(), 2L) == 0L
                val scheduledCount = habit.weeklyTarget ?: habit.scheduledDays.size.coerceAtLeast(1)
                if (usePerfectWeek) {
                    val id = questId(QuestPeriod.WEEKLY, QuestKind.PERFECT_WEEK, habit.id, periodKey)
                    Quest(
                        id = id,
                        period = QuestPeriod.WEEKLY,
                        kind = QuestKind.PERFECT_WEEK,
                        habitId = habit.id,
                        title = "Perfect Week: ${habit.name}",
                        description = "Complete all $scheduledCount scheduled days for ${habit.name} this week.",
                        progress = 0,
                        target = scheduledCount,
                        xpReward = 90,
                        isClaimed = id in claimedIds,
                        periodKey = periodKey
                    )
                } else {
                    val id = questId(QuestPeriod.WEEKLY, QuestKind.NO_ZERO_DAYS, null, periodKey)
                    Quest(
                        id = id,
                        period = QuestPeriod.WEEKLY,
                        kind = QuestKind.NO_ZERO_DAYS,
                        habitId = null,
                        title = "No Zero Days",
                        description = "Stay active on 5 days this week.",
                        progress = 0,
                        target = 5,
                        xpReward = 80,
                        isClaimed = id in claimedIds,
                        periodKey = periodKey
                    )
                }
            }
        }
    }

    private fun buildChallengeQuest(
        activeHabits: List<Habit>,
        logs: List<HabitLog>,
        today: LocalDate,
        weekStart: LocalDate,
        periodKey: String,
        claimedIds: Set<String>
    ): Quest {
        val availableTypes = activeHabits.map { it.type }.distinct()
        val chosenType = availableTypes[Math.floorMod(weekStart.toEpochDay() + 1L, availableTypes.size.toLong()).toInt()]
        val candidates = activeHabits.filter { it.type == chosenType }
        val habit = candidates[Math.floorMod(weekStart.toEpochDay() + 1L, candidates.size.toLong()).toInt()]

        return when (chosenType) {
            HabitType.YES_NO -> {
                val stats = StreakCalculator.calculateStreaks(habit, completedDatesFor(habit, logs), today)
                val target = nextMilestone(STREAK_MILESTONES, maxOf(stats.currentStreak, stats.longestStreak))
                val id = questId(QuestPeriod.CHALLENGE, QuestKind.STREAK_LADDER, habit.id, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.CHALLENGE,
                    kind = QuestKind.STREAK_LADDER,
                    habitId = habit.id,
                    title = "Streak Ladder: ${habit.name}",
                    description = "Reach a $target-day streak on ${habit.name}.",
                    progress = 0,
                    target = target,
                    xpReward = 130,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }

            HabitType.MEASURABLE -> {
                val id = questId(QuestPeriod.CHALLENGE, QuestKind.CONSISTENCY_RUN, habit.id, periodKey)
                val targetFormatted = QuestTextFormatter.formatNumber(habit.targetValue)
                val unitPart = if (habit.unit.isBlank()) "" else " ${habit.unit.trim()}"
                Quest(
                    id = id,
                    period = QuestPeriod.CHALLENGE,
                    kind = QuestKind.CONSISTENCY_RUN,
                    habitId = habit.id,
                    title = "Consistency Run: ${habit.name}",
                    description = "Hit $targetFormatted$unitPart 3 days in a row.",
                    progress = 0,
                    target = 3,
                    xpReward = 120,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }

            HabitType.MULTITASK -> {
                if (habit.subtasks.isEmpty()) {
                    val stats = StreakCalculator.calculateStreaks(habit, completedDatesFor(habit, logs), today)
                    val target = nextMilestone(STREAK_MILESTONES, stats.longestStreak)
                    val id = questId(QuestPeriod.CHALLENGE, QuestKind.STREAK_LADDER, habit.id, periodKey)
                    Quest(
                        id = id,
                        period = QuestPeriod.CHALLENGE,
                        kind = QuestKind.STREAK_LADDER,
                        habitId = habit.id,
                        title = "Streak Ladder: ${habit.name}",
                        description = "Reach a $target-day streak on ${habit.name}.",
                        progress = 0,
                        target = target,
                        xpReward = 130,
                        isClaimed = id in claimedIds,
                        periodKey = periodKey
                    )
                } else {
                    val lookbackStart = today.minusDays(13)
                    val recentLogs = logs.filter {
                        it.habitId == habit.id && !it.date.isBefore(lookbackStart) && !it.date.isAfter(today)
                    }
                    val weakestIndex = habit.subtasks.indices.minByOrNull { idx ->
                        recentLogs.count { isSubtaskDone(it, idx) }
                    } ?: 0
                    val subtaskTitle = habit.subtasks[weakestIndex].title
                    val id = questId(QuestPeriod.CHALLENGE, QuestKind.WEAKEST_LINK, habit.id, periodKey)
                    Quest(
                        id = id,
                        period = QuestPeriod.CHALLENGE,
                        kind = QuestKind.WEAKEST_LINK,
                        habitId = habit.id,
                        subtaskIndex = weakestIndex,
                        title = "Weakest Link: $subtaskTitle",
                        description = "Complete \"$subtaskTitle\" in ${habit.name} on 3 days this week.",
                        progress = 0,
                        target = 3,
                        xpReward = 140,
                        isClaimed = id in claimedIds,
                        periodKey = periodKey
                    )
                }
            }

            HabitType.QUIT -> {
                val stats = StreakCalculator.calculateQuitStreaks(habit.createdAt, slipDatesFor(habit, logs), today)
                val target = nextMilestone(CLEAN_MILESTONES, maxOf(stats.currentStreak, stats.longestStreak))
                val id = questId(QuestPeriod.CHALLENGE, QuestKind.CLEAN_MILESTONE, habit.id, periodKey)
                Quest(
                    id = id,
                    period = QuestPeriod.CHALLENGE,
                    kind = QuestKind.CLEAN_MILESTONE,
                    habitId = habit.id,
                    title = "Clean Milestone: ${habit.name}",
                    description = "Stay clean for $target consecutive days on ${habit.name}.",
                    progress = 0,
                    target = target,
                    xpReward = 150,
                    isClaimed = id in claimedIds,
                    periodKey = periodKey
                )
            }
        }
    }

    private fun questId(
        period: QuestPeriod,
        kind: QuestKind,
        habitId: Long?,
        periodKey: String
    ): String = "${period}_${kind}_${habitId ?: "all"}_${periodKey}"

    private fun nextMilestone(milestones: List<Int>, currentBest: Int): Int =
        milestones.firstOrNull { it > currentBest } ?: milestones.last()

    private fun fullSubtaskMask(habit: Habit): Int = (1 shl habit.subtasks.size) - 1

    private fun isFullSweep(habit: Habit, log: HabitLog): Boolean =
        habit.subtasks.isNotEmpty() && (log.completedSubtaskMask and fullSubtaskMask(habit)) == fullSubtaskMask(habit)

    private fun isSubtaskDone(log: HabitLog, index: Int): Boolean =
        (log.completedSubtaskMask and (1 shl index)) != 0

    private fun countCompletedSubtasks(habit: Habit, log: HabitLog): Int =
        habit.subtasks.indices.count { isSubtaskDone(log, it) }

    private fun isQuitDayClean(habit: Habit, logs: List<HabitLog>, date: LocalDate): Boolean {
        val log = logs.firstOrNull { it.habitId == habit.id && it.date == date } ?: return true
        return log.toQuitDayState() != QuitDayState.SLIPPED
    }

    private fun isHabitDoneOn(habit: Habit, logs: List<HabitLog>, date: LocalDate): Boolean {
        if (habit.type == HabitType.QUIT) {
            return !date.isBefore(habit.createdAt) && isQuitDayClean(habit, logs, date)
        }
        return logs.any { it.habitId == habit.id && it.date == date && it.isCompleted }
    }

    private fun completedDatesFor(habit: Habit, logs: List<HabitLog>): Set<LocalDate> =
        logs.filter { it.habitId == habit.id && it.isCompleted }.map { it.date }.toSet()

    private fun slipDatesFor(habit: Habit, logs: List<HabitLog>): Set<LocalDate> =
        logs.filter { it.habitId == habit.id && it.toQuitDayState() == QuitDayState.SLIPPED }.map { it.date }.toSet()

    private fun consecutiveDaysEndingAtOrBefore(completedDates: Set<LocalDate>, today: LocalDate): Int {
        if (completedDates.isEmpty()) return 0
        var cursor = if (today in completedDates) today else today.minusDays(1)
        var run = 0
        while (cursor in completedDates) {
            run++
            cursor = cursor.minusDays(1)
        }
        return run
    }
}
