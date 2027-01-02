package com.scrollcut.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Monochrome OLED Black & White palette inspired by Apple Music on iOS 27
 * with refined Liquid Glass material tokens (specular rim edges, enhanced
 * diffusion backing, and crisp high-contrast ink).
 */
object ScrollCutColors {
    // True OLED Canvas
    val Background = Color(0xFF000000)
    val BackgroundElevated = Color(0xFF0B0B0C)

    // Translucent Liquid Glass fills
    val GlassSurface = Color(0xB818181A)
    val GlassSurfaceSoft = Color(0x88141416)
    val GlassSurfaceStrong = Color(0xDC1C1C1F)
    val GlassControl = Color(0xCC1E1E21)
    val GlassTintWhite = Color(0x14FFFFFF)
    val GlassHighlight = Color(0x28FFFFFF)

    // Specular rim borders (bright top-left → subtle mid → crisp bottom-right)
    val RimTop = Color(0x52FFFFFF)
    val RimMid = Color(0x1AFFFFFF)
    val RimBottom = Color(0x29FFFFFF)
    val Hairline = Color(0x1FFFFFFF)
    val HairlineStrong = Color(0x33FFFFFF)

    // Solid monochrome accents
    val PureWhite = Color(0xFFFFFFFF)
    val PureBlack = Color(0xFF000000)
    val Graphite = Color(0xFF2C2C2E)
    val GraphiteLight = Color(0xFF3A3A3C)
    val Charcoal = Color(0xFF1C1C1E)

    // Text hierarchy
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xA6FFFFFF)   // 65%
    val TextMuted = Color(0x73FFFFFF)       // 45%
    val TextDisabled = Color(0x47FFFFFF)    // 28%

    // Semantic monochrome aliases (kept strictly B&W)
    val Accent = PureWhite
    val OnAccent = PureBlack
    val Divider = Hairline
    val Surface = GlassSurface
    val SurfaceElevated = GlassControl
    val StatusActive = PureWhite
    val StatusPaused = Color(0x66FFFFFF)
    val StatusWarning = PureWhite
}

private val ScrollCutTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 36.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.9).sp,
        color = ScrollCutColors.TextPrimary
    ),
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp,
        color = ScrollCutColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        color = ScrollCutColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        color = ScrollCutColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
        color = ScrollCutColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
        color = ScrollCutColors.TextMuted
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        color = ScrollCutColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
        color = ScrollCutColors.TextMuted
    )
)

private val ScrollCutMonochromeColorScheme = darkColorScheme(
    primary = ScrollCutColors.PureWhite,
    onPrimary = ScrollCutColors.PureBlack,
    secondary = Color(0xFFD1D1D6),
    onSecondary = ScrollCutColors.PureBlack,
    background = ScrollCutColors.Background,
    onBackground = ScrollCutColors.TextPrimary,
    surface = Color(0xFF141416),
    onSurface = ScrollCutColors.TextPrimary,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = ScrollCutColors.TextSecondary,
    outline = ScrollCutColors.Hairline,
    outlineVariant = ScrollCutColors.Hairline
)

@Composable
fun ScrollCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScrollCutMonochromeColorScheme,
        typography = ScrollCutTypography,
        content = content
    )
}
