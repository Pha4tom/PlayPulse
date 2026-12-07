# 🎮 PlayPulse

PlayPulse is a custom, on-device Android game launcher and playtime tracker built entirely from scratch. It automatically tracks your gaming sessions system-wide, stores them locally, and visualizes your habits through a sleek, dark-themed dashboard.

## 📱 About the Project
PlayPulse was created to answer the question: *"How much time am I actually spending on my games, and when do I play the most?"* 

Unlike other trackers that require complex PC setups or cloud accounts, PlayPulse is built entirely locally using **Kotlin and Jetpack Compose**, ensuring your data stays on your device. 

## ✨ Features

### 🚀 The Launcher
- **Auto-Detect Games:** Automatically scans your tablet for installed apps categorized as games.
- **Manual Management:** Tap the **`+`** button to manually add any app (like emulators or games Android doesn't recognize). Long-press any game to hide it from your launcher.
- **Session Tracking:** Clicking a game launches it instantly. Tracking is handled automatically in the background.

### 📊 Play Pulse Dashboard
- **Today's Playtime:** Instantly see how long you've played today right on the launcher screen.
- **Leaderboard Podium:** A visual 1st, 2nd, and 3rd place podium showing your most-played games.
- **Weekly Bar Chart:** A clean bar chart showing your playtime over the last 7 days.
- **Play Clock:** A circular visual that calculates the peak hour of the day when you game the most.
- **Session Stats:** Tracks your total number of sessions, average session length, longest single sitting, and your current daily play streak.
- **Weekly Badges:** Unlockable badges for hitting milestones (e.g., "Marathon" for playing over an hour, "On a Streak" for playing 3 days in a row).

### 🕵️ System-Wide Tracking (UsageStatsManager)
- PlayPulse doesn't just track games launched from its own grid. Using Android's native `UsageStatsManager`, it monitors system-wide foreground events. Even if you launch a game from your tablet's home screen, PlayPulse will still record the session.

## 🛠️ Tech Stack
- **Language:** 100% Kotlin
- **UI Toolkit:** Jetpack Compose (Material 3)
- **Local Storage:** Android SQLite (via `SQLiteOpenHelper`) & `SharedPreferences`
- **System APIs:** `UsageStatsManager`, `AppOpsManager`, `PackageManager`

## 🗺️ Roadmap (To-Do List)
- [ ] **Yearly Heatmap:** Add a GitHub-style contribution graph to visualize playtime over a full year.
- [ ] **Extended Icons:** Add the `material-icons-extended` library to swap out the generic "Info" bottom nav icon for a proper Bar Chart icon.
- [ ] **Performance Monitoring:** Add CPU, RAM, and Network usage stats to the dashboard.
- [ ] **Settings Menu:** Make the gear icon work to allow exporting the database to CSV, clearing data, and customizing the theme.

## 👤 Author
**Moh (Pha4tom)**
- Built with ❤️ on an Android Tablet.
