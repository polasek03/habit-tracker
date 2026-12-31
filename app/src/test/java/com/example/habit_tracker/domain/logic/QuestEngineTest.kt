package com.example.habit_tracker.domain.logic

import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.HabitSubtask
import com.example.habit_tracker.domain.model.HabitType
import com.example.habit_tracker.domain.model.Quest
import com.example.habit_tracker.domain.model.QuestKind
import com.example.habit_tracker.domain.model.QuestPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class QuestEngineTest {

    private val monday = LocalDate.of(2025, 1, 6)
    private val wednesday = LocalDate.of(2025, 1, 8)
    private val weekStartDay = DayOfWeek.MONDAY

    // --- QuestTextFormatter ---

    @Test
    fun `formatVolumeGoal handles verb habits with units`() {
        assertEquals(
            "Read 60 pages this week",
            QuestTextFormatter.formatVolumeGoal("Read", 60, "pages")
        )
        assertEquals(
            "Run 15 km this week",
            QuestTextFormatter.formatVolumeGoal("Run", 15, "km")
        )
    }

    @Test
    fun `formatVolumeGoal handles noun habits with and without units`() {
        assertEquals(
            "Do 90 crunches this week",
            QuestTextFormatter.formatVolumeGoal("Crunches", 90, "")
        )
        assertEquals(
            "Water: 56 glasses this week",
            QuestTextFormatter.formatVolumeGoal("Water", 56, "glasses")
        )
    }

    @Test
    fun `formatVolumeGoal handles verb habits without units`() {
        assertEquals(
            "Meditate 5 times today",
            QuestTextFormatter.formatVolumeGoal("Meditate", 5, "", timeframe = "today")
        )
    }

    @Test
    fun `formatNumber strips trailing decimal zeros`() {
        assertEquals("0", QuestTextFormatter.formatNumber(0.0))
        assertEquals("0", QuestTextFormatter.formatNumber(-0.0))
        assertEquals("15", QuestTextFormatter.formatNumber(15.0))
        assertEquals("15.5", QuestTextFormatter.formatNumber(15.5))
    }

    // --- RankCalculator ---

    @Test
    fun `calculateRank clamps negative xp to level 1 starter`() {
        val rank = RankCalculator.calculateRank(-50)
        assertEquals(1, rank.level)
        assertEquals("Starter", rank.rankTitle)
        assertEquals(0, rank.totalXp)
        assertEquals(0, rank.xpIntoLevel)
        assertEquals(100, rank.xpForNextLevel)
        assertEquals(2, rank.nextUnlock?.level)
    }

    @Test
    fun `calculateRank handles exact level boundaries`() {
        // Level 1 -> 2 needs 100 XP (total 100)
        val level2 = RankCalculator.calculateRank(100)
        assertEquals(2, level2.level)
        assertEquals("Apprentice", level2.rankTitle)
        assertEquals(0, level2.xpIntoLevel)
        assertEquals(150, level2.xpForNextLevel)
        assertEquals(3, level2.nextUnlock?.level)

        // Level 2 -> 3 needs 150 XP (total 250)
        val level3 = RankCalculator.calculateRank(250)
        assertEquals(3, level3.level)
        assertEquals("Builder", level3.rankTitle)
        assertEquals(0, level3.xpIntoLevel)
        assertEquals(200, level3.xpForNextLevel)
        assertEquals(4, level3.nextUnlock?.level)

        // Level 9+ -> Unstoppable and no unlock past level 10
        val highXp = (1..10).sumOf { RankCalculator.xpRequiredForLevel(it) }
        val level11 = RankCalculator.calculateRank(highXp)
        assertEquals(11, level11.level)
        assertEquals("Unstoppable", level11.rankTitle)
        assertNull(level11.nextUnlock)
    }

    @Test
    fun `shieldsGrantedBetween counts shields in exclusive-start range`() {
        assertEquals(0, RankCalculator.shieldsGrantedBetween(1, 2))
        assertEquals(1, RankCalculator.shieldsGrantedBetween(1, 3))
        assertEquals(0, RankCalculator.shieldsGrantedBetween(3, 5))
        assertEquals(2, RankCalculator.shieldsGrantedBetween(2, 6))
        assertEquals(3, RankCalculator.shieldsGrantedBetween(1, 10))
        assertEquals(0, RankCalculator.shieldsGrantedBetween(5, 3))
    }

    @Test
    fun `unlocksBetween returns rewards strictly after oldLevel up to newLevel`() {
        assertTrue(RankCalculator.unlocksBetween(2, 2).isEmpty())
        assertTrue(RankCalculator.unlocksBetween(5, 3).isEmpty())

        val single = RankCalculator.unlocksBetween(1, 2)
        assertEquals(listOf(2), single.map { it.level })
        assertEquals("Cyber Neon Theme", single.first().title)

        val multi = RankCalculator.unlocksBetween(1, 4)
        assertEquals(listOf(2, 3, 4), multi.map { it.level })
        assertEquals(1, multi.count { it.grantsShield })
    }

    @Test
    fun `unlockForLevel returns matching unlock or null`() {
        assertNull(RankCalculator.unlockForLevel(1))
        assertEquals("Cyber Neon Theme", RankCalculator.unlockForLevel(2)?.title)
        assertEquals(true, RankCalculator.unlockForLevel(3)?.grantsShield)
        assertNull(RankCalculator.unlockForLevel(9))
        assertEquals("+1 Streak Shield", RankCalculator.unlockForLevel(10)?.title)
    }

    @Test
    fun `totalXpToReachLevel returns cumulative xp thresholds`() {
        assertEquals(0, RankCalculator.totalXpToReachLevel(0))
        assertEquals(0, RankCalculator.totalXpToReachLevel(1))
        assertEquals(100, RankCalculator.totalXpToReachLevel(2))
        assertEquals(250, RankCalculator.totalXpToReachLevel(3))
        assertEquals(450, RankCalculator.totalXpToReachLevel(4))
    }

    // --- QuestEngine.generateActiveQuests & evaluateQuestProgress ---

    @Test
    fun `generateActiveQuests returns empty list when no active habits`() {
        val archived = Habit(id = 1, name = "Old", isArchived = true)
        assertTrue(
            QuestEngine.generateActiveQuests(
                habits = listOf(archived),
                logs = emptyList(),
                today = wednesday,
                weekStartDay = weekStartDay,
                claimedIds = emptySet()
            ).isEmpty()
        )
    }

    @Test
    fun `generateActiveQuests returns daily weekly and challenge quests`() {
        val habits = listOf(
            Habit(id = 1, name = "Read", type = HabitType.MEASURABLE, targetValue = 20.0, unit = "pages"),
            Habit(id = 2, name = "Journal", type = HabitType.YES_NO),
            Habit(
                id = 3,
                name = "Morning",
                type = HabitType.MULTITASK,
                subtasks = listOf(
                    HabitSubtask("Stretch", 0xFF0000),
                    HabitSubtask("Coffee", 0x00FF00)
                )
            ),
            Habit(id = 4, name = "No Sugar", type = HabitType.QUIT, createdAt = monday.minusDays(5))
        )

        val quests = QuestEngine.generateActiveQuests(
            habits = habits,
            logs = emptyList(),
            today = wednesday,
            weekStartDay = weekStartDay,
            claimedIds = emptySet()
        )

        assertEquals(3, quests.size)
        assertEquals(listOf(QuestPeriod.DAILY, QuestPeriod.WEEKLY, QuestPeriod.CHALLENGE), quests.map { it.period })
        assertEquals(QuestKind.FULL_SWEEP, quests[0].kind)
        assertTrue(quests[0].xpReward in 40..50)
        assertTrue(quests[1].xpReward in 80..100)
        assertTrue(quests[2].xpReward in 110..150)

        // Claimed IDs are reflected
        val reclaimed = QuestEngine.generateActiveQuests(
            habits = habits,
            logs = emptyList(),
            today = wednesday,
            weekStartDay = weekStartDay,
            claimedIds = setOf(quests[0].id)
        )
        assertTrue(reclaimed[0].isClaimed)
        assertFalse(reclaimed[1].isClaimed)
    }

    @Test
    fun `evaluateQuestProgress handles YES_NO quests`() {
        val journal = Habit(id = 1, name = "Journal", type = HabitType.YES_NO)
        val walk = Habit(id = 2, name = "Walk", type = HabitType.YES_NO)
        val habits = listOf(journal, walk)

        val logs = listOf(
            HabitLog(habitId = 1, date = monday, isCompleted = true),
            HabitLog(habitId = 1, date = monday.plusDays(1), isCompleted = true),
            HabitLog(habitId = 1, date = wednesday, isCompleted = true),
            HabitLog(habitId = 2, date = wednesday, isCompleted = true)
        )

        val perfectDay = Quest(
            id = "d", period = QuestPeriod.DAILY, kind = QuestKind.PERFECT_DAY,
            habitId = null, title = "Perfect Day", description = "", progress = 0, target = 2, xpReward = 45, periodKey = wednesday.toString()
        )
        assertEquals(2, QuestEngine.evaluateQuestProgress(perfectDay, habits, logs, wednesday, weekStartDay))

        val perfectWeek = Quest(
            id = "w", period = QuestPeriod.WEEKLY, kind = QuestKind.PERFECT_WEEK,
            habitId = 1, title = "Perfect Week", description = "", progress = 0, target = 7, xpReward = 90, periodKey = monday.toString()
        )
        assertEquals(3, QuestEngine.evaluateQuestProgress(perfectWeek, habits, logs, wednesday, weekStartDay))

        val streakLadder = Quest(
            id = "c", period = QuestPeriod.CHALLENGE, kind = QuestKind.STREAK_LADDER,
            habitId = 1, title = "Streak Ladder", description = "", progress = 0, target = 5, xpReward = 130, periodKey = monday.toString()
        )
        assertEquals(3, QuestEngine.evaluateQuestProgress(streakLadder, habits, logs, wednesday, weekStartDay))
    }

    @Test
    fun `evaluateQuestProgress handles MEASURABLE quests`() {
        val read = Habit(id = 1, name = "Read", type = HabitType.MEASURABLE, targetValue = 20.0, unit = "pages")
        val logs = listOf(
            HabitLog(habitId = 1, date = monday, completedValue = 25.0, isCompleted = true),
            HabitLog(habitId = 1, date = monday.plusDays(1), completedValue = 20.0, isCompleted = true),
            HabitLog(habitId = 1, date = wednesday, completedValue = 15.0, isCompleted = false)
        )

        val volumeRun = Quest(
            id = "w", period = QuestPeriod.WEEKLY, kind = QuestKind.VOLUME_RUN,
            habitId = 1, title = "Volume Run", description = "", progress = 0, target = 100, xpReward = 90, periodKey = monday.toString()
        )
        assertEquals(60, QuestEngine.evaluateQuestProgress(volumeRun, listOf(read), logs, wednesday, weekStartDay))

        val consistency = Quest(
            id = "c", period = QuestPeriod.CHALLENGE, kind = QuestKind.CONSISTENCY_RUN,
            habitId = 1, title = "Consistency", description = "", progress = 0, target = 3, xpReward = 120, periodKey = monday.toString()
        )
        assertEquals(2, QuestEngine.evaluateQuestProgress(consistency, listOf(read), logs, wednesday, weekStartDay))
    }

    @Test
    fun `evaluateQuestProgress handles MULTITASK quests`() {
        val morning = Habit(
            id = 1,
            name = "Morning",
            type = HabitType.MULTITASK,
            subtasks = listOf(
                HabitSubtask("Stretch", 0xFF0000),
                HabitSubtask("Meditate", 0x00FF00),
                HabitSubtask("Journal", 0x0000FF)
            )
        )
        val logs = listOf(
            HabitLog(habitId = 1, date = monday, completedSubtaskMask = 0b111, isCompleted = true),
            HabitLog(habitId = 1, date = monday.plusDays(1), completedSubtaskMask = 0b101, isCompleted = false),
            HabitLog(habitId = 1, date = wednesday, completedSubtaskMask = 0b110, isCompleted = false)
        )

        val fullSweep = Quest(
            id = "d", period = QuestPeriod.DAILY, kind = QuestKind.FULL_SWEEP,
            habitId = 1, title = "Full Sweep", description = "", progress = 0, target = 3, xpReward = 50, periodKey = wednesday.toString()
        )
        assertEquals(2, QuestEngine.evaluateQuestProgress(fullSweep, listOf(morning), logs, wednesday, weekStartDay))

        val comboWeek = Quest(
            id = "w", period = QuestPeriod.WEEKLY, kind = QuestKind.COMBO_WEEK,
            habitId = 1, title = "Combo Week", description = "", progress = 0, target = 3, xpReward = 100, periodKey = monday.toString()
        )
        assertEquals(1, QuestEngine.evaluateQuestProgress(comboWeek, listOf(morning), logs, wednesday, weekStartDay))

        val weakestLink = Quest(
            id = "c", period = QuestPeriod.CHALLENGE, kind = QuestKind.WEAKEST_LINK,
            habitId = 1, subtaskIndex = 1, title = "Weakest Link", description = "", progress = 0, target = 3, xpReward = 140, periodKey = monday.toString()
        )
        assertEquals(2, QuestEngine.evaluateQuestProgress(weakestLink, listOf(morning), logs, wednesday, weekStartDay))
    }

    @Test
    fun `evaluateQuestProgress handles QUIT quests`() {
        val quit = Habit(id = 1, name = "No Caffeine", type = HabitType.QUIT, createdAt = monday.minusDays(2))
        val logs = listOf(
            HabitLog(habitId = 1, date = monday, completedValue = 2.0, isCompleted = true), // RESISTED
            HabitLog(habitId = 1, date = monday.plusDays(1), completedValue = 1.0, isCompleted = false), // SLIPPED
            HabitLog(habitId = 1, date = wednesday, completedValue = 2.0, isCompleted = true) // RESISTED
        )

        val ironWill = Quest(
            id = "w1", period = QuestPeriod.WEEKLY, kind = QuestKind.IRON_WILL,
            habitId = 1, title = "Iron Will", description = "", progress = 0, target = 2, xpReward = 95, periodKey = monday.toString()
        )
        assertEquals(2, QuestEngine.evaluateQuestProgress(ironWill, listOf(quit), logs, wednesday, weekStartDay))

        val quietMind = Quest(
            id = "w2", period = QuestPeriod.WEEKLY, kind = QuestKind.QUIET_MIND,
            habitId = 1, title = "Quiet Mind", description = "", progress = 0, target = 5, xpReward = 85, periodKey = monday.toString()
        )
        assertEquals(2, QuestEngine.evaluateQuestProgress(quietMind, listOf(quit), logs, wednesday, weekStartDay))

        val cleanMilestone = Quest(
            id = "c", period = QuestPeriod.CHALLENGE, kind = QuestKind.CLEAN_MILESTONE,
            habitId = 1, title = "Clean Milestone", description = "", progress = 0, target = 3, xpReward = 150, periodKey = monday.toString()
        )
        assertEquals(1, QuestEngine.evaluateQuestProgress(cleanMilestone, listOf(quit), logs, wednesday, weekStartDay))
    }

    // --- QuestEngine.evaluateTrophies ---

    @Test
    fun `evaluateTrophies unlocks all earned badges accurately`() {
        val yesNo = Habit(id = 1, name = "Read", type = HabitType.YES_NO)
        val yesNo2 = Habit(id = 2, name = "Walk", type = HabitType.YES_NO)
        val multitask = Habit(
            id = 3,
            name = "Routine",
            type = HabitType.MULTITASK,
            subtasks = listOf(HabitSubtask("A", 0x1), HabitSubtask("B", 0x2))
        )
        val quit = Habit(id = 4, name = "No Soda", type = HabitType.QUIT, createdAt = wednesday.minusDays(10))
        val habits = listOf(yesNo, yesNo2, multitask, quit)

        val logs = mutableListOf<HabitLog>()
        // 30-day streak for habit 1
        for (i in 0 until 30) {
            logs.add(HabitLog(habitId = 1, date = wednesday.minusDays(i.toLong()), isCompleted = true))
        }
        // Complete all scheduled habits on wednesday for Perfect Day + Full Sweep
        logs.add(HabitLog(habitId = 2, date = wednesday, isCompleted = true))
        logs.add(HabitLog(habitId = 3, date = wednesday, completedSubtaskMask = 0b11, isCompleted = true))
        // Resisted craving for Iron Will
        logs.add(HabitLog(habitId = 4, date = wednesday, completedValue = 2.0, isCompleted = true))

        val trophies = QuestEngine.evaluateTrophies(
            habits = habits,
            logs = logs,
            questsCompletedCount = 5,
            today = wednesday,
            weekStartDay = weekStartDay
        ).associateBy { it.id }

        assertEquals(8, trophies.size)
        assertTrue(trophies.getValue("first_step").isUnlocked)
        assertTrue(trophies.getValue("streak_7").isUnlocked)
        assertTrue(trophies.getValue("streak_30").isUnlocked)
        assertFalse(trophies.getValue("checkins_100").isUnlocked)
        assertTrue(trophies.getValue("iron_will").isUnlocked)
        assertTrue(trophies.getValue("full_sweep").isUnlocked)
        assertTrue(trophies.getValue("perfect_day").isUnlocked)
        assertTrue(trophies.getValue("quest_hunter").isUnlocked)
    }

    @Test
    fun `evaluateTrophies unlocks 100 check-ins badge at threshold`() {
        val habit = Habit(id = 1, name = "Water", type = HabitType.YES_NO)
        val logs = (0 until 100).map { i ->
            HabitLog(habitId = 1, date = wednesday.minusDays(i.toLong()), isCompleted = true)
        }

        val trophies = QuestEngine.evaluateTrophies(
            habits = listOf(habit),
            logs = logs,
            questsCompletedCount = 0,
            today = wednesday,
            weekStartDay = weekStartDay
        ).associateBy { it.id }

        assertTrue(trophies.getValue("checkins_100").isUnlocked)
        assertFalse(trophies.getValue("quest_hunter").isUnlocked)
    }
}
