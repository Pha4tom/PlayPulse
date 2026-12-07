package com.moh.playpulse

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

object BadgeEngine {
    fun getBadges(db: PlayPulseDatabase, totalSessions: Int, playStreak: Int, longestSession: Long, maxHour: Int, distinctGames: Int, totalTimeMs: Long, hourlyPlaytime: List<Long>): List<BadgeData> {
        val badges = mutableListOf<BadgeData>()
        
        val distinctDays = db.getDistinctDaysCount()
        val shortSessions10 = db.getShortSessionsCount(10)
        val shortSessions5 = db.getShortSessionsCount(5)
        val maxInDay = db.getMaxSessionsInSingleDay()
        val firstTime = db.getEarliestSessionTime()
        val daysSinceFirst = if (firstTime > 0) ((System.currentTimeMillis() - firstTime) / (1000 * 60 * 60 * 24)).toInt() else 0
        
        // Helper for time-based checks
        fun playedInWindow(start: Int, end: Int): Boolean {
            for (i in start..end) { if (hourlyPlaytime.getOrElse(i) { 0L } > 0) return true }
            return false
        }

        // 1. Time-based
        badges.add(BadgeData("early_bird", Icons.Default.Notifications, "Early Bird", "Play before 8:00 AM", playedInWindow(0, 7), if (playedInWindow(0,7)) 1 else 0, 1))
        badges.add(BadgeData("morning", Icons.Default.WbSunny, "Morning Player", "Play between 8–11 AM", playedInWindow(8, 11), if (playedInWindow(8,11)) 1 else 0, 1))
        badges.add(BadgeData("sunset", Icons.Default.Brightness4, "Sunset Gamer", "Play between 5–7 PM", playedInWindow(17, 19), if (playedInWindow(17,19)) 1 else 0, 1))
        badges.add(BadgeData("night_owl", Icons.Default.NightsStay, "Night Owl", "Play after 10 PM", playedInWindow(22, 23), if (playedInWindow(22,23)) 1 else 0, 1))
        badges.add(BadgeData("midnight", Icons.Default.Bedtime, "Midnight Gamer", "Play after 12 AM", playedInWindow(0, 0), if (playedInWindow(0,0)) 1 else 0, 1))

        // 2. Session-based
        badges.add(BadgeData("short_sweet", Icons.Default.Timer, "Short & Sweet", "Finish 5 sessions under 10 min", shortSessions10 >= 5, shortSessions10, 5))
        badges.add(BadgeData("marathon", Icons.Default.DirectionsRun, "Marathon", "One session over 1 hour", longestSession >= 3600000, if (longestSession >= 3600000) 1 else 0, 1))
        badges.add(BadgeData("iron_will", Icons.Default.Shield, "Iron Will", "One session over 2 hours", longestSession >= 7200000, if (longestSession >= 7200000) 1 else 0, 1))
        badges.add(BadgeData("light_touch", Icons.Default.TouchApp, "Light Touch", "5 sessions under 5 min", shortSessions5 >= 5, shortSessions5, 5))

        // 3. Consistency
        badges.add(BadgeData("streak_3", Icons.Default.Whatshot, "On a Streak", "Play 3 days in a row", playStreak >= 3, playStreak, 3))
        badges.add(BadgeData("streak_7", Icons.Default.DateRange, "Week Warrior", "Play 7 days in a row", playStreak >= 7, playStreak, 7))
        badges.add(BadgeData("monthly", Icons.Default.CalendarMonth, "Monthly Regular", "Play on 20 different days in a month", distinctDays >= 20, distinctDays, 20))
        badges.add(BadgeData("dedicated", Icons.Default.Star, "Dedicated", "Play on 30 different days", distinctDays >= 30, distinctDays, 30))

        // 4. Game Variety
        badges.add(BadgeData("explorer", Icons.Default.Explore, "Explorer", "Play 5 different games", distinctGames >= 5, distinctGames, 5))
        badges.add(BadgeData("world_tour", Icons.Default.Public, "World Tour", "Play 10 different games", distinctGames >= 10, distinctGames, 10))
        badges.add(BadgeData("first_contact", Icons.Default.FiberNew, "First Contact", "Launch a game you've never played before", totalSessions >= 1, if (totalSessions > 0) 1 else 0, 1))

        // 5. Milestones
        badges.add(BadgeData("first_session", Icons.Default.PlayArrow, "First Session", "Record your first session", totalSessions >= 1, if (totalSessions > 0) 1 else 0, 1))
        badges.add(BadgeData("sessions_10", Icons.Default.SportsEsports, "Getting Started", "10 total sessions", totalSessions >= 10, totalSessions, 10))
        badges.add(BadgeData("sessions_100", Icons.Default.Whatshot, "100 Sessions", "100 total sessions", totalSessions >= 100, totalSessions, 100))
        
        val hours10 = 36000000L
        val hours100 = 360000000L
        badges.add(BadgeData("time_10h", Icons.Default.AccessTime, "Time Well Spent", "10 total hours", totalTimeMs >= hours10, (totalTimeMs / 3600000).toInt(), 10))
        badges.add(BadgeData("time_100h", Icons.Default.HourglassBottom, "Day One Hundred", "100 total hours", totalTimeMs >= hours100, (totalTimeMs / 3600000).toInt(), 100))
        badges.add(BadgeData("days_100", Icons.Default.LooksOne, "Century", "100 days with at least one session", distinctDays >= 100, distinctDays, 100))
        badges.add(BadgeData("veteran", Icons.Default.MilitaryTech, "Veteran", "1 year since first recorded session", daysSinceFirst >= 365, daysSinceFirst, 365))

        // 6. Funny / Rare
        badges.add(BadgeData("grind", Icons.Default.FitnessCenter, "The Grind Never Ends", "5+ sessions in one day", maxInDay >= 5, maxInDay, 5))
        badges.add(BadgeData("last_game", Icons.Default.Nightlight, "Last Game, I Swear", "Start a session after 11 PM", playedInWindow(23, 23), if (playedInWindow(23,23)) 1 else 0, 1))

        return badges
    }
}