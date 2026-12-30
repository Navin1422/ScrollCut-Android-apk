package com.scrollcut.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Matches the ScrollCut Chrome extension palette exactly.
object ScrollCutColors {
    val Background = Color(0xFF101014)
    val Surface = Color(0xFF18181F)
    val SurfaceElevated = Color(0xFF20202A)
    val Divider = Color(0xFF292932)
    val Purple = Color(0xFFA855F7)
    val PurpleSoft = Color(0xFFC084FC)
    val Indigo = Color(0xFF6366F1)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9999A5)
    val TextMuted = Color(0xFF92929E)
    val StatusActive = Color(0xFF22C55E)
    val StatusPaused = Color(0xFF71717A)
    val StatusWarning = Color(0xFFF59E0B)
    val WarningBg = Color(0xFF261F12)
    val ActiveBg = Color(0xFF12231A)
}

private val ScrollCutDarkColorScheme = darkColorScheme(
    primary = ScrollCutColors.Purple,
    onPrimary = Color.White,
    secondary = ScrollCutColors.Indigo,
    background = ScrollCutColors.Background,
    onBackground = ScrollCutColors.TextPrimary,
    surface = ScrollCutColors.Surface,
    onSurface = ScrollCutColors.TextPrimary,
    surfaceVariant = ScrollCutColors.SurfaceElevated,
    onSurfaceVariant = ScrollCutColors.TextSecondary,
    outline = ScrollCutColors.Divider
)

@Composable
fun ScrollCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScrollCutDarkColorScheme,
        content = content
    )
}
