package com.scrollcut.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.data.ScrollCutSettings
import com.scrollcut.app.ui.theme.ScrollCutColors

/**
 * Full-screen monochrome "Now Protecting" sheet modeled directly on the
 * Apple Music iOS 27 Now Playing experience.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowProtectingSheet(
    settings: ScrollCutSettings,
    serviceReady: Boolean,
    protectionActive: Boolean,
    onToggleInstagram: (Boolean) -> Unit,
    onToggleYoutube: (Boolean) -> Unit,
    onToggleAllowShared: (Boolean) -> Unit,
    onToggleFeedback: (Boolean) -> Unit,
    onMasterToggle: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    val artScale by animateFloatAsState(
        targetValue = if (protectionActive) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "artScale"
    )

    val totalBlocked = settings.reelsBlockedCount + settings.scrollsBlockedCount
    val reelsFraction = if (totalBlocked > 0) {
        (settings.reelsBlockedCount.toFloat() / totalBlocked.toFloat()).coerceIn(0.06f, 0.94f)
    } else {
        if (protectionActive) 0.5f else 0f
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A0A0C),
        contentColor = ScrollCutColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(40.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0x4DFFFFFF))
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x22FFFFFF),
                            Color(0xFF0A0A0C),
                            Color(0xFF000000)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .padding(top = 12.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large square hero artwork (Apple Music Now Playing centerpiece)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .aspectRatio(1f)
                        .scale(artScale)
                        .shadow(
                            elevation = if (protectionActive) 34.dp else 10.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color.Black,
                            spotColor = Color(0x40FFFFFF)
                        )
                ) {
                    ScrollCutArtwork(
                        active = protectionActive,
                        cornerRadius = 28.dp,
                        showMonogram = false,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SC",
                            color = if (protectionActive) ScrollCutColors.PureBlack else ScrollCutColors.PureWhite,
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-3).sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            text = when {
                                !serviceReady -> "SETUP NEEDED"
                                protectionActive -> "PROTECTING"
                                else -> "PAUSED"
                            },
                            inverted = !protectionActive
                        )
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                // Title & subtitle row (mirrors track name + artist + trailing badge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !serviceReady -> "Enable Accessibility"
                                protectionActive -> "Active Protection"
                                else -> "Protection Paused"
                            },
                            color = ScrollCutColors.TextPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                !serviceReady -> "ScrollCut needs system permission"
                                settings.instagramEnabled && settings.youtubeEnabled ->
                                    "Instagram Reels · YouTube Shorts"
                                settings.instagramEnabled -> "Instagram Reels only"
                                settings.youtubeEnabled -> "YouTube Shorts only"
                                else -> "Tap play to resume blocking"
                            },
                            color = ScrollCutColors.TextSecondary,
                            fontSize = 15.sp
                        )
                    }
                    LiquidGlassCircleButton(
                        onClick = {
                            onDismiss()
                            onOpenAccessibilitySettings()
                        },
                        size = 38.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Accessibility Settings",
                            tint = ScrollCutColors.PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Monochrome scrubber-style stats bar (Reels vs Swipes stopped)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color(0x2EFFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(reelsFraction)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(ScrollCutColors.PureWhite)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${settings.reelsBlockedCount} reels",
                            color = ScrollCutColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$totalBlocked total",
                            color = ScrollCutColors.TextMuted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${settings.scrollsBlockedCount} swipes",
                            color = ScrollCutColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                // Apple Music style transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Toggle Instagram Reels
                    TransportToggleButton(
                        icon = Icons.Rounded.Smartphone,
                        label = "IG",
                        active = settings.instagramEnabled,
                        onClick = { onToggleInstagram(!settings.instagramEnabled) }
                    )

                    // Primary circular Play / Pause master button
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black,
                                spotColor = Color(0x40FFFFFF)
                            )
                            .clip(CircleShape)
                            .background(ScrollCutColors.PureWhite)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (serviceReady) {
                                    onMasterToggle()
                                } else {
                                    onDismiss()
                                    onOpenAccessibilitySettings()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                !serviceReady -> Icons.Rounded.Settings
                                protectionActive -> Icons.Rounded.Pause
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = "Master Protection Toggle",
                            tint = ScrollCutColors.PureBlack,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Toggle YouTube Shorts
                    TransportToggleButton(
                        icon = Icons.Rounded.VideoLibrary,
                        label = "YT",
                        active = settings.youtubeEnabled,
                        onClick = { onToggleYoutube(!settings.youtubeEnabled) }
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Bottom utility bar (like AirPlay / Lyrics / Queue in Apple Music)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomUtilityAction(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "DMs",
                        active = settings.allowSharedReels && settings.instagramEnabled,
                        enabled = settings.instagramEnabled,
                        onClick = { onToggleAllowShared(!settings.allowSharedReels) }
                    )
                    BottomUtilityAction(
                        icon = Icons.Rounded.NotificationsNone,
                        label = "Toast",
                        active = settings.showBlockFeedback && (settings.instagramEnabled || settings.youtubeEnabled),
                        enabled = settings.instagramEnabled || settings.youtubeEnabled,
                        onClick = { onToggleFeedback(!settings.showBlockFeedback) }
                    )
                    BottomUtilityAction(
                        icon = Icons.Rounded.Search,
                        label = "Logs",
                        active = false,
                        enabled = true,
                        onClick = {
                            onDismiss()
                            onOpenLogs()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) ScrollCutColors.PureWhite else ScrollCutColors.TextDisabled,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (active) ScrollCutColors.PureWhite else ScrollCutColors.TextDisabled,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BottomUtilityAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Color(0x26FFFFFF) else Color.Transparent)
            .border(
                width = if (active) 0.5.dp else 0.dp,
                color = if (active) Color(0x47FFFFFF) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) ScrollCutColors.PureWhite else ScrollCutColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (active) ScrollCutColors.PureWhite else ScrollCutColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
