package com.moh.playpulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
    
    var todayPlaytime by remember { mutableStateOf(0L) }
    var playtimePerGame by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var totalSessions by remember { mutableStateOf(0) }
    var longestSession by remember { mutableStateOf(0L) }
    var peakHour by remember { mutableStateOf(-1) }
    var weeklyPlaytime by remember { mutableStateOf<List<Long>>(emptyList()) }
    
    val db = remember { PlayPulseDatabase(context) }
    val prefs = remember { context.getSharedPreferences("PlayPulsePrefs", Context.MODE_PRIVATE) }

    // Function to load and filter the games
    fun loadGames() {
        // 1. Get all launchable apps on the device
        val allApps = getAllLaunchableApps(context)
        allAvailableApps = allApps

        // 2. Get manually added and hidden sets from memory
        val manualGames = prefs.getStringSet("manual_games", emptySet()) ?: emptySet()
        val hiddenGames = prefs.getStringSet("hidden_games", emptySet()) ?: emptySet()

        // 3. Auto-detect games
        val autoDetected = allApps.filter { isGame(context, it.packageName) }
        
        // 4. Combine Auto-detected + Manual, distinct by package name
        val combined = (autoDetected + allApps.filter { manualGames.contains(it.packageName) })
            .distinctBy { it.packageName }
            
        // 5. Filter out hidden games and sort alphabetically
        installedGames = combined
            .filter { !hiddenGames.contains(it.packageName) }
            .sortedBy { it.name }
    }

    fun refreshData() {
        todayPlaytime = db.getTodayPlaytime()
        playtimePerGame = db.getPlaytimePerGame()
        totalSessions = db.getTotalSessionCount()
        longestSession = db.getLongestSession()
        peakHour = db.getPeakPlayHour()
        weeklyPlaytime = db.getWeeklyPlaytime()
    }

    LaunchedEffect(Unit) {
        loadGames()
        refreshData()
    }

    // Handle return from game
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val startTime = prefs.getLong("active_session_start", 0L)
                val activeGame = prefs.getString("active_session_game", null)

                if (startTime > 0L && activeGame != null) {
                    val endTime = System.currentTimeMillis()
                    val duration = endTime - startTime
                    if (duration > 5000) {
                        db.saveSession(activeGame, startTime, endTime, duration)
                        Toast.makeText(context, "Session Saved!", Toast.LENGTH_SHORT).show()
                    }
                    prefs.edit().remove("active_session_start").remove("active_session_game").apply()
                }
                refreshData()
            }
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
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White, selectedTextColor = Color.White, indicatorColor = Color(0xFF6750A4)
                    )
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Info, contentDescription = "Stats") },
                    label = { Text("Play Pulse") },
                    selected = currentScreen == "stats",
                    onClick = { currentScreen = "stats" },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White, selectedTextColor = Color.White, indicatorColor = Color(0xFF6750A4)
                    )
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
                onGameClick = { game ->
                    prefs.edit()
                        .putLong("active_session_start", System.currentTimeMillis())
                        .putString("active_session_game", game.packageName)
                        .apply()
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(game.packageName)
                    if (launchIntent != null) context.startActivity(launchIntent)
                },
                onAddClick = { showAddDialog = true },
                onGameLongClick = { game ->
                    // Hide the game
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
                peakHour = peakHour,
                weeklyPlaytime = weeklyPlaytime
            )
        }
    }

    // The "Add App" Dialog
    if (showAddDialog) {
        AddGameDialog(
            allApps = allAvailableApps,
            currentGames = installedGames,
            onDismiss = { showAddDialog = false },
            onAppSelected = { app ->
                // Add to manual games
                val manual = prefs.getStringSet("manual_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                manual.add(app.packageName)
                prefs.edit().putStringSet("manual_games", manual).apply()
                
                // Remove from hidden if it was there
                val hidden = prefs.getStringSet("hidden_games", emptySet())?.toMutableSet() ?: mutableSetOf()
                hidden.remove(app.packageName)
                prefs.edit().putStringSet("hidden_games", hidden).apply()
                
                loadGames()
                showAddDialog = false
                Toast.makeText(context, "${app.name} added", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// --- LAUNCHER SCREEN ---
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    modifier: Modifier = Modifier,
    installedGames: List<Game>,
    todayPlaytime: Long,
    onGameClick: (Game) -> Unit,
    onAddClick: () -> Unit,
    onGameLongClick: (Game) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("PlayPulse", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF141218))
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 80.dp),
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TodayStatsCard(todayPlaytime)
            }
            
            items(installedGames, key = { it.packageName }) { game ->
                GameCard(
                    game = game, 
                    onClick = { onGameClick(game) },
                    onLongClick = { onGameLongClick(game) }
                )
            }
            
            // The Add (+) Button
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().clickable { onAddClick() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1D1B20)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add App", tint = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// --- ADD GAME DIALOG ---
@Composable
fun AddGameDialog(
    allApps: List<Game>,
    currentGames: List<Game>,
    onDismiss: () -> Unit,
    onAppSelected: (Game) -> Unit
) {
    // Filter out apps that are already in the launcher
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAppSelected(app) }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.name,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(app.name, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF6750A4))
            }
        },
        containerColor = Color(0xFF1D1B20)
    )
}

// --- STATS SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    playtimePerGame: Map<String, Long>,
    installedGames: List<Game>,
    totalSessions: Int,
    longestSession: Long,
    peakHour: Int,
    weeklyPlaytime: List<Long>
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        TopAppBar(
            title = { Text("Play Pulse", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF141218))
        )

        Column(modifier = Modifier.padding(16.dp)) {
            
            // --- PODIUM SECTION ---
            Text("LEADERBOARD OF YOU", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Your podium", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (playtimePerGame.size >= 2) {
                    val secondGamePkg = playtimePerGame.keys.elementAt(1)
                    PodiumCard(
                        modifier = Modifier.weight(1f),
                        games = installedGames,
                        packageName = secondGamePkg,
                        duration = playtimePerGame[secondGamePkg] ?: 0L,
                        rank = "2ND",
                        height = 120.dp
                    )
                } else { Spacer(modifier = Modifier.weight(1f)) }

                if (playtimePerGame.isNotEmpty()) {
                    val firstGamePkg = playtimePerGame.keys.elementAt(0)
                    PodiumCard(
                        modifier = Modifier.weight(1f),
                        games = installedGames,
                        packageName = firstGamePkg,
                        duration = playtimePerGame[firstGamePkg] ?: 0L,
                        rank = "1ST",
                        height = 160.dp
                    )
                }

                if (playtimePerGame.size >= 3) {
                    val thirdGamePkg = playtimePerGame.keys.elementAt(2)
                    PodiumCard(
                        modifier = Modifier.weight(1f),
                        games = installedGames,
                        packageName = thirdGamePkg,
                        duration = playtimePerGame[thirdGamePkg] ?: 0L,
                        rank = "3RD",
                        height = 100.dp
                    )
                } else { Spacer(modifier = Modifier.weight(1f)) }
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            // --- WEEKLY BAR CHART ---
            Text("PLAYED THIS WEEK", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Weekly overview", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    WeeklyBarChart(weeklyPlaytime)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- PLAY CLOCK SECTION ---
            Text("WHEN YOU PLAY", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Play clock", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (peakHour != -1) {
                        PlayClockCanvas(peakHour)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Peak Hour: ${String.format("%02d:00", peakHour)}",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "This is when you play the most.",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    } else {
                        Text("Not enough data yet to calculate your play clock.", color = Color.Gray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- SESSION STATS SECTION ---
            Text("SESSION STATS", color = Color(0xFF6750A4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Session stats", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    title = "Sessions",
                    value = "$totalSessions",
                    subtitle = "Total played",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Longest session",
                    value = formatDuration(longestSession),
                    subtitle = "Single sitting",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// --- WEEKLY BAR CHART COMPOSABLE ---
@Composable
fun WeeklyBarChart(weeklyPlaytime: List<Long>) {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val maxPlaytime = weeklyPlaytime.maxOrNull()?.coerceAtLeast(1L) ?: 1L

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            weeklyPlaytime.forEachIndexed { index, playtime ->
                val heightFraction = playtime.toFloat() / maxPlaytime.toFloat()
                val barHeight = (150.dp * heightFraction).coerceAtLeast(4.dp) 
                
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (playtime > 0) {
                        Text(
                            text = formatDuration(playtime), 
                            color = Color.Gray, 
                            fontSize = 10.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (index == 6) Color(0xFFFFD700) else Color(0xFF6750A4))
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEachIndexed { index, day ->
                Text(
                    text = day,
                    color = if (index == 6) Color(0xFFFFD700) else Color.Gray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// --- PLAY CLOCK CANVAS ---
@Composable
fun PlayClockCanvas(peakHour: Int) {
    Canvas(modifier = Modifier.size(120.dp)) {
        val strokeWidth = 12.dp.toPx()
        val radius = (size.minDimension - strokeWidth) / 2
        
        drawCircle(
            color = Color.DarkGray,
            radius = radius,
            style = Stroke(width = strokeWidth)
        )
        
        val startAngle = (peakHour * 15f) - 90f
        drawArc(
            color = Color(0xFF6750A4),
            startAngle = startAngle,
            sweepAngle = 15f,
            useCenter = false,
            style = Stroke(width = strokeWidth)
        )
    }
}

// --- STATS COMPONENTS ---
@Composable
fun PodiumCard(
    modifier: Modifier = Modifier,
    games: List<Game>, 
    packageName: String, 
    duration: Long, 
    rank: String, 
    height: androidx.compose.ui.unit.Dp
) {
    val game = games.find { it.packageName == packageName }
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth() 
    ) {
        if (game != null) {
            Image(
                bitmap = game.icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(game.name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatDuration(duration), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(if (rank == "1ST") Color(0xFF6750A4).copy(alpha = 0.5f) else Color(0xFF1D1B20)),
            contentAlignment = Alignment.TopCenter
        ) {
            Text(
                text = rank, 
                color = if (rank == "1ST") Color(0xFFFFD700) else Color.Gray, 
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun StatCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, color = Color.DarkGray, fontSize = 11.sp)
        }
    }
}

// --- SHARED COMPOSABLES ---
@Composable
fun TodayStatsCard(playtimeMs: Long) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20)),
        shape = RoundedCornerShape(16.dp)
    ) {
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Image(
            bitmap = game.icon,
            contentDescription = game.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = game.name,
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// --- UTILS ---
fun formatDuration(ms: Long): String {
    if (ms == 0L) return "0m"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = (ms / (1000 * 60 * 60))
    
    return if (hours > 0) "${hours}h ${minutes}m"
    else if (minutes > 0) "${minutes}m ${seconds}s"
    else "${seconds}s"
}

// Gets ALL launchable apps on the device
fun getAllLaunchableApps(context: Context): List<Game> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    val resolveInfos = pm.queryIntentActivities(intent, 0)
    
    return resolveInfos.mapNotNull { info ->
        val appInfo = info.activityInfo.applicationInfo
        val name = pm.getApplicationLabel(appInfo).toString()
        val iconDrawable = appInfo.loadIcon(pm)
        val bitmap = iconDrawable.toBitmap(width = 144, height = 144)
        Game(name, appInfo.packageName, bitmap.asImageBitmap())
    }.distinctBy { it.packageName }.sortedBy { it.name }
}

// Checks if Android thinks this specific app is a game
fun isGame(context: Context, packageName: String): Boolean {
    return try {
        val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
        appInfo.category == android.content.pm.ApplicationInfo.CATEGORY_GAME
    } catch (e: Exception) {
        false
    }
}