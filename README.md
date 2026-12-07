# 🎮 PlayPulse

PlayPulse is a custom, on-device Android game launcher and playtime tracker built entirely from scratch. It automatically tracks your gaming sessions system-wide, stores them locally, and visualizes your habits through a sleek, dark-themed dashboard.

## 📱 About the Project
PlayPulse was created to answer the question: *"How much time am I actually spending on my games, and when do I play the most?"* 

Unlike other trackers that require complex PC setups or cloud accounts, PlayPulse is built entirely locally using **Kotlin and Jetpack Compose**, ensuring your data stays completely private on your device.

## ✨ Features

### 🚀 The Launcher
- **Auto-Detect Games:** Automatically scans your tablet for installed apps categorized as games.
- **Manual Management:** Tap the **`+`** button to manually add any app (like emulators). Long-press any game to hide it.
- **Recency Sorting:** Games automatically sort by the most recently played, keeping your active games at the top.
- **System Monitor:** A live Performance Card shows your Battery %, Battery Temp, RAM Usage, and Storage Space.

### 📊 Play Pulse Dashboard
- **Today's Playtime:** Instantly see how long you've played today.
- **Leaderboard Podium:** A visual 1st, 2nd, and 3rd place podium. **Tap any game on the podium to open its detailed stats.**
- **Weekly Bar Chart:** A clean bar chart showing your playtime over the last 7 days.
- **Session Stats:** Tracks your total sessions, average session length, longest single sitting, and current daily play streak.
- **Play Clock:** A 24-hour radial chart that visualizes exactly when you play, complete with a "Player Persona" (e.g., *Night Owl*, *Morning Person*).

### 🎮 Game Detail Screen
- Tap any game on the Podium to view a dedicated screen for that specific game.
- Tracks all-time playtime, total session count, average session length, and a dedicated 7-day activity chart.

### 🏆 Achievements (Badges)
- **30+ Unique Badges:** Tracks Time-based (Early Bird, Night Owl), Session-based (Marathon, Short & Sweet), Consistency (Streaks, Perfect Week), Variety (Explorer), and Milestones (100 Hours).
- **Progress Tracking:** Locked badges aren't just greyed out; they show exactly how close you are to unlocking them (e.g., `4 / 5 games`).
- **Interactive:** Tap any badge to see its description and unlock status.

### 🕵️ System-Wide Tracking (UsageStatsManager)
- PlayPulse doesn't just track games launched from its own grid. Using Android's native `UsageStatsManager`, it monitors system-wide foreground events. Even if you launch a game from your tablet's home screen, PlayPulse will record it.
- **Smart Edge-Case Handling:** Automatically splits sessions that cross midnight, filters out accidental opens (under 60 seconds), and prevents background "zombie" sessions.

## 🛠️ Tech Stack
- **Language:** 100% Kotlin
- **UI Toolkit:** Jetpack Compose (Material 3) with custom Vector Icons.
- **Local Storage:** Android SQLite (via `SQLiteOpenHelper`) & `SharedPreferences`.
- **System APIs:** `UsageStatsManager`, `AppOpsManager`, `BatteryManager`, `ActivityManager`.

## 📂 Architecture Overview
The project is organized into modular files for maintainability:
- **`Models.kt`**: Data classes (`Game`, `BadgeData`).
- **`Utils.kt`**: Helper functions for formatting time, 12-hour clocks, and fetching installed apps.
- **`DatabaseHelper.kt`**: Contains `PlayPulseDatabase` (all SQLite queries) and `UsageSyncManager` (UsageStats logic).
- **`BadgeEngine.kt`**: The logic center that calculates progress for all 30+ badges based on database stats.
- **`UIComponents.kt`**: Reusable UI elements (PerformanceCard, BadgesGrid, WeeklyBarChart, PlayClockCanvas).
- **`Screens.kt`**: The main screen layouts (LauncherScreen, StatsScreen, GameDetailScreen, Dialogs).
- **`MainActivity.kt`**: The app entry point, state management, and bottom navigation.

## 🚀 How to Build
This project is designed to be built entirely on-device without a PC.
1. Download the source code.
2. Open the project in **[CodeAssist](https://play.google.com/store/apps/details?id=com.tyron.code)** on your Android tablet.
3. Tap **Run** (the green play button) to compile the APK and install it directly to your device.

## 🗺️ Roadmap (To-Do List)
- [ ] **Yearly Heatmap:** Add a GitHub-style contribution graph to visualize playtime over a full year.
- [ ] **Home Screen Widget:** Create an Android widget to show "Today's Playtime" without opening the app.
- [ ] **Search & Filter:** Add a search bar to the Launcher for users with massive game libraries.
- [ ] **Custom Themes:** Add a setting to switch the accent color from Purple to other colors.

## 👤 Author
**Moh (Pha4tom)**
- Built with ❤️ on an Android Tablet.
