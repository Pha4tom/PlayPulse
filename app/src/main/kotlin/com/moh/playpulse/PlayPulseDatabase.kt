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

    // Saves a completed session to the database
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

    // Calculates total playtime since midnight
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
}