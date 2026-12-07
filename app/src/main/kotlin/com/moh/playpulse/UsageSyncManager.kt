package com.moh.playpulse

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.util.Calendar

class UsageSyncManager(private val context: Context, private val db: PlayPulseDatabase) {

    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun syncData() {
        if (!hasUsagePermission()) return

        val prefs = context.getSharedPreferences("PlayPulsePrefs", Context.MODE_PRIVATE)
        val lastSyncTime = prefs.getLong("last_sync_timestamp", System.currentTimeMillis() - 86400000L)
        val currentTime = System.currentTimeMillis()

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usageStatsManager.queryEvents(lastSyncTime, currentTime)
        
        val activeSessions = mutableMapOf<String, Long>()
        val event = UsageEvents.Event()
        var lastEventTime = lastSyncTime

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName
            val time = event.timeStamp

            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    // ANY app coming to the foreground means the previous game session must end
                    activeSessions.forEach { (activePkg, startTime) ->
                        processAndSaveSession(activePkg, startTime, time)
                    }
                    activeSessions.clear()
                    
                    // If the new foreground app is a game, start tracking it
                    if (isGame(context, pkg)) {
                        activeSessions[pkg] = time
                    }
                }
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    // If a game explicitly goes to background, close it
                    val startTime = activeSessions.remove(pkg)
                    if (startTime != null) {
                        processAndSaveSession(pkg, startTime, time)
                    }
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    // Screen turned off, close all active games
                    activeSessions.forEach { (activePkg, startTime) ->
                        processAndSaveSession(activePkg, startTime, time)
                    }
                    activeSessions.clear()
                }
            }
            lastEventTime = time
        }

        // Close any dangling sessions with the current time (in case app was just killed)
        activeSessions.forEach { (pkg, startTime) ->
            processAndSaveSession(pkg, startTime, currentTime)
        }

        prefs.edit().putLong("last_sync_timestamp", currentTime).apply()
    }

    private fun processAndSaveSession(packageName: String, startTime: Long, endTime: Long) {
        val duration = endTime - startTime
        
        // 1. Minimum session length: 60 seconds
        if (duration < 60000) return 
        
        // 2. Sanity Cap: Ignore any session longer than 4 hours (prevents background running bugs)
        if (duration > 4 * 60 * 60 * 1000) return

        // 3. Handle Midnight Splitting
        val startCal = Calendar.getInstance().apply { timeInMillis = startTime }
        val endCal = Calendar.getInstance().apply { timeInMillis = endTime }

        if (startCal.get(Calendar.DAY_OF_YEAR) == endCal.get(Calendar.DAY_OF_YEAR)) {
            db.insertSession(packageName, startTime, endTime, duration)
        } else {
            val midnightCal = startCal.clone() as Calendar
            midnightCal.set(Calendar.HOUR_OF_DAY, 23)
            midnightCal.set(Calendar.MINUTE, 59)
            midnightCal.set(Calendar.SECOND, 59)
            midnightCal.set(Calendar.MILLISECOND, 999)
            val midnight = midnightCal.timeInMillis

            val part1Duration = midnight - startTime
            if (part1Duration >= 60000) {
                db.insertSession(packageName, startTime, midnight, part1Duration)
            }

            val part2Start = midnight + 1
            val part2Duration = endTime - part2Start
            if (part2Duration >= 60000) {
                db.insertSession(packageName, part2Start, endTime, part2Duration)
            }
        }
    }
}