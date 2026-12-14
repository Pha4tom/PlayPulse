# 🎮 PlayPulse

PlayPulse is a custom, on-device Android game launcher and playtime tracker built entirely from scratch. It automatically tracks your gaming sessions system-wide using Android's `UsageStatsManager`, stores them locally in SQLite, and visualizes your habits through a sleek, dark-themed Jetpack Compose dashboard.

## 📱 About the Project
PlayPulse answers the question: *"How much time am I actually spending on my games, and when do I play the most?"*

Unlike commercial trackers that rely on cloud accounts or PC companion apps, PlayPulse runs 100% locally on your tablet. All data stays in a private SQLite database on your device.

## ✨ Features

### 🚀 The Launcher
- **Auto-Detect Games:** Scans installed apps categorized as games and loads their real icons.
- **Manual Management:** Tap the **`+`** button to add any hidden game or emulator. Long-press any game to hide it.
- **Recency Sorting:** Automatically sorts your grid so the most recently played game stays at the top.
- **System Status Monitor:** Live card showing Battery %, Battery Temp, RAM Usage %, and Disk Usage % with danger highlighting.

### 📊 Play Pulse Dashboard
- **Leaderboard Podium:** Top 3 most-played games on a 1st/2nd/3rd podium. Tap any podium card to open its Game Detail screen.
- **All Tracked Games:** A complete scrollable list of every game ever played (even if uninstalled or hidden from the launcher) with total time and session count. Tap any row for full details.
- **Weekly Overview:** Dynamic bar chart that calculates the real last 7 days ending today (e.g., `F, S, S, M, T, W, T`) with staggered rise animations.
- **Session Stats:** Total sessions, average session length, longest single sitting, and daily play streak.
- **Play Clock (24-Hour Radial Chart):** Visualizes playtime distribution across all 24 hours, spreading time accurately across the hours each session covered. Displays a "Player Persona" (e.g., *Night Owl*, *Morning Person*) and 12-hour AM/PM peak hour with percentage.
- **Yearly Heatmap:** GitHub-style 365-day activity grid with 4 levels of purple intensity and a Less/More legend.
- **Achievements (30+ Badges):** Categorized into Time-based, Session-based, Consistency, Game Variety, Milestones, and Rare/Funny badges. Shows live progress (`4 / 5 games`) on locked badges, with a "View All" dialog and interactive info popups.

### 🎮 Game Detail Screen
- Dedicated view for any tracked game (accessible from Podium or All Tracked Games).
- Shows hero icon (with letter fallback if uninstalled), package name, total all-time playtime, total sessions, average session length, and a personal 7-day bar chart.

### 🕵️ System-Wide Tracking Engine (`UsageSyncManager`)
- Monitors Android `UsageEvents` system-wide—tracks games launched outside PlayPulse.
- **Activity-Level Tracking:** Waits until all activities of a game leave the foreground before closing a session.
- **Open Session Rewind:** Rewinds the sync timestamp if a game is still running so active sessions are never truncated.
- **30-Second Merge Gap:** Merges brief interruptions (notification shades, ad screens, popups) into the same session.
- **Midnight Splitting:** Splits sessions crossing `00:00:00` into separate day chunks.
- **Smart Filtering:** Ignores accidental opens under 60 seconds and drops bogus sessions over 12 hours.
- **Safe Database Handling:** No manual `db.close()`, non-destructive `onUpgrade`, and `INSERT OR IGNORE` deduplication.

### ⚙️ Settings & Data Control
- **Export to CSV:** Share or export all recorded sessions as plain text/CSV.
- **Clear All Data:** Wipe playtime history safely with confirmation dialog.

## 🛠️ Tech Stack
- **Language:** 100% Kotlin
- **UI Toolkit:** Jetpack Compose (Material 3) with custom `ImageVector` icons and Canvas charts
- **Local Storage:** Android SQLite (`SQLiteOpenHelper`) & `SharedPreferences`
- **System APIs:** `UsageStatsManager`, `AppOpsManager`, `PackageManager`, `BatteryManager`, `ActivityManager`, `StatFs`
- **Java Time API:** `java.time` (`LocalDate`, `Instant`, `ZoneId`, `ChronoUnit`) natively on API 26+
- **Min SDK:** API 26 (Android 8.0) • **Target SDK:** API 36 (Android 16)

## 📂 Architecture Overview (Modular Files)
- **`Models.kt`**: Data classes (`Game`, `BadgeData` with progress helpers).
- **`Utils.kt`**: Theme colors, duration/12-hour formatters, installed app queries, and `isGame()`.
- **`DatabaseHelper.kt`**: `PlayPulseDatabase` with all SQL queries, hourly time-spreading, session merging, and heatmap aggregation.
- **`UsageSyncManager.kt`**: System-wide `UsageStatsManager` event parser and midnight splitter.
- **`BadgeEngine.kt`**: Evaluates all 30+ badge unlock conditions and progress targets.
- **`UIComponents.kt`**: Reusable UI components (PerformanceCard, WeeklyBarChart, PlayClockCanvas, YearlyHeatmap, BadgesGrid, GameStatRow, dialogs, custom vector icons).
- **`Screens.kt`**: Main screens (`LauncherScreen`, `StatsScreen`, `GameDetailScreen`, `AllBadgesDialog`, `AddGameDialog`, `SettingsDialog`).
- **`MainActivity.kt`**: App entry point, state management, lifecycle sync observer, bottom navigation, and permission handling.

## 🚀 How to Build
This project is built entirely on-device without a PC:
1. Open the project in **[CodeAssist](https://play.google.com/store/apps/details?id=com.tyron.code)** on your Android tablet.
2. Tap **Run** (green play button) to compile, package, and install the APK directly on your device.
3. On first launch, tap **Grant Permission** to enable Usage Access in Android settings.

## 🗺️ Roadmap (To-Do List)
- [ ] **Home Screen Widget:** Show Today's Playtime and current streak directly on the tablet home screen.
- [ ] **Launcher Search & Filter:** Search bar for large game libraries.
- [ ] **Custom Accent Themes:** Settings toggle for Purple, Blue, Green, or Gold themes.
- [ ] **Per-Game Session History:** Scrollable list of individual timestamps inside `GameDetailScreen`.
- [ ] **CSV File Export:** Save `.csv` directly to Downloads instead of share intent only.

## 👤 Author
**Moh (Pha4tom)**
- Built with ❤️ on an Android Tablet.
