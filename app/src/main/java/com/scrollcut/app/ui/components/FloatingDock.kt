package com.scrollcut.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.ui.theme.ScrollCutColors

enum class ScrollCutTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Controls("Controls", Icons.Rounded.Tune)
}

/**
 * Apple Music iOS 27 docked floating bottom chrome:
 *  - Mini-player style live status accessory directly above the tab bar
 *  - Translucent Liquid Glass pill containing primary tabs
 *  - Detached circular Liquid Glass Search/Inspector button beside the pill
 */
@Composable
fun FloatingBottomDock(
    selectedTab: ScrollCutTab,
    onSelectTab: (ScrollCutTab) -> Unit,
    onOpenInspector: () -> Unit,
    inspectorActive: Boolean,
    logsCount: Int,
    serviceReady: Boolean,
    protectionActive: Boolean,
    statusTitle: String,
    statusSubtitle: String,
    onMiniPlayerClick: () -> Unit,
    onMasterToggle: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val dockScale by animateFloatAsState(
        targetValue = if (compact) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "dockScale"
    )
    val spacing by animateDpAsState(
        targetValue = if (compact) 6.dp else 10.dp,
        animationSpec = tween(220),
        label = "dockSpacing"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .scale(dockScale),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Mini-Player status accessory (mirrors .tabViewBottomAccessory)
        StatusMiniPlayer(
            serviceReady = serviceReady,
            protectionActive = protectionActive,
            title = statusTitle,
            subtitle = statusSubtitle,
            compact = compact,
            onClick = onMiniPlayerClick,
            onToggleClick = onMasterToggle
        )

        Spacer(modifier = Modifier.height(spacing))

        // Floating Tab Capsule + Detached Glass Inspector Circle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
                shape = CircleShape,
                elevated = true,
                fillBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xE8242427),
                        Color(0xDC161618),
                        Color(0xE60F0F11)
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScrollCutTab.entries.forEach { tab ->
                        FloatingTabItem(
                            tab = tab,
                            selected = selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Detached circular glass Search / Inspector button
            Box(contentAlignment = Alignment.TopEnd) {
                LiquidGlassCircleButton(
                    onClick = onOpenInspector,
                    size = 60.dp,
                    elevated = true
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Open View Inspector Logs",
                        tint = ScrollCutColors.PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (inspectorActive || logsCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, end = 12.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ScrollCutColors.PureWhite)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingTabItem(
    tab: ScrollCutTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pillBg by animateColorAsState(
        targetValue = if (selected) Color(0x28FFFFFF) else Color.Transparent,
        animationSpec = tween(180),
        label = "tabPill"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) ScrollCutColors.PureWhite else Color(0x9EFFFFFF),
        animationSpec = tween(180),
        label = "tabTint"
    )

    Column(
        modifier = modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(pillBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = contentTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            color = contentTint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.1.sp
        )
    }
}

@Composable
private fun StatusMiniPlayer(
    serviceReady: Boolean,
    protectionActive: Boolean,
    title: String,
    subtitle: String,
    compact: Boolean,
    onClick: () -> Unit,
    onToggleClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val height by animateDpAsState(
        targetValue = if (compact) 52.dp else 62.dp,
        animationSpec = tween(220),
        label = "miniPlayerHeight"
    )

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        fillBrush = Brush.verticalGradient(
            colors = listOf(
                Color(0xEB262629),
                Color(0xE018181B),
                Color(0xE8101012)
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact album-art thumbnail
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 42.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (protectionActive) ScrollCutColors.PureWhite else Color(0xFF2C2C2E)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!serviceReady) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = ScrollCutColors.PureWhite,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    EqualizerBars(
                        active = protectionActive,
                        color = if (protectionActive) ScrollCutColors.PureBlack else ScrollCutColors.PureWhite
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ScrollCutColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Text(
                        text = subtitle,
                        color = ScrollCutColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Quick Pause / Resume master action (or setup indicator)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x18FFFFFF))
                    .alpha(if (serviceReady) 1f else 0.7f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (serviceReady) onToggleClick() else onClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        !serviceReady -> Icons.Rounded.Shield
                        protectionActive -> Icons.Rounded.Pause
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = if (protectionActive) "Pause protection" else "Resume protection",
                    tint = ScrollCutColors.PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
