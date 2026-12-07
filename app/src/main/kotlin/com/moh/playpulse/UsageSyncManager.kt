package com.moh.playpulse

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.time.Instant
import java.time.ZoneId

class UsageSyncManager(private val context: Context, private val db: PlayPulseDatabase) {

    companion object {
        private const val PREFS = "PlayPulsePrefs"
        private const val KEY_LAST_SYNC = "last_sync_timestamp"

        // New sessions shorter than this are ignored (accidental opens).
        private const val MIN_NEW_SESSION_MS = 60_000L

        // Anything longer than this is treated as a stuck/bogus session and dropped.
        private const val MAX_SESSION_MS = 12 * 60 * 60 * 1000L

        // A game that comes back within this window is the SAME session
        // (activity switches, ad screens, permission popups, etc).
        private const val MERGE_GAP_MS = 30_000L
    }

    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // Call this off the main thread (Dispatchers.IO / a Thread). It does real work.
    @Synchronized
    fun syncData() {
        if (!hasUsagePermission()) return

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastSync = prefs.getLong(KEY_LAST_SYNC, now - 86_400_000L)
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usm.queryEvents(lastSync, now) ?: return
        val event = UsageEvents.Event()

        // isGame() hits PackageManager, so ask once per package per sync.
        val gameCache = HashMap<String, Boolean>()
        fun isGameCached(pkg: String): Boolean = gameCache.getOrPut(pkg) { isGame(context, pkg) }

        // The one game currently in the foreground (if any).
        var curPkg: String? = null
        var curStart = 0L
        // Android reports events per ACTIVITY, not per app. A game with 2 activities
        // is still "in the foreground" until all its activities are gone.
        val curActivities = HashSet<String>()

        fun closeCurrent(endTime: Long) {
            val pkg = curPkg ?: return
            saveSegment(pkg, curStart, endTime)
            curPkg = null
            curActivities.clear()
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val time = event.timeStamp
            val cls = event.className ?: ""

            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (curPkg == pkg) {
                        curActivities.add(cls)
                    } else {
                        closeCurrent(time)
                        if (isGameCached(pkg)) {
                            curPkg = pkg
                            curStart = time
                            curActivities.add(cls)
                        }
                    }
                }
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    if (curPkg == pkg) {
                        curActivities.remove(cls)
                        if (curActivities.isEmpty()) closeCurrent(time)
                    }
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> closeCurrent(time)
            }
        }

        // A game still in the foreground is an OPEN session. Don't save a truncated
        // copy. Rewind the sync point to its start so the next sync re-reads it and
        // saves it once, complete.
        val newLastSync = if (curPkg != null) curStart - 1 else now
        prefs.edit().putLong(KEY_LAST_SYNC, newLastSync).apply()
    }

    // Splits at real local midnights (00:00:00.000) and hands each day-chunk to the DB.
    private fun saveSegment(pkg: String, start: Long, end: Long) {
        val total = end - start
        if (total <= 0 || total > MAX_SESSION_MS) return

        val zone = ZoneId.systemDefault()
        var segStart = start
        while (segStart < end) {
            val nextMidnight = Instant.ofEpochMilli(segStart).atZone(zone)
                .toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val segEnd = minOf(end, nextMidnight)
            db.addOrExtendSession(pkg, segStart, segEnd, MERGE_GAP_MS, MIN_NEW_SESSION_MS)
            segStart = segEnd
        }
    }
}
