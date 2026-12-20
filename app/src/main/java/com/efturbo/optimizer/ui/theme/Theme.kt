package com.efturbo.optimizer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgObsidian = Color(0xFF070B12)
val CardDark = Color(0xFF101827)
val CardStroke = Color(0xFF1F2B42)
val PitchGreen = Color(0xFF00E676)
val ElectricCyan = Color(0xFF00D4FF)
val ThermalAmber = Color(0xFFFFB74D)
val ThermalRed = Color(0xFFFF5252)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val DarkColors = darkColorScheme(
    primary = PitchGreen,
    onPrimary = Color(0xFF03170B),
    secondary = ElectricCyan,
    onSecondary = Color(0xFF03131A),
    background = BgObsidian,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    error = ThermalRed
)

@Composable
fun EFTurboTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
