package com.example.habit_tracker.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.habit_tracker.domain.logic.QuestEngine
import com.example.habit_tracker.domain.logic.RankCalculator
import com.example.habit_tracker.domain.model.Habit
import com.example.habit_tracker.domain.model.HabitLog
import com.example.habit_tracker.domain.model.Quest
import com.example.habit_tracker.domain.model.QuestKind
import com.example.habit_tracker.domain.model.QuestPeriod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private val Context.gamificationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gamification_prefs"
)

data class GamificationRecord(
    val totalXp: Int = 0,
    val streakShields: Int = 1,
    val questsCompletedCount: Int = 0,
    val claimedQuestIds: Set<String> = emptySet(),
    val savedQuestsJson: String = "",
    val lastDailyKey: String = "",
    val lastWeeklyKey: String = "",
    val pendingAutoClaimMessage: String = ""
)

class GamificationRepository(private val context: Context) {

    companion object {
        const val MAX_SHIELDS = 3
    }

    private object Keys {
        val TOTAL_XP = intPreferencesKey("total_xp")
        val STREAK_SHIELDS = intPreferencesKey("streak_shields")
        val QUESTS_COMPLETED_COUNT = intPreferencesKey("quests_completed_count")
        val CLAIMED_QUEST_IDS = stringSetPreferencesKey("claimed_quest_ids")
        val SAVED_QUESTS_JSON = stringPreferencesKey("saved_quests_json")
        val LAST_DAILY_KEY = stringPreferencesKey("last_daily_key")
        val LAST_WEEKLY_KEY = stringPreferencesKey("last_weekly_key")
        val PENDING_AUTO_CLAIM_MESSAGE = stringPreferencesKey("pending_auto_claim_message")
    }

    val recordFlow: Flow<GamificationRecord> = context.gamificationDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            GamificationRecord(
                totalXp = prefs[Keys.TOTAL_XP] ?: 0,
                streakShields = prefs[Keys.STREAK_SHIELDS] ?: 1,
                questsCompletedCount = prefs[Keys.QUESTS_COMPLETED_COUNT] ?: 0,
                claimedQuestIds = prefs[Keys.CLAIMED_QUEST_IDS] ?: emptySet(),
                savedQuestsJson = prefs[Keys.SAVED_QUESTS_JSON] ?: "",
                lastDailyKey = prefs[Keys.LAST_DAILY_KEY] ?: "",
                lastWeeklyKey = prefs[Keys.LAST_WEEKLY_KEY] ?: "",
                pendingAutoClaimMessage = prefs[Keys.PENDING_AUTO_CLAIM_MESSAGE] ?: ""
            )
        }

    suspend fun addXp(delta: Int) {
        if (delta <= 0) return
        context.gamificationDataStore.edit { prefs ->
            val oldXp = prefs[Keys.TOTAL_XP] ?: 0
            val newXp = oldXp + delta
            val oldLevel = RankCalculator.calculateRank(oldXp).level
            val newLevel = RankCalculator.calculateRank(newXp).level
            val shieldsGranted = RankCalculator.shieldsGrantedBetween(oldLevel, newLevel)
            val currentShields = prefs[Keys.STREAK_SHIELDS] ?: 1

            prefs[Keys.TOTAL_XP] = newXp
            prefs[Keys.STREAK_SHIELDS] = (currentShields + shieldsGranted).coerceAtMost(MAX_SHIELDS)
        }
    }

    suspend fun claimQuest(questId: String, xpReward: Int) {
        context.gamificationDataStore.edit { prefs ->
            val claimed = prefs[Keys.CLAIMED_QUEST_IDS] ?: emptySet()
            if (questId in claimed) return@edit

            prefs[Keys.CLAIMED_QUEST_IDS] = claimed + questId
            prefs[Keys.QUESTS_COMPLETED_COUNT] = (prefs[Keys.QUESTS_COMPLETED_COUNT] ?: 0) + 1

            if (xpReward > 0) {
                val oldXp = prefs[Keys.TOTAL_XP] ?: 0
                val newXp = oldXp + xpReward
                val oldLevel = RankCalculator.calculateRank(oldXp).level
                val newLevel = RankCalculator.calculateRank(newXp).level
                val shieldsGranted = RankCalculator.shieldsGrantedBetween(oldLevel, newLevel)
                val currentShields = prefs[Keys.STREAK_SHIELDS] ?: 1

                prefs[Keys.TOTAL_XP] = newXp
                prefs[Keys.STREAK_SHIELDS] = (currentShields + shieldsGranted).coerceAtMost(MAX_SHIELDS)
            }
        }
    }

    suspend fun consumeStreakShield(): Boolean {
        var consumed = false
        context.gamificationDataStore.edit { prefs ->
            val currentShields = prefs[Keys.STREAK_SHIELDS] ?: 1
            if (currentShields > 0) {
                prefs[Keys.STREAK_SHIELDS] = currentShields - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun syncAndAutoClaimIfNeeded(
        activeQuests: List<Quest>,
        habits: List<Habit>,
        logs: List<HabitLog>,
        today: LocalDate,
        weekStartDay: DayOfWeek
    ) {
        val dailyKey = today.toString()
        val weeklyKey = today.with(TemporalAdjusters.previousOrSame(weekStartDay)).toString()

        context.gamificationDataStore.edit { prefs ->
            val lastDailyKey = prefs[Keys.LAST_DAILY_KEY].orEmpty()
            val lastWeeklyKey = prefs[Keys.LAST_WEEKLY_KEY].orEmpty()
            val savedQuestsJson = prefs[Keys.SAVED_QUESTS_JSON].orEmpty()

            if (lastDailyKey == dailyKey && lastWeeklyKey == weeklyKey && savedQuestsJson.isNotBlank()) {
                return@edit
            }

            val dailyRolledOver = lastDailyKey.isNotBlank() && lastDailyKey != dailyKey
            val weeklyRolledOver = lastWeeklyKey.isNotBlank() && lastWeeklyKey != weeklyKey

            if ((dailyRolledOver || weeklyRolledOver) && savedQuestsJson.isNotBlank()) {
                val previousQuests = decodeQuests(savedQuestsJson)
                val claimedIds = (prefs[Keys.CLAIMED_QUEST_IDS] ?: emptySet()).toMutableSet()
                var autoClaimedCount = 0
                var autoClaimedXp = 0

                previousQuests.forEach { quest ->
                    if (quest.id in claimedIds) return@forEach

                    val isExpired = when (quest.period) {
                        QuestPeriod.DAILY -> dailyRolledOver && quest.periodKey != dailyKey
                        QuestPeriod.WEEKLY,
                        QuestPeriod.CHALLENGE -> weeklyRolledOver && quest.periodKey != weeklyKey
                    }

                    if (!isExpired) return@forEach

                    val evalDate = runCatching { LocalDate.parse(quest.periodKey) }
                        .getOrElse { today.minusDays(1) }
                    val progress = QuestEngine.evaluateQuestProgress(
                        quest = quest,
                        habits = habits,
                        logs = logs,
                        today = evalDate,
                        weekStartDay = weekStartDay
                    )

                    if (progress >= quest.target) {
                        claimedIds.add(quest.id)
                        autoClaimedCount++
                        autoClaimedXp += quest.xpReward
                    }
                }

                if (autoClaimedCount > 0) {
                    val oldXp = prefs[Keys.TOTAL_XP] ?: 0
                    val newXp = oldXp + autoClaimedXp
                    val oldLevel = RankCalculator.calculateRank(oldXp).level
                    val newLevel = RankCalculator.calculateRank(newXp).level
                    val shieldsGranted = RankCalculator.shieldsGrantedBetween(oldLevel, newLevel)
                    val currentShields = prefs[Keys.STREAK_SHIELDS] ?: 1

                    prefs[Keys.CLAIMED_QUEST_IDS] = claimedIds
                    prefs[Keys.QUESTS_COMPLETED_COUNT] =
                        (prefs[Keys.QUESTS_COMPLETED_COUNT] ?: 0) + autoClaimedCount
                    prefs[Keys.TOTAL_XP] = newXp
                    prefs[Keys.STREAK_SHIELDS] =
                        (currentShields + shieldsGranted).coerceAtMost(MAX_SHIELDS)
                    prefs[Keys.PENDING_AUTO_CLAIM_MESSAGE] =
                        "Auto-claimed $autoClaimedCount quest(s) (+$autoClaimedXp XP)!"
                }
            }

            prefs[Keys.SAVED_QUESTS_JSON] = encodeQuests(activeQuests)
            prefs[Keys.LAST_DAILY_KEY] = dailyKey
            prefs[Keys.LAST_WEEKLY_KEY] = weeklyKey
        }
    }

    suspend fun dismissAutoClaimMessage() {
        context.gamificationDataStore.edit { prefs ->
            prefs[Keys.PENDING_AUTO_CLAIM_MESSAGE] = ""
        }
    }

    private fun encodeQuests(quests: List<Quest>): String {
        val array = JSONArray()
        quests.forEach { quest ->
            val obj = JSONObject().apply {
                put("id", quest.id)
                put("period", quest.period.name)
                put("kind", quest.kind.name)
                if (quest.habitId != null) {
                    put("habitId", quest.habitId)
                } else {
                    put("habitId", JSONObject.NULL)
                }
                if (quest.subtaskIndex != null) {
                    put("subtaskIndex", quest.subtaskIndex)
                } else {
                    put("subtaskIndex", JSONObject.NULL)
                }
                put("title", quest.title)
                put("description", quest.description)
                put("progress", quest.progress)
                put("target", quest.target)
                put("xpReward", quest.xpReward)
                put("isClaimed", quest.isClaimed)
                put("periodKey", quest.periodKey)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeQuests(json: String): List<Quest> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val period = runCatching { QuestPeriod.valueOf(obj.getString("period")) }.getOrNull()
                    ?: continue
                val kind = runCatching { QuestKind.valueOf(obj.getString("kind")) }.getOrNull()
                    ?: continue
                val habitId = if (obj.isNull("habitId")) null else obj.optLong("habitId")
                val subtaskIndex = if (obj.isNull("subtaskIndex")) null else obj.optInt("subtaskIndex")

                add(
                    Quest(
                        id = obj.getString("id"),
                        period = period,
                        kind = kind,
                        habitId = habitId,
                        subtaskIndex = subtaskIndex,
                        title = obj.optString("title", ""),
                        description = obj.optString("description", ""),
                        progress = obj.optInt("progress", 0),
                        target = obj.optInt("target", 1),
                        xpReward = obj.optInt("xpReward", 0),
                        isClaimed = obj.optBoolean("isClaimed", false),
                        periodKey = obj.optString("periodKey", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
