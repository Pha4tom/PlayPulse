package com.moh.playpulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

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
    var distinctGames by remember { mutableStateOf(0) }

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
        installedGames = combined.filter { !hiddenGames.contains(it.packageName) }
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
        distinctGames = db.getDistinctGamesCount()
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

    if (selectedGameDetailPkg != null) {
        val pkg = selectedGameDetailPkg!!
        val game = installedGames.find { it.packageName == pkg } ?: allAvailableApps.find { it.packageName == pkg }
        GameDetailScreen(game = game, packageName = pkg, db = db, onBack = { selectedGameDetailPkg = null })
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                NavigationBarItem(
                    icon = { Icon(GamepadIcon, contentDescription = "Launcher") },
                    label = { Text("Launcher", fontWeight = FontWeight.Medium) },
                    selected = currentScreen == "launcher",
                    onClick = { currentScreen = "launcher" },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentPurple, selectedTextColor = AccentPurple,
                        indicatorColor = AccentPurple.copy(alpha = 0.15f),
                        unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray
                    )
                )
                NavigationBarItem(
                    icon = { Icon(AnalyticsIcon, contentDescription = "Stats") },
                    label = { Text("Play Pulse", fontWeight = FontWeight.Medium) },
                    selected = currentScreen == "stats",
                    onClick = { currentScreen = "stats" },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AccentPurple, selectedTextColor = AccentPurple,
                        indicatorColor = AccentPurple.copy(alpha = 0.15f),
                        unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray
                    )
                )
            }
        },
        containerColor = BgDark
    ) { paddingValues ->
        if (currentScreen == "launcher") {
            LauncherScreen(
                modifier = Modifier.padding(paddingValues),
                installedGames = installedGames,
                todayPlaytime = todayPlaytime,
                hasPermission = hasPermission,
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
                modifier = Modifier.padding(paddingValues),
                playtimePerGame = playtimePerGame,
                installedGames = installedGames,
                allApps = allAvailableApps,
                totalSessions = totalSessions,
                longestSession = longestSession,
                avgSession = avgSession,
                playStreak = playStreak,
                peakHour = peakHour,
                weeklyPlaytime = weeklyPlaytime,
                hourlyPlaytime = hourlyPlaytime,
                distinctGames = distinctGames,
                db = db,
                onGameClick = { pkg -> selectedGameDetailPkg = pkg }
            )
        }
    }

    if (showAddDialog) {
        AddGameDialog(
            allApps = allAvailableApps,
            currentGames = installedGames,
            onDismiss = { showAddDialog = false },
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