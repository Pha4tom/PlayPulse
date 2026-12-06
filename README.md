# 🎮 PlayPulse

PlayPulse is a custom, on-device Android game launcher and playtime tracker built entirely from scratch on an Android tablet. It automatically tracks your gaming sessions, stores them locally, and visualizes your habits through a sleek, dark-themed dashboard.

## 📱 About the Project
PlayPulse was created to answer the question: *"How much time am I actually spending on my games, and when do I play the most?"* 

Unlike other trackers that require complex PC setups or cloud accounts, PlayPulse is built entirely locally using **Kotlin and Jetpack Compose**, ensuring your data stays on your device.

## ✨ Features

### 🚀 The Launcher
- **Auto-Detect Games:** Automatically scans your tablet for installed apps categorized as games and fetches their high-res icons.
- **Manual Management:** Some games don't register correctly with Android. Tap the **`+`** button to manually add any app. 
- **Remove Apps:** Long-press any game in the grid to hide it from your launcher.
- **Session Tracking:** Clicking a game records the exact start time before launching it.

### 📊 Play Pulse Dashboard
- **Today's Playtime:** Instantly see how long you've played today right on the launcher screen.
- **Leaderboard Podium:** A visual 1st, 2nd, and 3rd place podium showing your most-played games.
- **Weekly Bar Chart:** A clean bar chart showing your playtime over the last 7 days.
- **Play Clock:** A circular visual that calculates the peak hour of the day when you game the most.
- **Session Stats:** Tracks your total number of sessions and your longest single sitting.

## 🛠️ Tech Stack
- **Language:** 100% Kotlin
- **UI Toolkit:** Jetpack Compose (Material 3)
- **Local Storage:** Android SQLite (via `SQLiteOpenHelper` for zero-dependency sessions) & `SharedPreferences` (for app lists).
- **Architecture:** Activity lifecycle observation (`LifecycleEventObserver`) to calculate play duration when returning from a game.
- **Minimum SDK:** API 26 (Android 8.0)
- **Target SDK:** API 36 (Android 16)

## 🚀 How to Build
This project is designed to be built entirely on-device without a PC. 
1. Download the source code.
2. Open the project in **[CodeAssist](https://play.google.com/store/apps/details?id=com.tyron.code)** on your Android tablet.
3. Tap **Run** (the green play button) to compile the APK and install it directly to your device.

## 🗺️ Roadmap (To-Do List)
- [ ] **Yearly Heatmap:** Add a GitHub-style contribution graph to visualize playtime over months or a full year.
- [ ] **Extended Icons:** Add the `material-icons-extended` library to swap out the generic "Info" bottom nav icon for a proper Bar Chart icon.
- [ ] **Performance Monitoring:** Add CPU, RAM, and Network usage stats to the dashboard (like OXO Game Launcher).
- [ ] **Achievements & Badges:** Implement a badge system (e.g., "Early Bird", "Night Owl", "Marathon").
- [ ] **Settings Menu:** Make the gear icon work to allow exporting database to CSV, clearing data, and customizing the theme.
- [ ] **Foreground Service Tracking:** Improve tracking so it can detect games launched *outside* of PlayPulse (using `UsageStatsManager`).

## 👤 Author
**Moh (Pha4tom)**
- Built with ❤️ on an Android Tablet.
