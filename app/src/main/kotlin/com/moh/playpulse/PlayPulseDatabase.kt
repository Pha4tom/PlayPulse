package com.moh.playpulse

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Calendar

class PlayPulseDatabase(context: Context) : SQLiteOpenHelper(context, "PlayPulse.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                packageName TEXT,
                startTime INTEGER,
                endTime INTEGER,
                duration INTEGER
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS sessions")
        onCreate(db)
    }

    fun saveSession(packageName: String, startTime: Long, endTime: Long, duration: Long) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("packageName", packageName)
            put("startTime", startTime)
            put("endTime", endTime)
            put("duration", duration)
        }
        db.insert("sessions", null, values)
        db.close()
    }

    fun getTodayPlaytime(): Long {
        val db = this.readableDatabase
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis

        val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions WHERE startTime >= ?", arrayOf(startOfDay.toString()))
        var totalDuration = 0L
        if (cursor.moveToFirst()) {
            totalDuration = cursor.getLong(0)
        }
        cursor.close()
        return totalDuration
    }

    fun getPlaytimePerGame(): Map<String, Long> {
        val db = this.readableDatabase
        val map = mutableMapOf<String, Long>()
        val cursor = db.rawQuery("SELECT packageName, SUM(duration) FROM sessions GROUP BY packageName ORDER BY SUM(duration) DESC", null)
        if (cursor.moveToFirst()) {
            do {
                val pkg = cursor.getString(0)
                val totalDuration = cursor.getLong(1)
                map[pkg] = totalDuration
            } while (cursor.moveToNext())
        }
        cursor.close()
        return map
    }

    fun getTotalSessionCount(): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM sessions", null)
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count
    }

    fun getLongestSession(): Long {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT MAX(duration) FROM sessions", null)
        var maxDuration = 0L
        if (cursor.moveToFirst()) {
            maxDuration = cursor.getLong(0)
        }
        cursor.close()
        return maxDuration
    }

    fun getPeakPlayHour(): Int {
        val db = this.readableDatabase
        var peakHour = -1

        val cursor = db.rawQuery(
            "SELECT strftime('%H', startTime / 1000, 'unixepoch', 'localtime') as hour, SUM(duration) as total_duration " +
            "FROM sessions GROUP BY hour ORDER BY total_duration DESC LIMIT 1", 
            null
        )
        
        if (cursor.moveToFirst()) {
            peakHour = cursor.getInt(0)
        }
        cursor.close()
        return peakHour
    }

    fun getWeeklyPlaytime(): List<Long> {
        val db = this.readableDatabase
        val weekData = mutableListOf<Long>()
        val calendar = Calendar.getInstance()
        
        // Start at midnight today
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        for (i in 6 downTo 0) {
            val dayCal = calendar.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_YEAR, -i)
            val startOfDay = dayCal.timeInMillis
            
            dayCal.add(Calendar.DAY_OF_YEAR, 1)
            val endOfDay = dayCal.timeInMillis - 1
            
            val cursor = db.rawQuery("SELECT SUM(duration) FROM sessions WHERE startTime >= ? AND startTime <= ?", arrayOf(startOfDay.toString(), endOfDay.toString()))
            var total = 0L
            if (cursor.moveToFirst()) {
                total = cursor.getLong(0)
            }
            cursor.close()
            weekData.add(total)
        }
        return weekData
    }
}