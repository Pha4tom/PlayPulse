package com.moh.playpulse

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar

class PlayPulseDatabase(context: Context) : SQLiteOpenHelper(context, "PlayPulse.db", null, 3) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                packageName TEXT,
                startTime INTEGER,
                endTime INTEGER,
                duration INTEGER,
                UNIQUE(packageName, startTime) ON CONFLICT IGNORE
            )
            """.trimIndent()
        )
    }

    // NEVER drop the table here. Your history is the whole point of the app.
    // To change the schema, bump the version in the constructor and add a step:
    // if (oldVersion < 4) db.execSQL("ALTER TABLE sessions ADD COLUMN ...")
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    }

    // NOTE: no db.close() anywhere. SQLiteOpenHelper manages one shared connection.
    fun insertSession(packageName: String, startTime: Long, endTime: Long, duration: Long) {
        val values = ContentValues().apply {
            put("packageName", packageName)
            put("startTime", startTime)
            put("endTime", endTime)
            put("duration", duration)
        }
        writableDatabase.insertWithOnConflict("sessions", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    private fun localDate(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

    @Synchronized
    fun addOrExtendSession(packageName: String, start: Long, end: Long, mergeGapMs: Long, minNewMs: Long) {
        if (end <= start) return
        val db = writableDatabase
        var lastId = -1L
        var lastStart = 0L
        var lastEnd = 0L
        db.rawQuery(
            "SELECT id, startTime, endTime FROM sessions WHERE packageName = ? ORDER BY startTime DESC LIMIT 1",
            arrayOf(packageName)
        ).use { c ->
            if (c.moveToFirst()) {
                lastId = c.getLong(0); lastStart = c.getLong(1); lastEnd = c.getLong(2)
            }
        }

        if (lastId != -1L && start >= lastStart && start <= lastEnd + mergeGapMs &&
            localDate(lastStart) == localDate(start)
        ) {
            val newEnd = maxOf(lastEnd, end)
            if (newEnd == lastEnd) return
            val v = ContentValues().apply {
                put("endTime", newEnd)
                put("duration", newEnd - lastStart)
            }
            db.update("sessions", v, "id = ?", arrayOf(lastId.toString()))
            return
        }

        if (end - start < minNewMs) return
        insertSession(packageName, start, end, end - start)
    }

    // --- QUERIES ---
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
        val map = linkedMapOf<String, Long>()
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

    fun getHourlyPlaytime(): List<Long> {
        val hourly = MutableList(24) { 0L }
        val zone = ZoneId.systemDefault()
        readableDatabase.rawQuery("SELECT startTime, endTime FROM sessions", null).use { c ->
            while (c.moveToNext()) {
                var t = c.getLong(0)
                val end = c.getLong(1)
                while (t < end) {
                    val z = Instant.ofEpochMilli(t).atZone(zone)
                    val nextHour = z.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant().toEpochMilli()
                    val segEnd = minOf(end, nextHour)
                    hourly[z.hour] = hourly[z.hour] + (segEnd - t)
                    t = segEnd
                }
            }
        }
        return hourly
    }

    fun getPeakPlayHour(): Int {
        val hourly = getHourlyPlaytime()
        var bestHour = -1
        var bestValue = 0L
        for (h in 0..23) {
            if (hourly[h] > bestValue) { bestValue = hourly[h]; bestHour = h }
        }
        return bestHour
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
        val checkCal = if (days[0] == todayStr) Calendar.getInstance() else todayCal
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
        writableDatabase.execSQL("DELETE FROM sessions")
    }

    fun getAllSessionsForExport(): String {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT packageName, startTime, endTime, duration FROM sessions ORDER BY startTime DESC", null)
        val sb = StringBuilder("Package Name,Start Time,End Time,Duration (ms)\n")
        if (cursor.moveToFirst()) { do { sb.append("${cursor.getString(0)},${cursor.getLong(1)},${cursor.getLong(2)},${cursor.getLong(3)}\n") } while (cursor.moveToNext()) }
        cursor.close()
        return sb.toString()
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

    // --- BADGE QUERIES ---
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

    // --- NEW: YEARLY HEATMAP ---
    fun getYearlyHeatmapData(): Map<String, Long> {
        val db = this.readableDatabase
        val map = mutableMapOf<String, Long>()
        val cursor = db.rawQuery(
            "SELECT strftime('%Y-%m-%d', startTime / 1000, 'unixepoch', 'localtime') as day, SUM(duration) " +
            "FROM sessions GROUP BY day", null
        )
        if (cursor.moveToFirst()) {
            do { map[cursor.getString(0)] = cursor.getLong(1) } while (cursor.moveToNext())
        }
        cursor.close()
        return map
    }
}