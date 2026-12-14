package com.moh.playpulse

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherScreen(
    modifier: Modifier = Modifier,
    installedGames: List<Game>,
    todayPlaytime: Long,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onGameClick: (Game) -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onGameLongClick: (Game) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("PlayPulse", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = Color.White) },
            actions = { IconButton(onClick = onSettingsClick) { Icon(SettingsIcon, "Settings", tint = Color.Gray) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark)
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 80.dp),
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (!hasPermission) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AccentPurple.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, AccentPurple.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, null, tint = AccentPurple)
                                Spacer(Modifier.width(8.dp))
                                Text("Enable Automatic Tracking", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Grant Usage Access permission so PlayPulse can track your playtime automatically.", color = Color.LightGray, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onRequestPermission, colors = ButtonDefaults.buttonColors(containerColor = AccentPurple), shape = RoundedCornerShape(12.dp)) {
                                Text("Grant Permission")
                            }
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { PerformanceCard() }
            item(span = { GridItemSpan(maxLineSpan) }) { TodayStatsCard(todayPlaytime) }

            items(installedGames, key = { it.packageName }) { game ->
                GameCard(game, onClick = { onGameClick(game) }, onLongClick = { onGameLongClick(game) })
            }

            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clickable { onAddClick() }) {
                    Box(
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp))
                            .background(SurfaceDark).border(1.dp, SurfaceBorder, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, "Add App", tint = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(game: Game?, packageName: String, db: PlayPulseDatabase, onBack: () -> Unit) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }

    val displayName = game?.name ?: packageName.substringAfterLast('.')
    val totalTime = remember(packageName) { db.getTotalPlaytimeForGame(packageName) }
    val sessionCount = remember(packageName) { db.getSessionCountForGame(packageName) }
    val avgTime = remember(packageName) { db.getAverageSessionForGame(packageName) }
    val weeklyTime = remember(packageName) { db.getWeeklyPlaytimeForGame(packageName) }

    val animatedTotal by animateFloatAsState(targetValue = if (isVisible) totalTime.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "total")
    val animatedSessions by animateFloatAsState(targetValue = if (isVisible) sessionCount.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "sessions")
    val animatedAvg by animateFloatAsState(targetValue = if (isVisible) avgTime.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "avg")

    Column(modifier = Modifier.fillMaxSize().background(BgDark).verticalScroll(rememberScrollState())) {
        TopAppBar(
            title = { Text(displayName, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark)
        )
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (game != null) {
                Image(bitmap = game.icon, contentDescription = displayName, modifier = Modifier.size(120.dp).clip(RoundedCornerShape(24.dp)).border(2.dp, SurfaceBorder, RoundedCornerShape(24.dp)))
            } else {
                GameIconFallback(name = displayName, size = 120.dp, shape = RoundedCornerShape(24.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(packageName, color = Color.DarkGray, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Total Time", formatDuration(animatedTotal.toLong()), "All time", Modifier.weight(1f))
                StatCard("Sessions", "${animatedSessions.toInt()}", "Total played", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Average", formatDuration(animatedAvg.toLong()), "Per session", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(32.dp))
            SectionHeader("LAST 7 DAYS", "Recent activity")
            Spacer(modifier = Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) { WeeklyBarChart(weeklyTime, isVisible) }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    playtimePerGame: Map<String, Long>,
    installedGames: List<Game>,
    allApps: List<Game>,
    totalSessions: Int,
    longestSession: Long,
    avgSession: Long,
    playStreak: Int,
    peakHour: Int,
    weeklyPlaytime: List<Long>,
    hourlyPlaytime: List<Long>,
    distinctGames: Int,
    db: PlayPulseDatabase,
    onGameClick: (String) -> Unit
) {
    var selectedBadge by remember { mutableStateOf<BadgeData?>(null) }
    var showAllBadges by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }

    val knownGames = remember(installedGames, allApps) { (installedGames + allApps).distinctBy { it.packageName } }
    val heatmapData = remember(playtimePerGame, db) { db.getYearlyHeatmapData() }
    val sessionCounts = remember(playtimePerGame, db) { playtimePerGame.keys.associateWith { db.getSessionCountForGame(it) } }
    val totalTimeMs = hourlyPlaytime.sum()
    val allBadges = remember(db, totalSessions, playStreak, longestSession, peakHour, distinctGames, totalTimeMs, hourlyPlaytime) {
        BadgeEngine.getBadges(db, totalSessions, playStreak, longestSession, peakHour, distinctGames, totalTimeMs, hourlyPlaytime)
    }

    if (selectedBadge != null) {
        BadgeInfoDialog(badge = selectedBadge!!, onDismiss = { selectedBadge = null })
    } else if (showAllBadges) {
        AllBadgesDialog(badges = allBadges, onDismiss = { showAllBadges = false }, onBadgeClick = { selectedBadge = it })
    }

    val animatedTotalSessions by animateFloatAsState(targetValue = if (isVisible) totalSessions.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "sessions")
    val animatedAvgSession by animateFloatAsState(targetValue = if (isVisible) avgSession.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "avg")
    val animatedLongest by animateFloatAsState(targetValue = if (isVisible) longestSession.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "longest")
    val animatedStreak by animateFloatAsState(targetValue = if (isVisible) playStreak.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "streak")

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopAppBar(title = { Text("Play Pulse", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = Color.White) }, colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark))
        Column(modifier = Modifier.padding(16.dp)) {

            SectionHeader("LEADERBOARD OF YOU", "Your podium")
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                if (playtimePerGame.size >= 2) {
                    val pkg = playtimePerGame.keys.elementAt(1)
                    PodiumCard(Modifier.weight(1f), knownGames, pkg, playtimePerGame[pkg] ?: 0L, "2ND", 120.dp, isVisible) { onGameClick(pkg) }
                } else { Spacer(Modifier.weight(1f)) }
                if (playtimePerGame.isNotEmpty()) {
                    val pkg = playtimePerGame.keys.elementAt(0)
                    PodiumCard(Modifier.weight(1f), knownGames, pkg, playtimePerGame[pkg] ?: 0L, "1ST", 160.dp, isVisible) { onGameClick(pkg) }
                }
                if (playtimePerGame.size >= 3) {
                    val pkg = playtimePerGame.keys.elementAt(2)
                    PodiumCard(Modifier.weight(1f), knownGames, pkg, playtimePerGame[pkg] ?: 0L, "3RD", 100.dp, isVisible) { onGameClick(pkg) }
                } else { Spacer(Modifier.weight(1f)) }
            }

            Spacer(modifier = Modifier.height(40.dp))
            SectionHeader("ALL TRACKED GAMES", "Your games")
            Spacer(modifier = Modifier.height(16.dp))
            if (playtimePerGame.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("No sessions recorded yet.", color = Color.Gray, modifier = Modifier.padding(20.dp))
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        playtimePerGame.entries.forEachIndexed { index, entry ->
                            val pkg = entry.key
                            val total = entry.value
                            val game = knownGames.find { it.packageName == pkg }
                            GameStatRow(
                                game = game,
                                packageName = pkg,
                                totalMs = total,
                                sessions = sessionCounts[pkg] ?: 0,
                                onClick = { onGameClick(pkg) }
                            )
                            if (index < playtimePerGame.size - 1) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(SurfaceBorder))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
            SectionHeader("PLAYED THIS WEEK", "Weekly overview")
            Spacer(modifier = Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) { WeeklyBarChart(weeklyPlaytime, isVisible) }
            }

            Spacer(modifier = Modifier.height(40.dp))
            SectionHeader("SESSION STATS", "Session stats")
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Sessions", "${animatedTotalSessions.toInt()}", "Total played", Modifier.weight(1f))
                StatCard("Average session", formatDuration(animatedAvgSession.toLong()), "Quick rounds", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Longest session", formatDuration(animatedLongest.toLong()), "Single sitting", Modifier.weight(1f))
                StatCard("Play streak", "${animatedStreak.toInt()} days", "Keep it going! 🔥", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(40.dp))
            SectionHeader("WHEN YOU PLAY", "Play clock")
            Spacer(modifier = Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayClockCanvas(hourlyPlaytime, peakHour, isVisible)
                    Spacer(modifier = Modifier.width(24.dp))
                    Column {
                        if (peakHour != -1) {
                            val persona = when (peakHour) {
                                in 0..5 -> "Night Owl 🦉"
                                in 6..11 -> "Morning Person 🌅"
                                in 12..17 -> "Afternoon Gamer ☀️"
                                else -> "Evening Player 🌙"
                            }
                            val peakMs = hourlyPlaytime.getOrElse(peakHour) { 0L }
                            val totalMs = hourlyPlaytime.sum()
                            val percent = if (totalMs > 0) (peakMs.toFloat() / totalMs.toFloat() * 100).toInt() else 0
                            Text(persona, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Peak Hour", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(formatHour(peakHour), color = AccentPurple, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$percent% of your playtime happens in this window.", color = Color.LightGray, fontSize = 12.sp)
                        } else {
                            Text("Not enough data yet to calculate your play clock.", color = Color.Gray)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
            SectionHeader("YEARLY ACTIVITY", "Playtime heatmap")
            Spacer(modifier = Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    YearlyHeatmap(heatmapData)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        Text("Less", color = Color.Gray, fontSize = 10.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(modifier = Modifier.size(10.dp).background(SurfaceBorder, RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(modifier = Modifier.size(10.dp).background(AccentPurple.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(modifier = Modifier.size(10.dp).background(AccentPurple.copy(alpha = 0.7f), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(modifier = Modifier.size(10.dp).background(AccentPurple, RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("More", color = Color.Gray, fontSize = 10.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("BADGES", "Achievements")
                Text(
                    text = "View All (${allBadges.count { it.isUnlocked }}/${allBadges.size})",
                    color = AccentPurple,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { showAllBadges = true }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            BadgesGrid(badges = allBadges.take(9), onBadgeClick = { selectedBadge = it })

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun AllBadgesDialog(badges: List<BadgeData>, onDismiss: () -> Unit, onBadgeClick: (BadgeData) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("All Achievements (${badges.count { it.isUnlocked }}/${badges.size})", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) } },
        containerColor = SurfaceDark
    )
}

@Composable
fun PodiumCard(modifier: Modifier = Modifier, games: List<Game>, packageName: String, duration: Long, rank: String, height: Dp, isVisible: Boolean, onClick: () -> Unit) {
    val game = games.find { it.packageName == packageName }
    val displayName = game?.name ?: packageName.substringAfterLast('.')
    val animatedDuration by animateFloatAsState(targetValue = if (isVisible) duration.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "podiumDuration")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth().clickable { onClick() }) {
        if (game != null) {
            Image(bitmap = game.icon, contentDescription = null, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)))
        } else {
            GameIconFallback(name = displayName, size = 56.dp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(displayName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(formatDuration(animatedDuration.toLong()), color = AccentPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(if (rank == "1ST") AccentPurple.copy(alpha = 0.3f) else SurfaceDark)
                .border(1.dp, if (rank == "1ST") AccentPurple.copy(alpha = 0.5f) else SurfaceBorder, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            Text(rank, color = if (rank == "1ST") GoldAccent else Color.Gray, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
fun AddGameDialog(allApps: List<Game>, currentGames: List<Game>, onDismiss: () -> Unit, onAppSelected: (Game) -> Unit) {
    val availableApps = allApps.filter { app -> currentGames.none { it.packageName == app.packageName } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add App", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            if (availableApps.isEmpty()) {
                Text("All installed apps are already in your launcher.", color = Color.Gray)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(availableApps) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onAppSelected(app) }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(bitmap = app.icon, contentDescription = app.name, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(app.name, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) } },
        containerColor = SurfaceDark
    )
}

@Composable
fun SettingsDialog(onDismiss: () -> Unit, onClearData: () -> Unit, onExportData: () -> Unit) {
    var showConfirmClear by remember { mutableStateOf(false) }
    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("Are you sure?", color = Color.White) },
            text = { Text("This will permanently delete all your playtime history.", color = Color.LightGray) },
            confirmButton = { TextButton(onClick = onClearData) { Text("Delete", color = Color.Red) } },
            dismissButton = { TextButton(onClick = { showConfirmClear = false }) { Text("Cancel", color = Color.Gray) } },
            containerColor = SurfaceDark
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Settings", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Button(
                        onClick = onExportData,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export Data to CSV")
                    }
                    OutlinedButton(
                        onClick = { showConfirmClear = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clear All Playtime Data")
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) } },
            containerColor = SurfaceDark
        )
    }
}