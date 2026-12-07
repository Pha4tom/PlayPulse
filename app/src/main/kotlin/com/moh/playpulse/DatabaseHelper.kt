package com.moh.playpulse

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Process
import java.util.Calendar

class PlayPulseDatabase(context: Context) : SQLiteOpenHelper(context, "PlayPulse.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                packageName TEXT,
                startTime INTEGER,
                endTime INTEGER,
                duration INTEGER,
                UNIQUE(packageName, startTime) ON CONFLICT IGNORE
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS sessions")
        onCreate(db)
    }

    fun insertSession(packageName: String, startTime: Long, endTime: Long, duration: Long) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("packageName", packageName)
            put("startTime", startTime)
            put("endTime", endTime)
            put("duration", duration)
        }
        db.insertWithOnConflict("sessions", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        db.close()
    }

    // --- EXISTING QUERIES ---
    fun getTodayPlaytime(): Long {
        val db = this.readableDatabase
        val calendar = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions WHERE startTime >= ?", arrayOf(calendar.timeInMillis.toString()))
        var total = 0L
        if (cursor.moveToFirst()) { total = cursor.getLong(0) }
        cursor.close()
        return total
    }

    fun getPlaytimePerGame(): Map<String, Long> {
        val db = this.readableDatabase
        val map = mutableMapOf<String, Long>()
        val cursor = db.rawQuery("SELECT packageName, SUM(duration) FROM sessions GROUP BY packageName ORDER BY SUM(duration) DESC", null)
        if (cursor.moveToFirst()) { do { map[cursor.getString(0)] = cursor.getLong(1) } while (cursor.moveToNext()) }
        cursor.close()
        return map
    }

    fun getTotalSessionCount(): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM sessions", null)
        var count = 0
        if (cursor.moveToFirst()) { count = cursor.getInt(0) }
        cursor.close()
        return count
    }

    fun getLongestSession(): Long {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT MAX(duration) FROM sessions", null)
        var max = 0L
        if (cursor.moveToFirst()) { max = cursor.getLong(0) }
        cursor.close()
        return max
    }

    fun getPeakPlayHour(): Int {
        val db = this.readableDatabase
        var peak = -1
        val cursor = db.rawQuery("SELECT strftime('%H', startTime / 1000, 'unixepoch', 'localtime') as hour, SUM(duration) as total FROM sessions GROUP BY hour ORDER BY total DESC LIMIT 1", null)
        if (cursor.moveToFirst()) { peak = cursor.getInt(0) }
        cursor.close()
        return peak
    }

    fun getWeeklyPlaytime(): List<Long> {
        val db = this.readableDatabase
        val weekData = mutableListOf<Long>()
        val calendar = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        for (i in 6 downTo 0) {
            val dayCal = calendar.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_YEAR, -i)
            val start = dayCal.timeInMillis
            dayCal.add(Calendar.DAY_OF_YEAR, 1)
            val end = dayCal.timeInMillis - 1
            val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions WHERE startTime >= ? AND startTime <= ?", arrayOf(start.toString(), end.toString()))
            var total = 0L
            if (cursor.moveToFirst()) { total = cursor.getLong(0) }
            cursor.close()
            weekData.add(total)
        }
        return weekData
    }

    fun getAverageSession(): Long {
        val count = getTotalSessionCount()
        if (count == 0) return 0L
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions", null)
        var total = 0L
        if (cursor.moveToFirst()) { total = cursor.getLong(0) }
        cursor.close()
        return total / count
    }

    fun getPlayStreak(): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT DISTINCT strftime('%Y-%m-%d', startTime / 1000, 'unixepoch', 'localtime') as day FROM sessions ORDER BY day DESC", null)
        val days = mutableListOf<String>()
        if (cursor.moveToFirst()) { do { days.add(cursor.getString(0)) } while (cursor.moveToNext()) }
        cursor.close()
        if (days.isEmpty()) return 0

        var streak = 0
        val todayCal = Calendar.getInstance()
        val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val todayStr = format.format(todayCal.time)
        todayCal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = format.format(todayCal.time)
        if (days[0] != todayStr && days[0] != yesterdayStr) return 0
        var checkCal = if (days[0] == todayStr) Calendar.getInstance() else todayCal
        for (day in days) {
            if (day == format.format(checkCal.time)) { streak++; checkCal.add(Calendar.DAY_OF_YEAR, -1) } else { break }
        }
        return streak
    }

    fun getLastPlayedTimes(): Map<String, Long> {
        val db = this.readableDatabase
        val map = mutableMapOf<String, Long>()
        val cursor = db.rawQuery("SELECT packageName, MAX(startTime) FROM sessions GROUP BY packageName", null)
        if (cursor.moveToFirst()) { do { map[cursor.getString(0)] = cursor.getLong(1) } while (cursor.moveToNext()) }
        cursor.close()
        return map
    }

    fun clearAllSessions() {
        val db = this.writableDatabase
        db.execSQL("DELETE FROM sessions")
        db.close()
    }

    fun getAllSessionsForExport(): String {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT packageName, startTime, endTime, duration FROM sessions ORDER BY startTime DESC", null)
        val sb = StringBuilder("Package Name,Start Time,End Time,Duration (ms)\n")
        if (cursor.moveToFirst()) { do { sb.append("${cursor.getString(0)},${cursor.getLong(1)},${cursor.getLong(2)},${cursor.getLong(3)}\n") } while (cursor.moveToNext()) }
        cursor.close()
        return sb.toString()
    }

    fun getHourlyPlaytime(): List<Long> {
        val db = this.readableDatabase
        val hourlyData = MutableList(24) { 0L }
        val cursor = db.rawQuery("SELECT CAST(strftime('%H', startTime / 1000, 'unixepoch', 'localtime') AS INTEGER) as hour, SUM(duration) FROM sessions GROUP BY hour", null)
        if (cursor.moveToFirst()) { do { val h = cursor.getInt(0); if (h in 0..23) hourlyData[h] = cursor.getLong(1) } while (cursor.moveToNext()) }
        cursor.close()
        return hourlyData
    }

    fun getTotalPlaytimeForGame(packageName: String): Long {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions WHERE packageName = ?", arrayOf(packageName))
        var total = 0L; if (cursor.moveToFirst()) { total = cursor.getLong(0) }; cursor.close(); return total
    }

    fun getSessionCountForGame(packageName: String): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM sessions WHERE packageName = ?", arrayOf(packageName))
        var count = 0; if (cursor.moveToFirst()) { count = cursor.getInt(0) }; cursor.close(); return count
    }

    fun getAverageSessionForGame(packageName: String): Long {
        val count = getSessionCountForGame(packageName)
        if (count == 0) return 0L
        return getTotalPlaytimeForGame(packageName) / count
    }

    fun getWeeklyPlaytimeForGame(packageName: String): List<Long> {
        val db = this.readableDatabase
        val weekData = mutableListOf<Long>()
        val calendar = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        for (i in 6 downTo 0) {
            val dayCal = calendar.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_YEAR, -i)
            val start = dayCal.timeInMillis
            dayCal.add(Calendar.DAY_OF_YEAR, 1)
            val end = dayCal.timeInMillis - 1
            val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions WHERE packageName = ? AND startTime >= ? AND startTime <= ?", arrayOf(packageName, start.toString(), end.toString()))
            var total = 0L; if (cursor.moveToFirst()) { total = cursor.getLong(0) }; cursor.close(); weekData.add(total)
        }
        return weekData
    }

    // --- NEW BADGE QUERIES ---
    fun getDistinctDaysCount(): Int {
        val cursor = readableDatabase.rawQuery("SELECT COUNT(DISTINCT strftime('%Y-%m-%d', startTime / 1000, 'unixepoch', 'localtime')) FROM sessions", null)
        var c = 0; if (cursor.moveToFirst()) c = cursor.getInt(0); cursor.close(); return c
    }

    fun getDistinctGamesCount(): Int {
        val cursor = readableDatabase.rawQuery("SELECT COUNT(DISTINCT packageName) FROM sessions", null)
        var c = 0; if (cursor.moveToFirst()) c = cursor.getInt(0); cursor.close(); return c
    }

    fun getMaxSessionsInSingleDay(): Int {
        val cursor = readableDatabase.rawQuery("SELECT COUNT(*) as c FROM sessions GROUP BY strftime('%Y-%m-%d', startTime / 1000, 'unixepoch', 'localtime') ORDER BY c DESC LIMIT 1", null)
        var c = 0; if (cursor.moveToFirst()) c = cursor.getInt(0); cursor.close(); return c
    }

    fun getShortSessionsCount(minutes: Int): Int {
        val cursor = readableDatabase.rawQuery("SELECT COUNT(*) FROM sessions WHERE duration < ?", arrayOf((minutes * 60 * 1000).toString()))
        var c = 0; if (cursor.moveToFirst()) c = cursor.getInt(0); cursor.close(); return c
    }

    fun getEarliestSessionTime(): Long {
        val cursor = readableDatabase.rawQuery("SELECT MIN(startTime) FROM sessions", null)
        var t = 0L; if (cursor.moveToFirst()) t = cursor.getLong(0); cursor.close(); return t
    }
}

// --- SYNC MANAGER ---
class UsageSyncManager(private val context: Context, private val db: PlayPulseDatabase) {
    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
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
                    activeSessions.forEach { (activePkg, startTime) -> processAndSaveSession(activePkg, startTime, time) }
                    activeSessions.clear()
                    if (isGame(context, pkg)) activeSessions[pkg] = time
                }
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val startTime = activeSessions.remove(pkg)
                    if (startTime != null) processAndSaveSession(pkg, startTime, time)
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    activeSessions.forEach { (activePkg, startTime) -> processAndSaveSession(activePkg, startTime, time) }
                    activeSessions.clear()
                }
            }
            lastEventTime = time
        }
        activeSessions.forEach { (pkg, startTime) -> processAndSaveSession(pkg, startTime, currentTime) }
        prefs.edit().putLong("last_sync_timestamp", currentTime).apply()
    }

    private fun processAndSaveSession(packageName: String, startTime: Long, endTime: Long) {
        val duration = endTime - startTime
        if (duration < 60000 || duration > 4 * 60 * 60 * 1000) return // 1 min to 4 hours
        val startCal = Calendar.getInstance().apply { timeInMillis = startTime }
        val endCal = Calendar.getInstance().apply { timeInMillis = endTime }
        if (startCal.get(Calendar.DAY_OF_YEAR) == endCal.get(Calendar.DAY_OF_YEAR)) {
            db.insertSession(packageName, startTime, endTime, duration)
        } else {
            val midnightCal = startCal.clone() as Calendar
            midnightCal.set(Calendar.HOUR_OF_DAY, 23); midnightCal.set(Calendar.MINUTE, 59); midnightCal.set(Calendar.SECOND, 59)
            val midnight = midnightCal.timeInMillis
            if ((midnight - startTime) >= 60000) db.insertSession(packageName, startTime, midnight, midnight - startTime)
            if ((endTime - (midnight + 1)) >= 60000) db.insertSession(packageName, midnight + 1, endTime, endTime - (midnight + 1))
        }
    }
}