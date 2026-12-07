package com.moh.playpulse

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector

data class Game(
    val name: String, 
    val packageName: String, 
    val icon: ImageBitmap
)

data class BadgeData(
    val id: String,
    val icon: ImageVector,
    val name: String,
    val description: String,
    val isUnlocked: Boolean,
    val currentProgress: Int,
    val targetProgress: Int
) {
    val progressString: String
        get() = if (targetProgress > 1) "$currentProgress / $targetProgress" else if (isUnlocked) "Unlocked" else "Locked"
}