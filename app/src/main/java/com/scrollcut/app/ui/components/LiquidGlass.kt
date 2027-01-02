package com.scrollcut.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.ui.theme.ScrollCutColors

/**
 * Subtle monochrome light field over pure OLED black so Liquid Glass cards
 * and floating capsules have authentic tonal depth to refract.
 */
@Composable
fun MonochromeAmbientBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ScrollCutColors.Background)

        // Upper-right cool monochrome spotlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x24FFFFFF),
                    Color(0x0AFFFFFF),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.88f, size.height * 0.08f),
                radius = size.width * 0.95f
            ),
            radius = size.width * 0.95f,
            center = Offset(size.width * 0.88f, size.height * 0.08f)
        )

        // Mid-left soft sheen behind hero cards
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x16FFFFFF),
                    Color(0x05FFFFFF),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.08f, size.height * 0.36f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.08f, size.height * 0.36f)
        )

        // Subtle lower-center glow behind the floating dock
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x1AFFFFFF),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.50f, size.height * 0.94f),
                radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f,
            center = Offset(size.width * 0.50f, size.height * 0.94f)
        )
    }
}

/**
 * Reusable Liquid Glass container featuring translucent layered fill,
 * inner top sheen, and directional specular rim lighting.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    fillBrush: Brush? = null,
    borderWidth: Dp = 0.75.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val backgroundBrush = fillBrush ?: if (elevated) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xE0262629),
                Color(0xD618181B),
                Color(0xDC111113)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x22FFFFFF),
                Color(0x10FFFFFF),
                Color(0x0BFFFFFF)
            )
        )
    }

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            if (elevated) Color(0x66FFFFFF) else Color(0x3DFFFFFF),
            Color(0x12FFFFFF),
            Color(0x0AFFFFFF),
            if (elevated) Color(0x38FFFFFF) else Color(0x24FFFFFF)
        )
    )

    Box(
        modifier = modifier
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 22.dp,
                        shape = shape,
                        ambientColor = Color.Black,
                        spotColor = Color.Black
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(brush = backgroundBrush)
            .border(width = borderWidth, brush = rimBrush, shape = shape),
        content = content
    )
}

/**
 * Floating circular Liquid Glass icon button (matches Apple Music's trailing
 * header avatar button and detached Search glass circle).
 */
@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    elevated: Boolean = false,
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val fillBrush = if (selected) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE5E5EA))
        )
    } else if (elevated) {
        Brush.verticalGradient(
            colors = listOf(Color(0xE82A2A2E), Color(0xDC161618))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0x2BFFFFFF), Color(0x14FFFFFF))
        )
    }

    LiquidGlassSurface(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = CircleShape,
        elevated = elevated,
        fillBrush = fillBrush,
        borderWidth = if (selected) 0.dp else 0.75.dp,
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    elevated: Boolean,
    fillBrush: Brush?,
    borderWidth: Dp,
    contentAlignment: Alignment,
    content: @Composable BoxScope.() -> Unit
) {
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            if (elevated) Color(0x6EFFFFFF) else Color(0x47FFFFFF),
            Color(0x14FFFFFF),
            Color(0x2EFFFFFF)
        )
    )

    Box(
        modifier = modifier
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 20.dp,
                        shape = shape,
                        ambientColor = Color.Black,
                        spotColor = Color.Black
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                brush = fillBrush ?: Brush.verticalGradient(
                    colors = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF))
                )
            )
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(width = borderWidth, brush = rimBrush, shape = shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Crisp monochrome iOS 27 pill switch: solid white track with black thumb when ON,
 * translucent graphite track with white thumb when OFF.
 */
@Composable
fun IosMonochromeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) ScrollCutColors.PureWhite else Color(0x3D787880),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "switchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) ScrollCutColors.PureBlack else ScrollCutColors.PureWhite,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "switchOffset"
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.5.dp,
                color = if (checked) Color.Transparent else Color(0x2EFFFFFF),
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(26.dp)
                .height(26.dp)
                .shadow(
                    elevation = if (checked) 1.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * High-contrast monochrome status pill badge.
 */
@Composable
fun StatusPill(
    text: String,
    inverted: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (inverted) ScrollCutColors.PureWhite else Color(0x26FFFFFF))
            .border(
                width = if (inverted) 0.dp else 0.5.dp,
                color = Color(0x38FFFFFF),
                shape = CircleShape
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (inverted) ScrollCutColors.PureBlack else ScrollCutColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp
        )
    }
}

/**
 * Minimal animated equalizer bars indicating live protection (Apple Music cue).
 */
@Composable
fun EqualizerBars(
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = ScrollCutColors.PureWhite
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(560, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(430, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val heights = if (active) listOf(bar1, bar2, bar3) else listOf(0.28f, 0.28f, 0.28f)
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((14f * frac).dp)
                    .clip(CircleShape)
                    .background(if (active) color else color.copy(alpha = 0.45f))
            )
        }
    }
}

/**
 * Monochrome vinyl / geometric album artwork for ScrollCut (used in the
 * mini-player, header, and full-screen Now Protecting sheet).
 */
@Composable
fun ScrollCutArtwork(
    active: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    showMonogram: Boolean = true
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = if (active) {
                        listOf(Color(0xFFFFFFFF), Color(0xFFD8D8DC), Color(0xFF8E8E93))
                    } else {
                        listOf(Color(0xFF2C2C2E), Color(0xFF141416), Color(0xFF0A0A0B))
                    }
                )
            )
            .border(
                width = 0.75.dp,
                color = if (active) Color(0x80FFFFFF) else Color(0x2EFFFFFF),
                shape = RoundedCornerShape(cornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeColor = if (active) Color(0x1F000000) else Color(0x18FFFFFF)
            listOf(0.28f, 0.38f, 0.48f, 0.58f).forEach { factor ->
                drawCircle(
                    color = strokeColor,
                    radius = size.minDimension * factor,
                    center = center,
                    style = Stroke(width = size.minDimension * 0.008f)
                )
            }
            // Diagonal cut slash evoking ScrollCut
            drawLine(
                color = if (active) Color(0x28000000) else Color(0x24FFFFFF),
                start = Offset(size.width * 0.16f, size.height * 0.84f),
                end = Offset(size.width * 0.84f, size.height * 0.16f),
                strokeWidth = size.minDimension * 0.014f,
                cap = StrokeCap.Round
            )
        }
        if (showMonogram) {
            Text(
                text = "SC",
                color = if (active) ScrollCutColors.PureBlack else ScrollCutColors.PureWhite,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = (-0.5).sp
            )
        }
    }
}

/**
 * Editorial geometric artwork for the Home featured blocker cards (styled like
 * Apple Music album covers in strict black & white).
 */
@Composable
fun BlockerCardArtwork(
    isInstagram: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val bgColors = if (enabled) {
            if (isInstagram) {
                listOf(Color(0xFFFFFFFF), Color(0xFFDCDCE0), Color(0xFF9C9CA3))
            } else {
                listOf(Color(0xFF1E1E21), Color(0xFF101012), Color(0xFF000000))
            }
        } else {
            listOf(Color(0xFF19191B), Color(0xFF0E0E10))
        }
        drawRect(brush = Brush.linearGradient(colors = bgColors))

        val ink = if (enabled && isInstagram) Color(0xFF000000) else Color(0xFFFFFFFF)
        val softInk = ink.copy(alpha = if (enabled) 0.18f else 0.09f)

        if (isInstagram) {
            // Concentric rounded lens / reel frame geometry
            val cardSize = size.minDimension * 0.56f
            val topLeft = Offset((size.width - cardSize) * 0.58f, size.height * 0.10f)
            drawRoundRect(
                color = softInk,
                topLeft = topLeft,
                size = Size(cardSize, cardSize),
                cornerRadius = CornerRadius(cardSize * 0.28f),
                style = Stroke(width = size.minDimension * 0.045f)
            )
            drawCircle(
                color = ink.copy(alpha = if (enabled) 0.78f else 0.22f),
                radius = cardSize * 0.21f,
                center = Offset(topLeft.x + cardSize / 2f, topLeft.y + cardSize / 2f),
                style = Stroke(width = size.minDimension * 0.032f)
            )
            drawCircle(
                color = ink.copy(alpha = if (enabled) 0.78f else 0.22f),
                radius = cardSize * 0.055f,
                center = Offset(topLeft.x + cardSize * 0.76f, topLeft.y + cardSize * 0.24f)
            )
            // Cut line through the reel
            drawLine(
                color = ink.copy(alpha = if (enabled) 0.85f else 0.20f),
                start = Offset(size.width * 0.22f, size.height * 0.52f),
                end = Offset(size.width * 0.88f, size.height * 0.08f),
                strokeWidth = size.minDimension * 0.022f,
                cap = StrokeCap.Round
            )
        } else {
            // Vertical Shorts card & stylized cut play silhouette
            val w = size.minDimension * 0.42f
            val h = size.minDimension * 0.58f
            val ox = size.width * 0.50f
            val oy = size.height * 0.08f
            drawRoundRect(
                color = softInk,
                topLeft = Offset(ox, oy),
                size = Size(w, h),
                cornerRadius = CornerRadius(w * 0.24f),
                style = Stroke(width = size.minDimension * 0.035f)
            )
            // Play triangle inside
            val cx = ox + w * 0.52f
            val cy = oy + h * 0.50f
            val r = w * 0.22f
            val triangle = Path().apply {
                moveTo(cx - r * 0.55f, cy - r * 0.72f)
                lineTo(cx + r * 0.85f, cy)
                lineTo(cx - r * 0.55f, cy + r * 0.72f)
                close()
            }
            drawPath(
                path = triangle,
                color = ink.copy(alpha = if (enabled) 0.90f else 0.25f)
            )
            // Diagonal cut line
            drawLine(
                color = ink.copy(alpha = if (enabled) 0.70f else 0.18f),
                start = Offset(size.width * 0.34f, size.height * 0.58f),
                end = Offset(size.width * 0.94f, size.height * 0.12f),
                strokeWidth = size.minDimension * 0.022f,
                cap = StrokeCap.Round
            )
        }

        // Bottom readability scrim
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color(0xD9000000)
                )
            )
        )
    }
}
