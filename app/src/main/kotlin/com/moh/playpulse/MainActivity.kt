package com.moh.playpulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
                    surface = Color(0xFF1D1B20)
                )
            ) {
                MainScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var installedGames by remember { mutableStateOf<List<Game>>(emptyList()) }
    var todayPlaytime by remember { mutableStateOf(0L) }
    
    val db = remember { PlayPulseDatabase(context) }
    val prefs = remember { context.getSharedPreferences("PlayPulsePrefs", Context.MODE_PRIVATE) }

    LaunchedEffect(Unit) {
        installedGames = getInstalledGames(context)
        todayPlaytime = db.getTodayPlaytime()
    }

    // Lifecycle Observer to detect when you return from a game
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val startTime = prefs.getLong("active_session_start", 0L)
                val activeGame = prefs.getString("active_session_game", null)

                if (startTime > 0L && activeGame != null) {
                    val endTime = System.currentTimeMillis()
                    val duration = endTime - startTime
                    
                    // Only save if played for more than 5 seconds (prevents accidental clicks)
                    if (duration > 5000) {
                        db.saveSession(activeGame, startTime, endTime, duration)
                        Toast.makeText(context, "Session Saved!", Toast.LENGTH_SHORT).show()
                    }
                    
                    // Clear the session
                    prefs.edit().remove("active_session_start").remove("active_session_game").apply()
                }
                
                // Refresh the playtime stat
                todayPlaytime = db.getTodayPlaytime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("PlayPulse", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White)
                },
                actions = {
                    IconButton(onClick = { /* TODO */ }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF141218))
            )
        },
        containerColor = Color(0xFF141218)
    ) { paddingValues ->
        if (installedGames.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 80.dp),
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Full-width Stats Card at the top
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TodayStatsCard(todayPlaytime)
                }

                items(installedGames, key = { it.packageName }) { game ->
                    GameCard(game) {
                        // Save the start time before launching
                        prefs.edit()
                            .putLong("active_session_start", System.currentTimeMillis())
                            .putString("active_session_game", game.packageName)
                            .apply()

                        val launchIntent = context.packageManager.getLaunchIntentForPackage(game.packageName)
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        }
                    }
                }
            }
        }
    }
}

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

@Composable
fun GameCard(game: Game, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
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

fun formatDuration(ms: Long): String {
    if (ms == 0L) return "0m"
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    val hours = (ms / (1000 * 60 * 60))
    
    return if (hours > 0) {
        "${hours}h ${minutes}m"
    } else if (minutes > 0) {
        "${minutes}m ${seconds}s"
    } else {
        "${seconds}s"
    }
}

fun getInstalledGames(context: Context): List<Game> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    
    val resolveInfos = pm.queryIntentActivities(intent, 0)
    
    return resolveInfos.mapNotNull { info ->
        val appInfo = info.activityInfo.applicationInfo
        
        if (appInfo.category == android.content.pm.ApplicationInfo.CATEGORY_GAME) {
            val name = pm.getApplicationLabel(appInfo).toString()
            val iconDrawable = appInfo.loadIcon(pm)
            val bitmap = iconDrawable.toBitmap(width = 144, height = 144)
            val imageBitmap = bitmap.asImageBitmap()

            Game(name = name, packageName = appInfo.packageName, icon = imageBitmap)
        } else {
            null
        }
    }.sortedBy { it.name }
}

@Preview(showBackground = true)
@Composable
fun PreviewMainScreen() {
    MaterialTheme {
        MainScreen()
    }
}