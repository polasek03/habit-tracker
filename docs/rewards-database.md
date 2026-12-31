---
title: Rewards, XP & Rank Database
description: Reference documentation for Habit Tracker's XP progression, rank unlocks, Streak Shield mechanics, and future reward backlog.
tags:
  - habit-tracker
  - gamification
  - rewards
  - ranks
status: active
---

# Rewards, XP & Rank Database

> **Note:** Reference documentation for Habit Tracker's XP progression, rank unlocks, Streak Shield mechanics, and future reward backlog.
> Related: [Quests Database](./quests-database.md)

Source files:
- `domain/model/GamificationModels.kt`
- `domain/logic/RankCalculator.kt`
- `data/preferences/GamificationRepository.kt`

---

## Section 1: Currently Implemented XP & Rank System

### 1.1 Level XP Formula

Implemented in `RankCalculator.xpRequiredForLevel(level)`:

```text
xpRequiredForLevel(level) = 100 + (level - 1) * 50
```

Where `level` is clamped to `>= 1`. Total XP accumulates continuously and `RankCalculator.calculateRank(totalXp)` subtracts each level's requirement in a loop to compute `level`, `xpIntoLevel`, `xpForNextLevel`, and the `nextUnlock`.

### 1.2 XP Earn Sources

All XP additions flow through `GamificationRepository`:
- **Habit check-ins** via `addXp(delta)` (ignores `delta <= 0`).
- **Manual quest claims** via `claimQuest(questId, xpReward)` (idempotent per `questId`; also increments `quests_completed_count`).
- **Auto-claimed expired quests** via `syncAndAutoClaimIfNeeded(...)` on day/week rollover (awards full `xpReward` for any expired quest where `progress >= target`).

Current quest XP rewards (see [Quests Database](./quests-database.md) for full breakdown):
- **Daily quests:** `40–50 XP` (`DAILY_MOMENTUM` 40, `PERFECT_DAY` 45, `FULL_SWEEP` 50)
- **Weekly quests:** `80–100 XP` (`NO_ZERO_DAYS` 80, `QUIET_MIND` 85, `VOLUME_RUN` 90, `PERFECT_WEEK` 90, `IRON_WILL` 95, `COMBO_WEEK` 100)
- **Challenge quests:** `120–150 XP` (`CONSISTENCY_RUN` 120, `STREAK_LADDER` 130, `WEAKEST_LINK` 140, `CLEAN_MILESTONE` 150)

### 1.3 Levels, Titles & Cumulative XP

| Level | Rank Title | XP for Next Level | Cumulative XP to Reach Level | Rank Unlock |
| --- | --- | --- | --- | --- |
| **1** | `Starter` | 100 XP | 0 XP | — *(starts with 1 Streak Shield)* |
| **2** | `Apprentice` | 150 XP | 100 XP | **Cyber Neon Theme** |
| **3** | `Builder` | 200 XP | 250 XP | **+1 Streak Shield** |
| **4** | `Consistent` | 250 XP | 450 XP | **Diamond Heatmap Cells** |
| **5** | `Focused` | 300 XP | 700 XP | **Sakura Theme** |
| **6** | `Disciplined` | 350 XP | 1,000 XP | **+1 Streak Shield** |
| **7** | `Resilient` | 400 XP | 1,350 XP | **Oceanic Theme** |
| **8** | `Master` | 450 XP | 1,750 XP | **Monochrome Ink Theme** |
| **9** | `Unstoppable` | 500 XP | 2,200 XP | — |
| **10** | `Unstoppable` | 550 XP | 2,700 XP | **+1 Streak Shield** |
| **11+** | `Unstoppable` | `100 + (lv - 1) * 50` | continues scaling | — *(no unlocks defined after Lv. 10)* |

### 1.4 Rank Unlock Table (`RankCalculator.unlocks`)

| Level | Reward Title | `grantsShield` | Category |
| --- | --- | --- | --- |
| **Lv. 2** | Cyber Neon Theme | `false` | Theme |
| **Lv. 3** | +1 Streak Shield | `true` | Utility |
| **Lv. 4** | Diamond Heatmap Cells | `false` | Heatmap Cosmetic |
| **Lv. 5** | Sakura Theme | `false` | Theme |
| **Lv. 6** | +1 Streak Shield | `true` | Utility |
| **Lv. 7** | Oceanic Theme | `false` | Theme |
| **Lv. 8** | Monochrome Ink Theme | `false` | Theme |
| **Lv. 10** | +1 Streak Shield | `true` | Utility |

### 1.5 Streak Shield Mechanics

Implemented in `GamificationRepository` and `RankCalculator`:
- **Starting count:** Users start with **1** Streak Shield (`streakShields = 1` default in `GamificationRecord` / DataStore).
- **Maximum cap:** `MAX_SHIELDS = 3`. Any shields earned beyond 3 are clamped via `.coerceAtMost(MAX_SHIELDS)`.
- **Earning shields:** Whenever XP gain causes a level-up across one or more shield-granting levels (`Lv. 3`, `Lv. 6`, `Lv. 10`), `RankCalculator.shieldsGrantedBetween(oldLevel, newLevel)` grants the exact number of crossed shields.
- **Consuming a shield:** `consumeStreakShield()` decrements the count by `1` (returns `true` if a shield was available and consumed, `false` otherwise) to protect a missed yesterday on a streak.

---

## Section 2: Future Reward Ideas (Not Yet Implemented)

> Backlog of cosmetic, functional, and prestige rewards to expand progression beyond Lv. 10 and deepen long-term motivation.

### 2.1 Visual & Cosmetics
- [ ] **Additional Themes**
  - *Solarized Dark / Light* — Classic low-contrast dev palette.
  - *Dracula* — High-contrast violet/pink dark theme.
  - *Retro Terminal* — Phosphor green/amber monospace-inspired aesthetic.
  - *Gold Prestige* — Deep charcoal with metallic gold accents (Lv. 12+ candidate).
  - *Forest Sage* — Calm organic green earth tones.
- [ ] **Heatmap Cell Shapes** *(beyond `Diamond`)*
  - *Hexagon* — Honeycomb grid texture.
  - *Star* — 5-point or 4-point sparkle cells for completed days.
  - *Heart* — Warm rounded heart cells (pairs nicely with health/self-care habits).
  - *Pill / Capsule* — Connected horizontal streak bands.
- [ ] **Custom Heatmap Color Gradients** — Multi-stop intensity ramps (e.g., Sunset, Aurora, Lava, Matcha) independent of app theme.
- [ ] **Alternate App Icons** — Unlockable launcher icons matching unlocked themes (Cyber Neon, Sakura, Oceanic, Monochrome Ink, Gold).
- [ ] **Extra Habit Icon Packs** — Specialized icon sets (Fitness, Reading/Study, Mindfulness, Finance, Creative).
- [ ] **Completion Confetti, Sound & Haptic Packs** — Optional celebration styles (Minimal Pop, Arcade Chime, Zen Bell, Fireworks burst).
- [ ] **Custom Widget Styles** — Transparent glass, neon border, compact dot-matrix, and dark AMOLED home screen widget variants.

### 2.2 Functional & Utility
- [ ] **Recurring Streak Shield Refills** — Earn +1 Streak Shield every 2–3 levels past Lv. 10 (or via a monthly perfect-week milestone), with optional higher cap (e.g., `MAX_SHIELDS = 5`).
- [ ] **Weekend Rest Pass** — Automatically pauses streak loss for 1 scheduled Saturday/Sunday without spending a Streak Shield.
- [ ] **Quest Reroll Token** — 1 token per week (or earned at higher ranks) to swap an active Weekly or Challenge quest for a different candidate.
- [ ] **Double-XP Boost Day** — Consumable 24-hour buff (e.g., 2× check-in XP) awarded for completing all 3 quests in a week.
- [ ] **Extra Quest Slot** — Unlock a 2nd concurrent Daily or Challenge quest slot at high ranks (e.g., Lv. 12 or Lv. 15).
- [ ] **Custom Streak Milestone Alerts** — Unlock configurable celebration reminders at custom day counts (e.g., 21, 50, 100, 365 days).

### 2.3 Prestige & Mastery (Lv. 11+)
- [ ] **Custom Rank Titles** — Replace the repeated `Unstoppable` title at Lv. 11+ with new tiers (e.g., *Mythic*, *Grandmaster*, *Legend*, *Titan*, *Ascended*) or allow players to equip unlocked vanity titles.
- [ ] **Prestige Borders & Badges on Rank Card** — Animated or metallic avatar/rank card frames unlocked every 5 levels (Bronze, Silver, Gold, Diamond, Cosmic).
- [ ] **Year-in-Review / Deep Analytics Unlock** — Annual summary card, day-of-week heat distribution, habit correlation insights, and exportable poster view.
- [ ] **Habit-Specific Mastery Medals** — Per-habit Bronze (30d), Silver (90d), Gold (180d), and Platinum (365d) medals displayed right on each habit detail screen.
- [ ] **Trophy Case Themes / Display Shelves** — Visual showcase layouts for unlocked `TrophyBadge` items.
