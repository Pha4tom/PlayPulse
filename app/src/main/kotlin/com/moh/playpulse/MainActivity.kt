package com.moh.playpulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

data class Game(
    val name: String,
    val packageName: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF141218),
                    surface = Color(0xFF1D1B20),
                    primary = Color(0xFF6750A4)
                )
            ) {
                PlayPulseApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayPulseApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var currentScreen by remember { mutableStateOf("launcher") }
    var installedGames by remember { mutableStateOf<List<Game>>(emptyList()) }
    var allAvailableApps by remember { mutableStateOf<List<Game>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    
    var hasPermission by remember { mutableStateOf(false) }
    
    var todayPlaytime by remember { mutableStateOf(0L) }
    var playtimePerGame by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var totalSessions by remember { mutableStateOf(0) }
    var longestSession by remember { mutableStateOf(0L) }
    var avgSession by remember { mutableStateOf(0L) }
    var playStreak by remember { mutableStateOf(0) }
    var peakHour by remember { mutableStateOf(-1) }
    var weeklyPlaytime by remember { mutableStateOf<List<Long>>(emptyList()) }
    
    val db = remember { PlayPulseDatabase(context) }
    val syncManager = remember { UsageSyncManager(context, db) }
    val prefs = remember { context.getSharedPreferences("PlayPulsePrefs", Context.MODE_PRIVATE) }

    // Updated to sort by recently played
    fun loadGames() {
        val allApps = getAllLaunchableApps(context)
        allAvailableApps = allApps
        val manualGames = prefs.getStringSet("manual_games", emptySet()) ?: emptySet()
        val hiddenGames = prefs.getStringSet("hidden_games", emptySet()) ?: emptySet()
        val lastPlayedMap = db.getLastPlayedTimes()

        val autoDetected = allApps.filter { isGame(context, it.packageName) }
        val combined = (autoDetected + allApps.filter { manualGames.contains(it.packageName) }).distinctBy { it.packageName }
        
        installedGames = combined
            .filter { !hiddenGames.contains(it.packageName) }
            .sortedWith(
                compareByDescending<Game> { lastPlayedMap[it.packageName] ?: 0L }
                .thenBy { it.name }
            )
    }

    fun refreshData() {
        todayPlaytime = db.getTodayPlaytime()
        playtimePerGame = db.getPlaytimePerGame()
        totalSessions = db.getTotalSessionCount()
        longestSession = db.getLongestSession()
        avgSession = db.getAverageSession()
        playStreak = db.getPlayStreak()
        peakHour = db.getPeakPlayHour()
        weeklyPlaytime = db.getWeeklyPlaytime()
    }

    fun performSyncAndRefresh() {
        hasPermission = syncManager.hasUsagePermission()
        if (hasPermission) { syncManager.syncData() }
        refreshData()
        loadGames() // Refresh sorting when returning to app
    }

    LaunchedEffect(Unit) {
        performSyncAndRefresh()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) { performSyncAndRefresh() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF1D1B20)) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Launcher") },
                    label = { Text("Launcher") },
                    selected = currentScreen == "launcher",
                    onClick = { currentScreen = "launcher" },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = Color.White, selectedTextColor = Color.White, indicatorColor = Color(0xFF6750A4))
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Info, contentDescription = "Stats") },
                    label = { Text("Play Pulse") },
                    selected = currentScreen == "stats",
                    onClick = { currentScreen = "stats" },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = Color.White, selectedTextColor = Color.White, indicatorColor = Color(0xFF6750A4))
                )
            }
        },
        containerColor = Color(0xFF141218)
    ) { paddingValues ->
        if (currentScreen == "launcher") {
            LauncherScreen(
                modifier = Modifier.padding(paddingValues),
                installedGames = installedGames,
                todayPlaytime = todayPlaytime,
                hasPermission = hasPermission,
                onRequestPermission = {
                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    context.startActivity(intent)
                },
                onGameClick = { game ->
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(game.packageName)
                    if (launchIntent != null) context.startActivity(launchIntent)
                },
                onAddClick = { showAddDialog = true },
                onSettingsClick = { showSettingsDialog = true },
                onGameLongClick = { game ->
                    val hidden = prefs.getStringSet("hidden_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                    hidden.add(game.packageName)
                    prefs.edit().putStringSet("hidden_games", hidden).apply()
                    loadGames()
                    Toast.makeText(context, "${game.name} removed", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            StatsScreen(
                modifier = Modifier.padding(paddingValues),
                playtimePerGame = playtimePerGame,
                installedGames = installedGames,
                totalSessions = totalSessions,
                longestSession = longestSession,
                avgSession = avgSession,
                playStreak = playStreak,
                peakHour = peakHour,
                weeklyPlaytime = weeklyPlaytime
            )
        }
    }

    if (showAddDialog) {
        AddGameDialog(
            allApps = allAvailableApps, currentGames = installedGames, onDismiss = { showAddDialog = false },
            onAppSelected = { app ->
                val manual = prefs.getStringSet("manual_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                manual.add(app.packageName)
                prefs.edit().putStringSet("manual_games", manual).apply()
                val hidden = prefs.getStringSet("hidden_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                hidden.remove(app.packageName)
                prefs.edit().putStringSet("hidden_games", hidden).apply()
                loadGames()
                showAddDialog = false
                Toast.makeText(context, "${app.name} added", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            onDismiss = { showSettingsDialog = false },
            onClearData = {
                db.clearAllSessions()
                refreshData()
                showSettingsDialog = false
                Toast.makeText(context, "All data cleared", Toast.LENGTH_SHORT).show()
            },
            onExportData = {
                val csvData = db.getAllSessionsForExport()
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, csvData)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Export Session Data"))
            }
        )
    }
}

// --- SETTINGS DIALOG ---
@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    onClearData: () -> Unit,
    onExportData: () -> Unit
) {
    var showConfirmClear by remember { mutableStateOf(false) }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("Are you sure?", color = Color.White) },
            text = { Text("This will permanently delete all your playtime history. This cannot be undone.", color = Color.LightGray) },
            confirmButton = {
                TextButton(onClick = onClearData) { Text("Delete Everything", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text("Cancel", color = Color.Gray) }
            },
            containerColor = Color(0xFF1D1B20)
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Settings", color = Color.White) },
            text = {
                Column {
                    Button(
                        onClick = onExportData,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
                    ) {
                        Text("Export Data to CSV")
                    }
                    Button(
                        onClick = { showConfirmClear = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f), contentColor = Color.Red)
                    ) {
                        Text("Clear All Playtime Data")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) }
            },
            containerColor = Color(0xFF1D1B20)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    modifier: Modifier = Modifier, installedGames: List<Game>, todayPlaytime: Long, hasPermission: Boolean,
    onRequestPermission: () -> Unit, onGameClick: (Game) -> Unit, onAddClick: () -> Unit, onSettingsClick: () -> Unit, onGameLongClick: (Game) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("PlayPulse", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White) },
            actions = {
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.Gray)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF141218))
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
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF6750A4).copy(alpha = 0.2f)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Enable Automatic Tracking", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Grant Usage Access permission so PlayPulse can track your playtime automatically.", color = Color.LightGray, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onRequestPermission) { Text("Grant Permission") }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) { TodayStatsCard(todayPlaytime) }
            
            items(installedGames, key = { it.packageName }) { game ->
                GameCard(game, onClick = { onGameClick(game) }, onLongClick = { onGameLongClick(game) })
            }
            
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clickable { onAddClick() }) {
                    Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1D1B20)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Add App", tint = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun AddGameDialog(allApps: List<Game>, currentGames: List<Game>, onDismiss: () -> Unit, onAppSelected: (Game) -> Unit) {
    val availableApps = allApps.filter { app -> currentGames.none { it.packageName == app.packageName } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add App to Launcher", color = Color.White) },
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
                            Image(bitmap = app.icon, contentDescription = app.name, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(app.name, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFF6750A4)) }
        },
        containerColor = Color(0xFF1D1B20)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier, playtimePerGame: Map<String, Long>, installedGames: List<Game>,
    totalSessions: Int, longestSession: Long, avgSession: Long, playStreak: Int, peakHour: Int, weeklyPlaytime: List<Long>
) {
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopAppBar(
            title = { Text("Play Pulse", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF141218))
        )
        Column(modifier = Modifier.padding(16.dp)) {
            
            Text("LEADERBOARD OF YOU", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Your podium", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                if (playtimePerGame.size >= 2) {
                    val pkg = playtimePerGame.keys.elementAt(1)
                    PodiumCard(Modifier.weight(1f), installedGames, pkg, playtimePerGame[pkg] ?: 0L, "2ND", 120.dp)
                } else { Spacer(Modifier.weight(1f)) }
                if (playtimePerGame.isNotEmpty()) {
                    val pkg = playtimePerGame.keys.elementAt(0)
                    PodiumCard(Modifier.weight(1f), installedGames, pkg, playtimePerGame[pkg] ?: 0L, "1ST", 160.dp)
                }
                if (playtimePerGame.size >= 3) {
                    val pkg = playtimePerGame.keys.elementAt(2)
                    PodiumCard(Modifier.weight(1f), installedGames, pkg, playtimePerGame[pkg] ?: 0L, "3RD", 100.dp)
                } else { Spacer(Modifier.weight(1f)) }
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            Text("PLAYED THIS WEEK", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Weekly overview", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) { WeeklyBarChart(weeklyPlaytime) }
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            Text("SESSION STATS", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Session stats", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Sessions", "$totalSessions", "Total played", Modifier.weight(1f))
                StatCard("Average session", formatDuration(avgSession), "Quick rounds", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Longest session", formatDuration(longestSession), "Single sitting", Modifier.weight(1f))
                StatCard("Play streak", "$playStreak days", "Keep it going! 🔥", Modifier.weight(1f))
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            Text("WHEN YOU PLAY", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Play clock", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (peakHour != -1) {
                        PlayClockCanvas(peakHour)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Peak Hour: ${String.format("%02d:00", peakHour)}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    } else { Text("Not enough data yet.", color = Color.Gray) }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            Text("THIS WEEK'S BADGES", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Weekly badges", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            BadgesGrid(longestSession = longestSession, playStreak = playStreak, totalSessions = totalSessions)
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun BadgesGrid(longestSession: Long, playStreak: Int, totalSessions: Int) {
    val badges = listOf(
        BadgeData("🏃", "Marathon", longestSession >= 60 * 60 * 1000),
        BadgeData("🌅", "Early Bird", false),
        BadgeData("🦉", "Night Owl", false),
        BadgeData("🔥", "On a streak", playStreak >= 3),
        BadgeData("💖", "Devoted", totalSessions >= 10),
        BadgeData("📈", "Levelling up", totalSessions >= 5)
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxWidth().height(220.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(badges) { badge ->
            Card(
                colors = CardDefaults.cardColors(containerColor = if (badge.isUnlocked) Color(0xFF6750A4).copy(alpha = 0.3f) else Color(0xFF1D1B20)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    Text(badge.emoji, fontSize = 24.sp, color = if (badge.isUnlocked) Color.White else Color.DarkGray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(badge.name, color = if (badge.isUnlocked) Color.White else Color.Gray, fontSize = 11.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

data class BadgeData(val emoji: String, val name: String, val isUnlocked: Boolean)

@Composable
fun WeeklyBarChart(weeklyPlaytime: List<Long>) {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val maxPlaytime = weeklyPlaytime.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column {
        Row(modifier = Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            weeklyPlaytime.forEachIndexed { index, playtime ->
                val heightFraction = playtime.toFloat() / maxPlaytime.toFloat()
                val barHeight = (150.dp * heightFraction).coerceAtLeast(4.dp) 
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (playtime > 0) { Text(formatDuration(playtime), color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp)) }
                    Box(modifier = Modifier.fillMaxWidth().height(barHeight).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(if (index == 6) Color(0xFFFFD700) else Color(0xFF6750A4)))
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEachIndexed { index, day ->
                Text(day, color = if (index == 6) Color(0xFFFFD700) else Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun PlayClockCanvas(peakHour: Int) {
    Canvas(modifier = Modifier.size(120.dp)) {
        val strokeWidth = 12.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        drawCircle(color = Color.DarkGray, radius = radius, style = Stroke(width = strokeWidth))
        val startAngle = (peakHour * 15f) - 90f
        drawArc(color = Color(0xFF6750A4), startAngle = startAngle, sweepAngle = 15f, useCenter = false, style = Stroke(width = strokeWidth))
    }
}

@Composable
fun PodiumCard(modifier: Modifier = Modifier, games: List<Game>, packageName: String, duration: Long, rank: String, height: androidx.compose.ui.unit.Dp) {
    val game = games.find { it.packageName == packageName }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        if (game != null) {
            Image(bitmap = game.icon, contentDescription = null, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(modifier = Modifier.height(8.dp))
            Text(game.name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatDuration(duration), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(if (rank == "1ST") Color(0xFF6750A4).copy(alpha = 0.5f) else Color(0xFF1D1B20)), contentAlignment = Alignment.TopCenter) {
            Text(rank, color = if (rank == "1ST") Color(0xFFFFD700) else Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, color = Color.DarkGray, fontSize = 11.sp)
        }
    }
}

@Composable
fun TodayStatsCard(playtimeMs: Long) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Today's Playtime", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(formatDuration(playtimeMs), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCard(game: Game, onClick: () -> Unit, onLongClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Image(bitmap = game.icon, contentDescription = game.name, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)))
        Spacer(modifier = Modifier.height(8.dp))
        Text(game.name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

fun formatDuration(ms: Long): String {
    if (ms == 0L) return "0m"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = (ms / (1000 * 60 * 60))
    return if (hours > 0) "${hours}h ${minutes}m" else if (minutes > 0) "${minutes}m ${seconds}s" else "${seconds}s"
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