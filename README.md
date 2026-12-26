# Habit Tracker

A minimalist, 100% local native Android habit tracker built with **Kotlin**, **Jetpack Compose**, and **Material 3** — designed around **GitHub-style contribution heatmaps**, fast daily check-ins, and zero bloat.

---

## Features

- **Daily Check-Ins (Today Tab)**
  - Habits grouped into **Scheduled today** and **Not scheduled today**, with an animated progress summary card.
  - Create & edit habits with name, optional description, custom weekday schedules (*Every day*, *Weekdays*, *Weekends*, or individual days `M–S`), **16 color presets**, and **20 custom Material icons**.
  - Drag-to-reorder habits directly on the Today screen (persisted in Room).
  - Instant **Archive** with **Undo** snackbar and **Delete** confirmation dialog.
  - Subtle haptic feedback on check-ins and reordering.
- **GitHub-Style Contribution Heatmaps (Stats Tab)**
  - Overall **All Habits** 52-week contribution heatmap with a 5-level intensity scale (`Less … More`) and yearly check-in count.
  - Per-habit 52-week heatmaps rendered on a single hardware-accelerated `Canvas` for smooth scrolling.
  - Top-right quick square checkmark button on each heatmap card for instant today toggling.
  - Tap any heatmap to open a month-by-month **interactive calendar** to toggle past days and watch streaks update live.
- **Habit Detail Screen**
  - Tap any habit card on the Today tab for its dedicated detail view: quick check-in button, 4-metric summary (`Current Streak`, `Best Streak`, `30-Day Rate`, `Total Check-ins`), clickable contribution heatmap, 6-month hardware-accelerated Canvas bar chart, recent check-in history, and quick Edit / Archive / Delete actions.
- **Smart Reminders & Notifications**
  - Per-habit reminder times powered by `AlarmManager` (uses exact alarms when available, gracefully falls back to `setAndAllowWhileIdle`).
  - Automatically skips notifications if the habit is already completed today and reschedules the next valid weekday.
  - Direct **"Mark Done"** action button inside notifications.
  - Automatically restores active alarms after device reboot or app update (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`).
- **Home Screen Widget (Jetpack Glance)**
  - Resizable checklist widget displaying today's scheduled habits with one-tap checkmarks.
  - Automatically refreshes whenever data changes inside the app, from the widget, or from a notification action.
- **Settings & Local Backup**
  - Theme mode (`System` / `Light` / `Dark`) + optional Material You dynamic color (Android 12+).
  - Configurable week start day (`Monday` / `Sunday`), synced across heatmaps and calendars.
  - 100% offline **JSON export/import** via Android's Storage Access Framework (no storage permissions required), with automatic habit ID remapping and reminder rescheduling.

> **Active Development Branches**
> Newer features — including measurable/numeric habits, flexible weekly goals (*X times/week*), check-in notes, 5 live theme presets, a configurable single-habit heatmap widget, and the bottom-bar-free dashboard redesign — are being developed on feature branches (such as `feat/ui-redesign`) pending pull request review.

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin `2.2.10` |
| **Build Tools** | Android Gradle Plugin `9.5.3` (built-in Kotlin), Gradle `9.6.0`, KSP2 `2.3.16` |
| **SDK** | Min SDK `26` (Android 8.0), Compile & Target SDK `37` |
| **UI** | Jetpack Compose (BOM `2026.02.01`), Material 3, Material Icons Extended, Navigation Compose `2.10.2` |
| **Storage** | Room `2.8.5` (SQLite), Jetpack DataStore Preferences `1.3.0` |
| **Widget** | Jetpack Glance `1.2.0` (`glance-appwidget` + `glance-material3`) |
| **Async** | Kotlin Coroutines & Flow `1.10.2`, Lifecycle Compose `2.11.1` |
| **Testing** | JUnit 4, `kotlinx-coroutines-test`, `org.json` |

---

## Architecture

The project follows **MVVM + Unidirectional Data Flow** with manual dependency injection (`AppContainer` initialized in `HabitTrackerApplication`):

```text
app/src/main/java/com/example/habit_tracker/
├── data/
│   ├── backup/         # Versioned JSON serializer & import/export manager
│   ├── local/          # Room database, entities, and DAOs
│   ├── mapper/         # Entity <-> domain mappers
│   ├── preferences/    # Jetpack DataStore user preferences
│   ├── reminder/       # AlarmManager scheduler, NotificationHelper & receivers
│   └── repository/     # HabitRepository interface & Room-backed implementation
├── di/                 # Lightweight manual DI container (AppContainer)
├── domain/
│   ├── logic/          # Pure Kotlin logic: ScheduleUtils, StreakCalculator,
│   │                   # HeatmapCalculator, MonthlyStatsCalculator, ReminderTimeCalculator
│   └── model/          # Habit, HabitLog, HabitType, UserPreferences
├── ui/
│   ├── navigation/     # Compose navigation destinations
│   ├── screens/
│   │   ├── detail/     # Habit detail screen, ViewModel & MonthlyBarChart
│   │   ├── settings/   # Settings & JSON backup/restore
│   │   ├── stats/      # Overall & per-habit heatmaps + interactive calendar sheet
│   │   └── today/      # Daily checklist, reordering, add/edit & archived sheets
│   └── theme/          # Material 3 palette, heatmap color tokens & HabitIcons
└── widget/             # Jetpack Glance home screen checklist widget
```

All core business logic in `domain/logic/` is pure Kotlin with zero Android dependencies and covered by fast JVM unit tests.

---

## Getting Started

### Prerequisites
- **Android Studio** (latest stable supporting AGP `9.5.x` / SDK `37`)
- **JDK 11+** (bundled with Android Studio)
- An Android device or emulator running **API 26 (Android 8.0) or higher**

### Build & Run
1. Clone the repository:
   ```bash
   git clone https://github.com/polasek03/habit-tracker.git
   ```
2. Open the `habit-tracker` directory in **Android Studio** and let Gradle sync.
3. Select a device/emulator and click **Run**.

### Run Unit Tests
From the project root:
```powershell
.\gradlew.bat testDebugUnitTest
```

### Build APKs
```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
```

---

## Privacy

All habit data, completion history, and preferences stay **100% locally on your device**. There are no accounts, ads, analytics, or network calls.

## License

No license is currently specified — all rights reserved by the author.
