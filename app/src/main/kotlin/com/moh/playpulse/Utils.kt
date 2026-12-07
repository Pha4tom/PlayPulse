package com.moh.playpulse

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// --- COLOR PALETTE ---
val BgDark = Color(0xFF0F0F13)
val SurfaceDark = Color(0xFF1C1B22)
val SurfaceBorder = Color(0xFF333138)
val AccentPurple = Color(0xFF8A64D6)
val GoldAccent = Color(0xFFFFD700)
val DangerRed = Color(0xFFE53935)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0m"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = (ms / (1000 * 60 * 60))
    return if (hours > 0) "${hours}h ${minutes}m" else if (minutes > 0) "${minutes}m ${seconds}s" else "${seconds}s"
}

fun formatHour(hour: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$displayHour:00 $amPm"
}

fun getAllLaunchableApps(context: Context): List<Game> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    return pm.queryIntentActivities(intent, 0).mapNotNull { info ->
        val appInfo = info.activityInfo.applicationInfo
        Game(pm.getApplicationLabel(appInfo).toString(), appInfo.packageName, appInfo.loadIcon(pm).toBitmap(144, 144).asImageBitmap())
    }.distinctBy { it.packageName }.sortedBy { it.name }
}

fun isGame(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getApplicationInfo(packageName, 0).category == android.content.pm.ApplicationInfo.CATEGORY_GAME
    } catch (e: Exception) { false }
}