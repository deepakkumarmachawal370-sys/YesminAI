package com.yesmin.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val YesminColors = darkColorScheme(
    background = Color(0xFF0A0E27),
    surface = Color(0xFF141A3A),
    primary = Color(0xFF8B5CF6),
    secondary = Color(0xFF3B82F6),
    onBackground = Color(0xFFE5E7EB),
    onSurface = Color(0xFFE5E7EB),
    onPrimary = Color.White
)

@Composable
fun YesminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = YesminColors,
        content = content
    )
}
