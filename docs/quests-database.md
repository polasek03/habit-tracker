---
title: Quests & Trophies Database
description: Reference documentation for Habit Tracker's quest engine, trophy badges, and future quest backlog.
tags:
  - habit-tracker
  - gamification
  - quests
  - trophies
status: active
---

# Quests & Trophies Database

> **Note:** Reference documentation for Habit Tracker's quest engine, trophy badges, and future quest backlog.
> Related: [Rewards Database](./rewards-database.md)

Source files:
- `domain/model/GamificationModels.kt`
- `domain/logic/QuestEngine.kt`
- `domain/logic/QuestTextFormatter.kt`
- `data/preferences/GamificationRepository.kt`

---

## Section 1: Currently Implemented Quests

At any given time, `QuestEngine.generateActiveQuests(...)` produces **3 active quests** (1 Daily, 1 Weekly, 1 Challenge) from all non-archived habits. If there are no active habits, no quests are generated.

### 1.1 Daily Quests (`QuestPeriod.DAILY`)

Selection priority (first matching rule wins):
1. A scheduled `MULTITASK` habit with non-empty subtasks (or any active `MULTITASK` habit with subtasks) → `FULL_SWEEP`
2. At least 2 habits scheduled today → `PERFECT_DAY`
3. Otherwise → `DAILY_MOMENTUM`

| `QuestKind` | Title Pattern | Habit Type | Target Rule | XP | Notes |
| --- | --- | --- | --- | --- | --- |
| `FULL_SWEEP` | `Full Sweep: {habit.name}` | `MULTITASK` (with subtasks) | `habit.subtasks.size` subtasks completed today | **50 XP** | Uses bitmask (`completedSubtaskMask`) to count done subtasks. |
| `PERFECT_DAY` | `Perfect Day` | All scheduled today (`>= 2`) | Count of all habits scheduled today (`ScheduleUtils.isScheduledOn`) | **45 XP** | `QUIT` habits count as done on a day if `date >= createdAt` and not `SLIPPED`. |
| `DAILY_MOMENTUM` | `Check in today` | Any active habit | `1` completed habit today | **40 XP** | Fallback when fewer than 2 habits are scheduled and no multitask habit exists. |
| `QUIT_STAY_STRONG` | *(Reserved in enum)* | `QUIT` | `1` clean day today (`isQuitDayClean`) | — | Defined in `QuestKind` enum and evaluated in `evaluateQuestProgress()`, but **not currently selected** by `buildDailyQuest()`. |

### 1.2 Weekly Quests (`QuestPeriod.WEEKLY`)

Rotation & selection rules:
- Collects distinct `HabitType` values present among active habits (`availableTypes`).
- Selects `chosenType = availableTypes[floorMod(weekStart.toEpochDay(), availableTypes.size)]`.
- Picks a candidate habit of that type: `candidates[floorMod(weekStart.toEpochDay(), candidates.size)]`.
- For `QUIT` and `YES_NO`, alternates between two quest kinds using `floorMod(weekStart.toEpochDay(), 2L) == 0L`.

| `QuestKind` | Title Pattern | Habit Type | Target Rule | XP | Description / Notes |
| --- | --- | --- | --- | --- | --- |
| `VOLUME_RUN` | `Volume Run: {habit.name}` | `MEASURABLE` | `max(1, (targetValue * (weeklyTarget ?: 5)).toInt())` | **90 XP** | Sums `completedValue` across `[weekStart, weekEnd]`. Phrasing via `QuestTextFormatter.formatVolumeGoal()`. |
| `IRON_WILL` | `Iron Will: {habit.name}` | `QUIT` | `2` days | **95 XP** | Counts logs in `[weekStart, weekEnd]` with `QuitDayState.RESISTED`. Alternates with `QUIET_MIND`. |
| `QUIET_MIND` | `Quiet Mind: {habit.name}` | `QUIT` | `5` days | **85 XP** | Counts clean days (`!isBefore(createdAt)` and not `SLIPPED`) from `weekStart` through `min(today, weekEnd)`. |
| `COMBO_WEEK` | `Combo Week: {habit.name}` | `MULTITASK` | `3` Full Sweeps | **100 XP** | Counts logs in `[weekStart, weekEnd]` where every subtask bit is set. |
| `PERFECT_WEEK` | `Perfect Week: {habit.name}` | `YES_NO` | `weeklyTarget ?: scheduledDays.size.coerceAtLeast(1)` | **90 XP** | Counts scheduled days completed in `[weekStart, weekEnd]`. Alternates with `NO_ZERO_DAYS`. |
| `NO_ZERO_DAYS` | `No Zero Days` | `YES_NO` (triggers global check) | `5` active days | **80 XP** | Counts distinct days in `[weekStart, weekEnd]` with **any** habit done. |

### 1.3 Challenge Quests (`QuestPeriod.CHALLENGE`)

Rotation & selection rules:
- Same distinct `HabitType` rotation as Weekly, offset by `+1`:
  `floorMod(weekStart.toEpochDay() + 1L, availableTypes.size)`.
- Picks a candidate habit offset by `+1` as well.
- Uses weekly `periodKey` (`weekStart.toString()`), so Challenge quests expire and roll over with the week.

| `QuestKind` | Title Pattern | Habit Type | Target Rule | XP | Description / Notes |
| --- | --- | --- | --- | --- | --- |
| `STREAK_LADDER` | `Streak Ladder: {habit.name}` | `YES_NO` (or `MULTITASK` with no subtasks) | Next milestone above `max(currentStreak, longestStreak)` from `[3, 5, 7, 14, 30]` (fallback `30`) | **130 XP** | Tracks `currentStreak` via `StreakCalculator.calculateStreaks()`. |
| `CONSISTENCY_RUN` | `Consistency Run: {habit.name}` | `MEASURABLE` | `3` consecutive days | **120 XP** | Counts consecutive days ending today or yesterday where `isCompleted || completedValue >= targetValue`. Uses `QuestTextFormatter.formatNumber()`. |
| `WEAKEST_LINK` | `Weakest Link: {subtaskTitle}` | `MULTITASK` (with subtasks) | `3` days this week | **140 XP** | Looks back 14 days (`today - 13`..`today`) to pick the subtask index with the fewest completions. |
| `CLEAN_MILESTONE` | `Clean Milestone: {habit.name}` | `QUIT` | Next milestone above `max(currentStreak, longestStreak)` from `[3, 7, 14, 30]` (fallback `30`) | **150 XP** | Tracks quit `currentStreak` via `StreakCalculator.calculateQuitStreaks()`. |

### 1.4 Smart Phrasing (`QuestTextFormatter`)

`QuestTextFormatter.formatVolumeGoal(habitName, totalAmount, unit, timeframe = "this week")` inspects the first word of `habitName` against a 20-word `COMMON_VERBS` set (`read`, `run`, `walk`, `write`, `drink`, `meditate`, `study`, `code`, `do`, `practice`, `stretch`, `sleep`, `eat`, `learn`, `cycle`, `swim`, `lift`, `train`, `journal`, `clean`):

| Condition | Example Input | Output |
| --- | --- | --- |
| Starts with verb + has unit | `"Read"`, `100`, `"pages"` | `"Read 100 pages this week"` |
| Noun/phrase + has unit | `"Water"`, `14`, `"liters"` | `"Water: 14 liters this week"` |
| Starts with verb + blank unit | `"Meditate"`, `5`, `""` | `"Meditate 5 times this week"` |
| Noun/phrase + blank unit | `"Pushups"`, `50`, `""` | `"Do 50 pushups this week"` |

`QuestTextFormatter.formatNumber(value)` strips trailing `.0` for whole numbers (when `abs(value) < 1e15`) and trims trailing zeros on decimals.

### 1.5 Quest IDs, Persistence & Auto-Claim on Rollover

- **Deterministic ID format:** `{period}_{kind}_{habitId ?: "all"}_{periodKey}`
  - Daily `periodKey`: `today.toString()` (ISO date)
  - Weekly & Challenge `periodKey`: `weekStart.toString()` (respects user's `weekStartDay`)
- **Snapshot persistence:** `GamificationRepository` serializes the active quest list to JSON (`saved_quests_json`) in DataStore (`gamification_prefs`) alongside `last_daily_key` and `last_weekly_key`.
- **Auto-claim on rollover (`syncAndAutoClaimIfNeeded`):**
  - When `lastDailyKey != dailyKey`, expired `DAILY` quests are re-evaluated against `logs` at their `periodKey` date.
  - When `lastWeeklyKey != weeklyKey`, expired `WEEKLY` and `CHALLENGE` quests are re-evaluated against `logs` at their `periodKey` date.
  - Any expired, unclaimed quest with `progress >= target` is automatically marked claimed, increments `quests_completed_count`, awards `xpReward` (plus any unlocked Streak Shields capped at `MAX_SHIELDS = 3`), and stores a banner message:
    `"Auto-claimed {count} quest(s) (+{xp} XP)!"`

---

## Section 2: Currently Implemented Trophy Badges

Evaluated dynamically by `QuestEngine.evaluateTrophies(...)` across all habits, logs, and `questsCompletedCount`.

| ID | Title | Description / Unlock Condition | Icon Name |
| --- | --- | --- | --- |
| `first_step` | **First Step** | Complete your first habit check-in (`completedLogs.isNotEmpty()`). | `flag` |
| `streak_7` | **7-Day Streak** | Maintain a 7-day longest streak on any habit (includes quit streaks). | `local_fire_department` |
| `streak_30` | **30-Day Legend** | Reach a 30-day longest streak on any habit (includes quit streaks). | `emoji_events` |
| `checkins_100` | **100 Check-Ins** | Complete 100 total habit check-ins (`completedLogs.size >= 100`). | `verified` |
| `iron_will` | **Iron Will** | Resist a craving on a quit habit (`QuitDayState.RESISTED`). | `shield` |
| `full_sweep` | **Full Sweep** | Complete all subtasks of a multitask habit in one day. | `done_all` |
| `perfect_day` | **Perfect Day** | Complete every scheduled habit on a single day (requires `>= 2` scheduled non-archived habits). | `wb_sunny` |
| `quest_hunter` | **Quest Hunter** | Complete 5 quests (`questsCompletedCount >= 5`). | `workspace_premium` |

---

## Section 3: Future Quest Ideas (Not Yet Implemented)

> Backlog of **zero-setup-friction** quest concepts that derive purely from existing habit logs, schedules, timestamps, notes, subtasks, and quit states.

### 3.1 Daily Quests
- [ ] **Early Bird** — *Daily* | Any | Complete any scheduled habit before 9:00 AM (requires check-in timestamp). | *Suggested: 40–55 XP*
- [ ] **Halfway Hero** — *Daily* | `MEASURABLE` | Reach at least 50% of today's target on a measurable habit (great soft nudge for tough days). | *Suggested: 30–40 XP*
- [ ] **Bonus Round** — *Daily* | `MEASURABLE` | Exceed today's target value by at least 20% on a measurable habit. | *Suggested: 50–65 XP*
- [ ] **Quit: Stay Strong** *(wire existing enum)* — *Daily* | `QUIT` | Wire the existing `QuestKind.QUIT_STAY_STRONG` enum into `buildDailyQuest()` to stay clean today. | *Suggested: 40–50 XP*
- [ ] **Note-Taker Reflection** — *Daily* | Any | Add a short note/reflection to any habit log today (if notes are enabled on logs). | *Suggested: 35–45 XP*
- [ ] **Quick Two** — *Daily* | Any (`>= 2` habits) | Complete at least 2 scheduled habits today (middle tier between `DAILY_MOMENTUM` and `PERFECT_DAY`). | *Suggested: 40–50 XP*

### 3.2 Weekly Quests
- [ ] **Weekend Warrior** — *Weekly* | Any | Complete at least 1 scheduled habit on both Saturday and Sunday this week. | *Suggested: 80–95 XP*
- [ ] **Weekday Anchor** — *Weekly* | Any | Hit at least 1 habit every weekday (Mon–Fri) this week. | *Suggested: 85–100 XP*
- [ ] **7-for-7 Sweep** — *Weekly* | All scheduled | Achieve a Perfect Day on 3 separate days within the same week. | *Suggested: 100–120 XP*
- [ ] **Volume Surge** — *Weekly* | `MEASURABLE` | Log 115% of your normal weekly measurable target. | *Suggested: 100–120 XP*
- [ ] **Subtask Sampler** — *Weekly* | `MULTITASK` | Check off every individual subtask at least twice across the week (even without Full Sweeps). | *Suggested: 80–95 XP*

### 3.3 Challenge / Adaptive Quests
- [ ] **Personal Best Beat** — *Challenge* | `MEASURABLE` | Set a new single-day highest `completedValue` on a measurable habit. | *Suggested: 130–160 XP*
- [ ] **Escalating Streak Tiers** — *Challenge* | Any | Extend `STREAK_LADDER` milestones beyond 30 days to include `[45, 60, 90, 180, 365]` with scaled XP rewards. | *Suggested: 150–300 XP*
- [ ] **Comeback Kid** — *Challenge* | Any | After missing a scheduled day, complete the same habit for 3 scheduled days in a row. | *Suggested: 110–140 XP*
- [ ] **Most Neglected Habit** — *Challenge* | Any (lowest 14-day rate) | Pick the active habit with the lowest completion rate in the last 14 days and complete it 3 times this week. | *Suggested: 130–160 XP*
- [ ] **Precision Week** — *Challenge* | `YES_NO` / `MEASURABLE` | Hit 100% completion across all scheduled days for a specific habit without using a Streak Shield. | *Suggested: 140–170 XP*

### 3.4 Cross-Habit / Combo Quests
- [ ] **Multi-Habit Synergy** — *Weekly* | Pair of habits | Complete Habit A and Habit B on the same day, 3 times this week. | *Suggested: 90–115 XP*
- [ ] **Full Roster** — *Weekly* | All active habits (`>= 3`) | Complete every active (non-archived) habit at least once this week. | *Suggested: 95–120 XP*
- [ ] **Stack Master** — *Daily* | Any (`>= 3` habits) | Complete 3 habits in the same morning or evening window. | *Suggested: 55–70 XP*
- [ ] **Double Clean & Build** — *Challenge* | `QUIT` + `YES_NO`/`MEASURABLE` | Stay clean on a quit habit **and** complete a positive habit on the same day for 4 days this week. | *Suggested: 135–160 XP*

### 3.5 Quit & Recovery Quests
- [ ] **Quiet Week (Zero-Craving)** — *Weekly* | `QUIT` | Go all 7 days of the week with zero `SLIPPED` logs (and optionally zero cravings logged). | *Suggested: 110–135 XP*
- [ ] **Bounce Back** — *Challenge* | `QUIT` | After a `SLIPPED` day, log 3 consecutive clean days immediately afterward. | *Suggested: 120–145 XP*
- [ ] **Double Shield** — *Weekly* | `QUIT` | Log `RESISTED` on 2 different quit habits (or 3 times on one quit habit) in a single week. | *Suggested: 100–125 XP*
- [ ] **60 / 90-Day Clean Summit** — *Challenge* | `QUIT` | Extend `CLEAN_MILESTONES` beyond 30 days to `[60, 90, 180, 365]`. | *Suggested: 180–350 XP*

### 3.6 Multitask & Time-Based Quests
- [ ] **Early Bird Subtask** — *Daily* | `MULTITASK` | Complete the first subtask of a multitask habit within 2 hours of waking / before 9:00 AM. | *Suggested: 40–50 XP*
- [ ] **Morning Routine Sweep** — *Daily* | `MULTITASK` | Finish a Full Sweep before 12:00 PM. | *Suggested: 55–70 XP*
- [ ] **Steady Stack** — *Challenge* | `MULTITASK` | Hit at least 2 subtasks (partial sweep) for 5 consecutive days. | *Suggested: 115–135 XP*
- [ ] **Weakest Link Redemption** — *Challenge* | `MULTITASK` | Raise the weakest subtask's weekly completion count from last week by at least +2 days. | *Suggested: 130–155 XP*
