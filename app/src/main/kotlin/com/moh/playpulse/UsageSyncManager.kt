package com.moh.playpulse

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.util.Calendar

class UsageSyncManager(private val context: Context, private val db: PlayPulseDatabase) {

    // Check if we have permission to read usage stats
    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // Main function to sync data
    fun syncData() {
        if (!hasUsagePermission()) return

        val prefs = context.getSharedPreferences("PlayPulsePrefs", Context.MODE_PRIVATE)
        // Default to syncing the last 24 hours if never synced before
        val lastSyncTime = prefs.getLong("last_sync_timestamp", System.currentTimeMillis() - 86400000L)
        val currentTime = System.currentTimeMillis()

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usageStatsManager.queryEvents(lastSyncTime, currentTime)
        
        // Map to track when a game was opened
        val activeSessions = mutableMapOf<String, Long>()
        val event = UsageEvents.Event()
        var lastEventTime = lastSyncTime

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName
            val time = event.timeStamp

            // Only track installed games
            if (!isGame(context, pkg)) continue

            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    // If another game was open, close it implicitly
                    activeSessions.forEach { (activePkg, startTime) ->
                        processAndSaveSession(activePkg, startTime, time)
                    }
                    activeSessions.clear()
                    activeSessions[pkg] = time
                }
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val startTime = activeSessions.remove(pkg)
                    if (startTime != null) {
                        processAndSaveSession(pkg, startTime, time)
                    }
                }
            }
            lastEventTime = time
        }

        // Close any dangling sessions with the current time (in case app was killed)
        activeSessions.forEach { (pkg, startTime) ->
            processAndSaveSession(pkg, startTime, lastEventTime)
        }

        // Save the sync timestamp
        prefs.edit().putLong("last_sync_timestamp", currentTime).apply()
    }

    private fun processAndSaveSession(packageName: String, startTime: Long, endTime: Long) {
        val duration = endTime - startTime
        // Minimum session length: 60 seconds (60000ms)
        if (duration < 60000) return 

        // Check if session crosses midnight
        val startCal = Calendar.getInstance().apply { timeInMillis = startTime }
        val endCal = Calendar.getInstance().apply { timeInMillis = endTime }

        if (startCal.get(Calendar.DAY_OF_YEAR) == endCal.get(Calendar.DAY_OF_YEAR)) {
            // Normal session
            db.insertSession(packageName, startTime, endTime, duration)
        } else {
            // Crosses midnight: Split it
            val midnightCal = startCal.clone() as Calendar
            midnightCal.set(Calendar.HOUR_OF_DAY, 23)
            midnightCal.set(Calendar.MINUTE, 59)
            midnightCal.set(Calendar.SECOND, 59)
            midnightCal.set(Calendar.MILLISECOND, 999)
            val midnight = midnightCal.timeInMillis

            // Part 1: Start to Midnight
            val part1Duration = midnight - startTime
            if (part1Duration >= 60000) {
                db.insertSession(packageName, startTime, midnight, part1Duration)
            }

            // Part 2: Midnight to End
            val part2Start = midnight + 1
            val part2Duration = endTime - part2Start
            if (part2Duration >= 60000) {
                db.insertSession(packageName, part2Start, endTime, part2Duration)
            }
        }
    }
}