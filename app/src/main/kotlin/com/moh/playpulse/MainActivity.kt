package com.moh.playpulse

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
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
import kotlinx.coroutines.delay

// --- COLOR PALETTE ---
val BgDark = Color(0xFF0F0F13)
val SurfaceDark = Color(0xFF1C1B22)
val SurfaceBorder = Color(0xFF333138)
val AccentPurple = Color(0xFF8A64D6)
val GoldAccent = Color(0xFFFFD700)
val DangerRed = Color(0xFFE53935)

// --- CUSTOM VECTOR ICONS ---
val GamepadIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Gamepad", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(15f, 2f); lineTo(9f, 2f); curveTo(7.9f, 2f, 7f, 2.9f, 7f, 4f); lineTo(7f, 10f)
            curveTo(7f, 11.1f, 7.9f, 12f, 9f, 12f); lineTo(15f, 12f); curveTo(16.1f, 12f, 17f, 11.1f, 17f, 10f)
            lineTo(17f, 4f); curveTo(17f, 2.9f, 16.1f, 2f, 15f, 2f); close()
            moveTo(15f, 10f); lineTo(9f, 10f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 10f); close()
            moveTo(12f, 22f); curveTo(14.76f, 22f, 17f, 19.76f, 17f, 17f); lineTo(7f, 17f); curveTo(7f, 19.76f, 9.24f, 22f, 12f, 22f); close()
        }
    }.build()
}
val AnalyticsIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Analytics", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 3f); lineTo(5f, 3f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); lineTo(3f, 19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); lineTo(19f, 21f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            lineTo(21f, 5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
            moveTo(19f, 19f); lineTo(5f, 19f); lineTo(5f, 5f); lineTo(19f, 5f); lineTo(19f, 19f); close()
            moveTo(9f, 17f); lineTo(7f, 17f); lineTo(7f, 11f); lineTo(9f, 11f); lineTo(9f, 17f); close()
            moveTo(13f, 17f); lineTo(11f, 17f); lineTo(11f, 7f); lineTo(13f, 7f); lineTo(13f, 17f); close()
            moveTo(17f, 17f); lineTo(15f, 17f); lineTo(15f, 9f); lineTo(17f, 9f); lineTo(17f, 17f); close()
        }
    }.build()
}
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
val TrophyIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Trophy", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 5f); lineTo(19f, 3f); lineTo(5f, 3f); lineTo(5f, 5f); lineTo(2f, 5f); lineTo(2f, 9f)
            curveTo(2f, 11.21f, 3.79f, 13f, 6f, 13f); lineTo(7.1f, 13f); curveTo(7.75f, 14.55f, 9.11f, 15.73f, 10.77f, 16.16f)
            lineTo(10.77f, 18.78f); curveTo(8.6f, 19.2f, 7f, 21.11f, 7f, 23.3f); lineTo(17f, 23.3f)
            curveTo(17f, 21.11f, 15.4f, 19.2f, 13.23f, 18.78f); lineTo(13.23f, 16.16f)
            curveTo(14.89f, 15.73f, 16.25f, 14.55f, 16.9f, 13f); lineTo(18f, 13f)
            curveTo(20.21f, 13f, 22f, 11.21f, 22f, 9f); lineTo(22f, 5f); lineTo(19f, 5f); close()
            moveTo(6f, 11f); curveTo(4.9f, 11f, 4f, 10.1f, 4f, 9f); lineTo(4f, 7f); lineTo(5f, 7f); lineTo(5f, 9f)
            curveTo(5f, 9.35f, 5.07f, 9.69f, 5.2f, 10f); lineTo(6f, 10f); lineTo(6f, 11f); close()
            moveTo(20f, 9f); curveTo(20f, 10.1f, 19.1f, 11f, 18f, 11f); lineTo(18.8f, 11f)
            curveTo(18.93f, 10.69f, 19f, 10.35f, 19f, 10f); lineTo(19f, 7f); lineTo(20f, 7f); lineTo(20f, 9f); close()
        }
    }.build()
}
val FireIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Fire", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(13.5f, 0.67f); curveTo(13.5f, 0.67f, 13.5f, 3.17f, 13.5f, 3.17f)
            curveTo(13.5f, 5.17f, 11.5f, 6.17f, 11.5f, 6.17f); curveTo(11.5f, 6.17f, 9.5f, 4.17f, 9.5f, 4.17f)
            curveTo(6.5f, 7.17f, 5.5f, 10.67f, 5.5f, 13.67f); curveTo(5.5f, 17.27f, 8.41f, 20.17f, 12f, 20.17f)
            curveTo(15.59f, 20.17f, 18.5f, 17.27f, 18.5f, 13.67f); curveTo(18.5f, 9.17f, 13.5f, 0.67f, 13.5f, 0.67f); close()
            moveTo(12f, 18.17f); curveTo(9.79f, 18.17f, 8f, 16.38f, 8f, 14.17f)
            curveTo(8f, 12.67f, 9f, 10.67f, 12f, 8.17f); curveTo(15f, 10.67f, 16f, 12.67f, 16f, 14.17f)
            curveTo(16f, 16.38f, 14.21f, 18.17f, 12f, 18.17f); close()
        }
    }.build()
}

data class Game(val name: String, val packageName: String, val icon: ImageBitmap)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgDark, surface = SurfaceDark, primary = AccentPurple,
                    onBackground = Color.White, onSurface = Color.White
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
    var selectedGameDetailPkg by remember { mutableStateOf<String?>(null) }
    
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
    var hourlyPlaytime by remember { mutableStateOf<List<Long>>(emptyList()) }
    
    var uniqueGames by remember { mutableStateOf(0) }
    var hasEarlyBird by remember { mutableStateOf(false) }
    var hasNightOwl by remember { mutableStateOf(false) }
    
    val db = remember { PlayPulseDatabase(context) }
    val syncManager = remember { UsageSyncManager(context, db) }
    val prefs = remember { context.getSharedPreferences("PlayPulsePrefs", Context.MODE_PRIVATE) }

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
            .sortedWith(compareByDescending<Game> { lastPlayedMap[it.packageName] ?: 0L }.thenBy { it.name })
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
        hourlyPlaytime = db.getHourlyPlaytime()
        
        uniqueGames = db.getUniqueGameCount()
        hasEarlyBird = db.hasEarlyBirdSession()
        hasNightOwl = db.hasNightOwlSession()
    }

    fun performSyncAndRefresh() {
        hasPermission = syncManager.hasUsagePermission()
        if (hasPermission) { syncManager.syncData() }
        refreshData()
        loadGames()
    }

    LaunchedEffect(Unit) { performSyncAndRefresh() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) { performSyncAndRefresh() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Handle Game Detail Navigation
    if (selectedGameDetailPkg != null) {
        val game = installedGames.find { it.packageName == selectedGameDetailPkg }
        if (game != null) {
            GameDetailScreen(
                game = game,
                db = db,
                onBack = { selectedGameDetailPkg = null }
            )
            return // Early return so we don't draw the bottom nav
        } else {
            selectedGameDetailPkg = null
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                NavigationBarItem(
                    icon = { Icon(GamepadIcon, contentDescription = "Launcher") },
                    label = { Text("Launcher", fontWeight = FontWeight.Medium) },
                    selected = currentScreen == "launcher",
                    onClick = { currentScreen = "launcher" },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = AccentPurple, selectedTextColor = AccentPurple, indicatorColor = AccentPurple.copy(alpha = 0.15f), unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray)
                )
                NavigationBarItem(
                    icon = { Icon(AnalyticsIcon, contentDescription = "Stats") },
                    label = { Text("Play Pulse", fontWeight = FontWeight.Medium) },
                    selected = currentScreen == "stats",
                    onClick = { currentScreen = "stats" },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = AccentPurple, selectedTextColor = AccentPurple, indicatorColor = AccentPurple.copy(alpha = 0.15f), unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray)
                )
            }
        },
        containerColor = BgDark
    ) { paddingValues ->
        if (currentScreen == "launcher") {
            LauncherScreen(
                modifier = Modifier.padding(paddingValues), installedGames = installedGames, todayPlaytime = todayPlaytime, hasPermission = hasPermission,
                onRequestPermission = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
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
                modifier = Modifier.padding(paddingValues), playtimePerGame = playtimePerGame, installedGames = installedGames,
                totalSessions = totalSessions, longestSession = longestSession, avgSession = avgSession, playStreak = playStreak,
                peakHour = peakHour, weeklyPlaytime = weeklyPlaytime, hourlyPlaytime = hourlyPlaytime,
                uniqueGames = uniqueGames, hasEarlyBird = hasEarlyBird, hasNightOwl = hasNightOwl,
                onPodiumClick = { pkg -> selectedGameDetailPkg = pkg }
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
            onClearData = { db.clearAllSessions(); refreshData(); showSettingsDialog = false; Toast.makeText(context, "All data cleared", Toast.LENGTH_SHORT).show() },
            onExportData = {
                val csvData = db.getAllSessionsForExport()
                val sendIntent = Intent().apply { action = Intent.ACTION_SEND; putExtra(Intent.EXTRA_TEXT, csvData); type = "text/plain" }
                context.startActivity(Intent.createChooser(sendIntent, "Export Session Data"))
            }
        )
    }
}

// --- GAME DETAIL SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(game: Game, db: PlayPulseDatabase, onBack: () -> Unit) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }

    val totalTime = remember { db.getTotalPlaytimeForGame(game.packageName) }
    val sessionCount = remember { db.getSessionCountForGame(game.packageName) }
    val avgTime = remember { db.getAverageSessionForGame(game.packageName) }
    val weeklyTime = remember { db.getWeeklyPlaytimeForGame(game.packageName) }

    val animatedTotal by animateFloatAsState(targetValue = if (isVisible) totalTime.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "total")
    val animatedSessions by animateFloatAsState(targetValue = if (isVisible) sessionCount.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "sessions")
    val animatedAvg by animateFloatAsState(targetValue = if (isVisible) avgTime.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "avg")

    Column(modifier = Modifier.fillMaxSize().background(BgDark).verticalScroll(rememberScrollState())) {
        TopAppBar(
            title = { Text(game.name, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark)
        )

        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Hero Image
            Image(
                bitmap = game.icon,
                contentDescription = game.name,
                modifier = Modifier.size(120.dp).clip(RoundedCornerShape(24.dp)).border(2.dp, SurfaceBorder, RoundedCornerShape(24.dp))
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // All-Time Stats
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Total Time", formatDuration(animatedTotal.toLong()), "All time", Modifier.weight(1f))
                StatCard("Sessions", "${animatedSessions.toInt()}", "Total played", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Average", formatDuration(animatedAvg.toLong()), "Per session", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Weekly Chart for this game
            SectionHeader("LAST 7 DAYS", "Recent activity")
            Spacer(modifier = Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), border = BorderStroke(1.dp, SurfaceBorder), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) { WeeklyBarChart(weeklyTime, isVisible) }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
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
                    Button(onClick = onExportData, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Export Data to CSV")
                    }
                    OutlinedButton(onClick = { showConfirmClear = true }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.5f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Clear All Playtime Data")
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) } },
            containerColor = SurfaceDark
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
            title = { Text("PlayPulse", fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = Color.White) },
            actions = { IconButton(onClick = onSettingsClick) { Icon(SettingsIcon, "Settings", tint = Color.Gray) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark)
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 80.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (!hasPermission) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(colors = CardDefaults.cardColors(containerColor = AccentPurple.copy(alpha = 0.15f)), border = BorderStroke(1.dp, AccentPurple.copy(alpha = 0.3f)), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, null, tint = AccentPurple); Spacer(Modifier.width(8.dp)); Text("Enable Automatic Tracking", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.height(8.dp)); Text("Grant Usage Access permission so PlayPulse can track your playtime automatically.", color = Color.LightGray, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(16.dp)); Button(onClick = onRequestPermission, colors = ButtonDefaults.buttonColors(containerColor = AccentPurple), shape = RoundedCornerShape(12.dp)) { Text("Grant Permission") }
                        }
                    }
                }
            }
            
            // NEW: Performance Card
            item(span = { GridItemSpan(maxLineSpan) }) { PerformanceCard() }
            
            item(span = { GridItemSpan(maxLineSpan) }) { TodayStatsCard(todayPlaytime) }
            
            items(installedGames, key = { it.packageName }) { game ->
                GameCard(game, onClick = { onGameClick(game) }, onLongClick = { onGameLongClick(game) })
            }
            
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clickable { onAddClick() }) {
                    Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).background(SurfaceDark).border(1.dp, SurfaceBorder, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, "Add App", tint = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// --- PERFORMANCE MONITOR ---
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
            // Battery
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            batteryLevel = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryTemp = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

            // RAM
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            ramUsed = mi.totalMem - mi.availMem
            totalRam = mi.totalMem

            // Storage
            val stat = StatFs(Environment.getDataDirectory().path)
            val blockSize = stat.blockSizeLong
            totalStorage = stat.blockCountLong * blockSize
            val availableBlocks = stat.availableBlocksLong
            storageUsed = totalStorage - (availableBlocks * blockSize)

            delay(3000) // Update every 3 seconds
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
                PerfStat("RAM", "${(ramUsed * 100 / totalRam)}%", (ramUsed * 100 / totalRam) > 85)
                PerfStat("DISK", "${(storageUsed * 100 / totalStorage)}%", (storageUsed * 100 / totalStorage) > 90)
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
fun AddGameDialog(allApps: List<Game>, currentGames: List<Game>, onDismiss: () -> Unit, onAppSelected: (Game) -> Unit) {
    val availableApps = allApps.filter { app -> currentGames.none { it.packageName == app.packageName } }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Add App", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            if (availableApps.isEmpty()) { Text("All installed apps are already in your launcher.", color = Color.Gray) } 
            else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(availableApps) { app ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { onAppSelected(app) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(bitmap = app.icon, contentDescription = app.name, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                            Spacer(modifier = Modifier.width(16.dp)); Text(app.name, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) } },
        containerColor = SurfaceDark
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier, playtimePerGame: Map<String, Long>, installedGames: List<Game>,
    totalSessions: Int, longestSession: Long, avgSession: Long, playStreak: Int, peakHour: Int, weeklyPlaytime: List<Long>,
    hourlyPlaytime: List<Long>, uniqueGames: Int, hasEarlyBird: Boolean, hasNightOwl: Boolean,
    onPodiumClick: (String) -> Unit
) {
    var selectedBadge by remember { mutableStateOf<BadgeData?>(null) }
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }

    if (selectedBadge != null) {
        BadgeInfoDialog(badge = selectedBadge!!, onDismiss = { selectedBadge = null })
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
                    PodiumCard(Modifier.weight(1f), installedGames, pkg, playtimePerGame[pkg] ?: 0L, "2ND", 120.dp, isVisible) { onPodiumClick(pkg) }
                } else { Spacer(Modifier.weight(1f)) }
                if (playtimePerGame.isNotEmpty()) {
                    val pkg = playtimePerGame.keys.elementAt(0)
                    PodiumCard(Modifier.weight(1f), installedGames, pkg, playtimePerGame[pkg] ?: 0L, "1ST", 160.dp, isVisible) { onPodiumClick(pkg) }
                }
                if (playtimePerGame.size >= 3) {
                    val pkg = playtimePerGame.keys.elementAt(2)
                    PodiumCard(Modifier.weight(1f), installedGames, pkg, playtimePerGame[pkg] ?: 0L, "3RD", 100.dp, isVisible) { onPodiumClick(pkg) }
                } else { Spacer(Modifier.weight(1f)) }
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
            SectionHeader("THIS WEEK'S BADGES", "Weekly badges")
            Spacer(modifier = Modifier.height(16.dp))
            
            BadgesGrid(
                longestSession = longestSession, playStreak = playStreak, totalSessions = totalSessions,
                uniqueGames = uniqueGames, hasEarlyBird = hasEarlyBird, hasNightOwl = hasNightOwl,
                onBadgeClick = { selectedBadge = it }
            )
            
            Spacer(modifier = Modifier.height(40.dp))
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
fun BadgesGrid(
    longestSession: Long, playStreak: Int, totalSessions: Int, uniqueGames: Int, hasEarlyBird: Boolean, hasNightOwl: Boolean,
    onBadgeClick: (BadgeData) -> Unit
) {
    val badges = listOf(
        BadgeData(TrophyIcon, "Marathon", "Play a single game for over 1 hour.", longestSession >= 60 * 60 * 1000),
        BadgeData(Icons.Default.Notifications, "Early Bird", "Start a gaming session before 8:00 AM.", hasEarlyBird),
        BadgeData(Icons.Default.Lock, "Night Owl", "Start a gaming session after 10:00 PM.", hasNightOwl),
        BadgeData(FireIcon, "On a streak", "Play games 3 days in a row.", playStreak >= 3),
        BadgeData(Icons.Default.Favorite, "Devoted", "Log 10 total gaming sessions.", totalSessions >= 10),
        BadgeData(Icons.Default.Info, "Explorer", "Play at least 5 different games.", uniqueGames >= 5),
        BadgeData(Icons.Default.DateRange, "Weekend Warrior", "Play 2 hours on a Saturday or Sunday.", false),
        BadgeData(Icons.Default.PlayArrow, "Levelling up", "Log your first ever gaming session.", totalSessions >= 1),
        BadgeData(Icons.Default.Star, "Dedicated", "Reach a 7-day play streak.", playStreak >= 7)
    )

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
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(badge.name, color = if (badge.isUnlocked) Color.White else Color.Gray, fontSize = 11.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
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
                        text = if (badge.isUnlocked) "✓ Unlocked" else "🔒 Locked",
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

data class BadgeData(val icon: ImageVector, val name: String, val description: String, val isUnlocked: Boolean)

@Composable
fun WeeklyBarChart(weeklyPlaytime: List<Long>, isVisible: Boolean) {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val maxPlaytime = weeklyPlaytime.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Column {
        Row(modifier = Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            weeklyPlaytime.forEachIndexed { index, playtime ->
                val targetHeight = (150.dp * (playtime.toFloat() / maxPlaytime.toFloat())).coerceAtLeast(6.dp)
                
                val animatedHeight by animateDpAsState(targetValue = if (isVisible) targetHeight else 0.dp, animationSpec = tween(800, delayMillis = index * 50, easing = FastOutSlowInEasing), label = "barHeight")
                val animatedPlaytime by animateFloatAsState(targetValue = if (isVisible) playtime.toFloat() else 0f, animationSpec = tween(800, delayMillis = index * 50), label = "barText")

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (playtime > 0) { 
                        Text(formatDuration(animatedPlaytime.toLong()), color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 8.dp)) 
                    }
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
            val barColor = when {
                isPeak -> GoldAccent
                fraction > 0.1f -> AccentPurple
                else -> SurfaceBorder
            }
            
            if (playtime == 0L) {
                drawCircle(color = SurfaceBorder, radius = 3.dp.toPx(), center = androidx.compose.ui.geometry.Offset(startX, startY))
            } else {
                drawLine(
                    color = barColor, start = androidx.compose.ui.geometry.Offset(startX, startY), end = androidx.compose.ui.geometry.Offset(endX, endY),
                    strokeWidth = 6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun PodiumCard(
    modifier: Modifier = Modifier, games: List<Game>, packageName: String, duration: Long, rank: String, height: androidx.compose.ui.unit.Dp, isVisible: Boolean,
    onClick: () -> Unit
) {
    val game = games.find { it.packageName == packageName }
    val animatedDuration by animateFloatAsState(targetValue = if (isVisible) duration.toFloat() else 0f, animationSpec = tween(1000, easing = FastOutSlowInEasing), label = "podiumDuration")

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth().clickable { onClick() }) {
        if (game != null) {
            Image(bitmap = game.icon, contentDescription = null, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)))
            Spacer(modifier = Modifier.height(8.dp))
            Text(game.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(formatDuration(animatedDuration.toLong()), color = AccentPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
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

// --- UTILS ---
fun formatDuration(ms: Long): String {
    if (ms == 0L) return "0m"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = (ms / (1000 * 60 * 60))
    return if (hours > 0) "${hours}h ${minutes}m" else if (minutes > 0) "${minutes}m ${seconds}s" else "${seconds}s"
}

// Converts 24h int (e.g. 21) to 12h string (e.g. 9:00 PM)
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