package com.moh.playpulse

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate

val SettingsIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Settings", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19.14f, 12.94f); curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
            curveTo(19.2f, 11.67f, 19.18f, 11.36f, 19.13f, 11.06f); lineTo(21.1f, 9.52f)
            curveTo(21.28f, 9.38f, 21.33f, 9.12f, 21.21f, 8.91f); lineTo(19.34f, 5.67f)
            curveTo(19.22f, 5.46f, 18.97f, 5.38f, 18.75f, 5.46f); lineTo(16.42f, 6.4f)
            curveTo(15.91f, 6.01f, 15.35f, 5.69f, 14.75f, 5.44f); lineTo(14.4f, 2.97f)
            curveTo(14.36f, 2.73f, 14.16f, 2.55f, 13.92f, 2.55f); lineTo(10.08f, 2.55f)
            curveTo(9.84f, 2.55f, 9.65f, 2.73f, 9.61f, 2.97f); lineTo(9.26f, 5.44f)
            curveTo(8.66f, 5.69f, 8.1f, 6.01f, 7.59f, 6.4f); lineTo(5.26f, 5.46f)
            curveTo(5.04f, 5.38f, 4.79f, 5.46f, 4.67f, 5.67f); lineTo(2.8f, 8.91f)
            curveTo(2.67f, 9.12f, 2.73f, 9.38f, 2.91f, 9.52f); lineTo(4.88f, 11.06f)
            curveTo(4.83f, 11.36f, 4.8f, 11.67f, 4.8f, 12f); curveTo(4.8f, 12.33f, 4.82f, 12.64f, 4.87f, 12.94f)
            lineTo(2.9f, 14.48f); curveTo(2.72f, 14.62f, 2.67f, 14.88f, 2.79f, 15.09f); lineTo(4.66f, 18.33f)
            curveTo(4.78f, 18.54f, 5.03f, 18.62f, 5.25f, 18.54f); lineTo(7.58f, 17.6f)
            curveTo(8.09f, 17.99f, 8.65f, 18.31f, 9.25f, 18.56f); lineTo(9.6f, 21.03f)
            curveTo(9.64f, 21.27f, 9.84f, 21.45f, 10.08f, 21.45f); lineTo(13.92f, 21.45f)
            curveTo(14.16f, 21.45f, 14.35f, 21.27f, 14.39f, 21.03f); lineTo(14.74f, 18.56f)
            curveTo(15.34f, 18.31f, 15.9f, 17.99f, 16.41f, 17.6f); lineTo(18.74f, 18.54f)
            curveTo(18.96f, 18.62f, 19.21f, 18.54f, 19.33f, 18.33f); lineTo(21.2f, 15.09f)
            curveTo(21.33f, 14.88f, 21.28f, 14.62f, 21.1f, 14.48f); lineTo(19.14f, 12.94f); close()
            moveTo(12f, 15.6f); curveTo(10.02f, 15.6f, 8.4f, 13.98f, 8.4f, 12f)
            curveTo(8.4f, 10.02f, 10.02f, 8.4f, 12f, 8.4f); curveTo(13.98f, 8.4f, 15.6f, 10.02f, 15.6f, 12f)
            curveTo(15.6f, 13.98f, 13.98f, 15.6f, 12f, 15.6f); close()
        }
    }.build()
}

@Composable
fun GameIconFallback(name: String, size: Dp = 56.dp, shape: RoundedCornerShape = RoundedCornerShape(16.dp)) {
    Box(
        modifier = Modifier.size(size).clip(shape)
            .background(AccentPurple.copy(alpha = 0.25f))
            .border(1.dp, AccentPurple.copy(alpha = 0.5f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.take(1).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * 0.4f).sp
        )
    }
}

@Composable
fun PerformanceCard() {
    val context = LocalContext.current
    var batteryLevel by remember { mutableStateOf(0) }
    var batteryTemp by remember { mutableStateOf(0f) }
    var ramUsed by remember { mutableStateOf(0L) }
    var totalRam by remember { mutableStateOf(0L) }
    var storageUsed by remember { mutableStateOf(0L) }
    var totalStorage by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            batteryLevel = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryTemp = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            ramUsed = mi.totalMem - mi.availMem
            totalRam = mi.totalMem

            val stat = StatFs(Environment.getDataDirectory().path)
            val blockSize = stat.blockSizeLong
            totalStorage = stat.blockCountLong * blockSize
            val availableBlocks = stat.availableBlocksLong
            storageUsed = totalStorage - (availableBlocks * blockSize)

            delay(3000)
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(SettingsIcon, null, tint = AccentPurple, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("SYSTEM STATUS", color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PerfStat("BATTERY", "$batteryLevel%", batteryLevel < 20)
                PerfStat("TEMP", "${batteryTemp.toInt()}°C", batteryTemp > 40f)
                val ramPercent = if (totalRam > 0) (ramUsed * 100 / totalRam) else 0
                PerfStat("RAM", "$ramPercent%", ramPercent > 85)
                val storagePercent = if (totalStorage > 0) (storageUsed * 100 / totalStorage) else 0
                PerfStat("DISK", "$storagePercent%", storagePercent > 90)
            }
        }
    }
}

@Composable
fun PerfStat(label: String, value: String, isDanger: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = if (isDanger) DangerRed else Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun TodayStatsCard(playtimeMs: Long) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }
    val animatedMs by animateFloatAsState(targetValue = if (isVisible) playtimeMs.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "today")
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Today's Playtime", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(formatDuration(animatedMs.toLong()), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCard(game: Game, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Image(bitmap = game.icon, contentDescription = game.name, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).border(1.dp, SurfaceBorder, RoundedCornerShape(20.dp)))
        Spacer(modifier = Modifier.height(8.dp))
        Text(game.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
fun GameStatRow(game: Game?, packageName: String, totalMs: Long, sessions: Int, onClick: () -> Unit) {
    val displayName = game?.name ?: packageName.substringAfterLast('.')
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (game != null) {
            Image(
                bitmap = game.icon,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp))
            )
        } else {
            GameIconFallback(name = displayName, size = 44.dp, shape = RoundedCornerShape(12.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$sessions session${if (sessions == 1) "" else "s"}", color = Color.Gray, fontSize = 12.sp)
        }
        Text(formatDuration(totalMs), color = AccentPurple, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
    }
}

@Composable
fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, color = Color.DarkGray, fontSize = 11.sp)
        }
    }
}

@Composable
fun SectionHeader(subtitle: String, title: String) {
    Text(subtitle, color = AccentPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    Spacer(modifier = Modifier.height(4.dp))
    Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
fun WeeklyBarChart(weeklyPlaytime: List<Long>, isVisible: Boolean) {
    val days = remember {
        val today = LocalDate.now()
        (6 downTo 0).map { i -> today.minusDays(i.toLong()).dayOfWeek.name.take(1) }
    }
    val maxPlaytime = weeklyPlaytime.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column {
        Row(modifier = Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            weeklyPlaytime.forEachIndexed { index, playtime ->
                val targetHeight = (150.dp * (playtime.toFloat() / maxPlaytime.toFloat())).coerceAtLeast(6.dp)
                val animatedHeight by animateDpAsState(targetValue = if (isVisible) targetHeight else 0.dp, animationSpec = tween(800, delayMillis = index * 50, easing = FastOutSlowInEasing), label = "barHeight")
                val animatedPlaytime by animateFloatAsState(targetValue = if (isVisible) playtime.toFloat() else 0f, animationSpec = tween(800, delayMillis = index * 50), label = "barText")
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (playtime > 0) { Text(formatDuration(animatedPlaytime.toLong()), color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 8.dp)) }
                    Box(modifier = Modifier.fillMaxWidth().height(animatedHeight).clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).background(if (index == 6) GoldAccent else AccentPurple))
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            days.forEachIndexed { index, day ->
                Text(day, color = if (index == 6) GoldAccent else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun PlayClockCanvas(hourlyPlaytime: List<Long>, peakHour: Int, isVisible: Boolean) {
    val animatedProgress by animateFloatAsState(targetValue = if (isVisible) 1f else 0f, animationSpec = tween(1200, easing = FastOutSlowInEasing), label = "clockProgress")
    val maxPlaytime = hourlyPlaytime.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Canvas(modifier = Modifier.size(160.dp)) {
        val center = this.center
        val maxRadius = size.minDimension / 2 - 8.dp.toPx()
        val minRadius = maxRadius * 0.4f
        for (i in 0..23) {
            val playtime = hourlyPlaytime.getOrElse(i) { 0L }
            val fraction = playtime.toFloat() / maxPlaytime.toFloat()
            val barLength = (maxRadius - minRadius) * fraction * animatedProgress
            val angleDegrees = (i * 15f) - 90f
            val angleRad = Math.toRadians(angleDegrees.toDouble())
            val startX = center.x + (minRadius * Math.cos(angleRad)).toFloat()
            val startY = center.y + (minRadius * Math.sin(angleRad)).toFloat()
            val endX = center.x + ((minRadius + barLength) * Math.cos(angleRad)).toFloat()
            val endY = center.y + ((minRadius + barLength) * Math.sin(angleRad)).toFloat()
            val isPeak = i == peakHour
            val barColor = when { isPeak -> GoldAccent; fraction > 0.1f -> AccentPurple; else -> SurfaceBorder }
            if (playtime == 0L) {
                drawCircle(color = SurfaceBorder, radius = 3.dp.toPx(), center = Offset(startX, startY))
            } else {
                drawLine(color = barColor, start = Offset(startX, startY), end = Offset(endX, endY), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun YearlyHeatmap(heatmapData: Map<String, Long>) {
    val today = LocalDate.now()
    var startDate = today.minusYears(1)
    while (startDate.dayOfWeek != DayOfWeek.MONDAY) startDate = startDate.minusDays(1)

    val maxPlaytime = heatmapData.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val weeks = mutableListOf<List<LocalDate>>()
    var currentDate = startDate
    while (!currentDate.isAfter(today)) {
        val week = mutableListOf<LocalDate>()
        for (i in 0..6) {
            week.add(currentDate)
            currentDate = currentDate.plusDays(1)
        }
        weeks.add(week)
    }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weeks.forEach { week ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { date ->
                    val isFuture = date.isAfter(today)
                    val playtime = heatmapData[date.toString()] ?: 0L
                    val color = when {
                        isFuture -> Color.Transparent
                        playtime == 0L -> SurfaceBorder
                        else -> {
                            val intensity = playtime.toFloat() / maxPlaytime.toFloat()
                            when {
                                intensity > 0.75f -> AccentPurple
                                intensity > 0.4f -> AccentPurple.copy(alpha = 0.7f)
                                intensity > 0.15f -> AccentPurple.copy(alpha = 0.4f)
                                else -> AccentPurple.copy(alpha = 0.2f)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp))
                            .background(color)
                            .border(1.dp, BgDark, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun BadgesGrid(badges: List<BadgeData>, onBadgeClick: (BadgeData) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3), modifier = Modifier.fillMaxWidth().height(320.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(badges) { badge ->
            Card(
                colors = CardDefaults.cardColors(containerColor = if (badge.isUnlocked) AccentPurple.copy(alpha = 0.15f) else SurfaceDark),
                border = BorderStroke(1.dp, if (badge.isUnlocked) AccentPurple.copy(alpha = 0.5f) else SurfaceBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.clickable { onBadgeClick(badge) }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    Icon(imageVector = badge.icon, contentDescription = badge.name, tint = if (badge.isUnlocked) Color.White else Color.DarkGray, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(badge.name, color = if (badge.isUnlocked) Color.White else Color.Gray, fontSize = 10.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!badge.isUnlocked && badge.targetProgress > 1) {
                        Text(badge.progressString, color = AccentPurple, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun BadgeInfoDialog(badge: BadgeData, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(badge.icon, contentDescription = null, tint = if (badge.isUnlocked) AccentPurple else Color.Gray, modifier = Modifier.size(48.dp)) },
        title = { Text(badge.name, color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(badge.description, color = Color.LightGray, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))
                Surface(color = if (badge.isUnlocked) AccentPurple.copy(alpha = 0.2f) else SurfaceBorder, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = if (badge.isUnlocked) "✓ Unlocked" else "🔒 ${badge.progressString}",
                        color = if (badge.isUnlocked) Color(0xFF4CAF50) else Color.Gray,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) } },
        containerColor = SurfaceDark
    )
}