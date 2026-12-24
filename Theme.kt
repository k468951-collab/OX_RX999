package com.example.gamehub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgNavy = Color(0xFF070B14)
val GlassCard = Color(0xFF101829)
val NeonCyan = Color(0xFF00E5FF)   // Balanced
val EcoGreen = Color(0xFF00E676)   // Power Saving
val Energy = Color(0xFFFF6D00)     // Performance

private val Scheme = darkColorScheme(
    background = BgNavy,
    surface = GlassCard,
    surfaceVariant = GlassCard,
    primary = NeonCyan,
    onPrimary = BgNavy,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun GameHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
