package com.scrollcut.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.data.ScrollCutSettings
import com.scrollcut.app.ui.components.BlockerCardArtwork
import com.scrollcut.app.ui.components.DebugInspectorSheet
import com.scrollcut.app.ui.components.FloatingBottomDock
import com.scrollcut.app.ui.components.GroupedListCard
import com.scrollcut.app.ui.components.GroupedListDivider
import com.scrollcut.app.ui.components.LiquidGlassCircleButton
import com.scrollcut.app.ui.components.LiquidGlassSurface
import com.scrollcut.app.ui.components.MonochromeAmbientBackdrop
import com.scrollcut.app.ui.components.NowProtectingSheet
import com.scrollcut.app.ui.components.PermissionBanner
import com.scrollcut.app.ui.components.ScrollCutTab
import com.scrollcut.app.ui.components.SectionHeader
import com.scrollcut.app.ui.components.SettingActionRow
import com.scrollcut.app.ui.components.SettingToggleRow
import com.scrollcut.app.ui.components.StatusPill
import com.scrollcut.app.ui.theme.ScrollCutColors
import com.scrollcut.app.ui.theme.ScrollCutTheme
import kotlinx.coroutines.flow.distinctUntilChanged

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            ScrollCutTheme {
                ScrollCutScreen(
                    viewModel = viewModel,
                    onOpenAccessibilitySettings = { openAccessibilitySettings() },
                    onOpenAppInfo = { openAppInfo() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAccessibilityState()
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun openAppInfo() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startActivity(intent)
    }
}

@Composable
private fun ScrollCutScreen(
    viewModel: MainViewModel,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val serviceConnected by viewModel.serviceConnected.collectAsState()
    val enabledInSettings by viewModel.isAccessibilityEnabledInSettings.collectAsState()
    val logs by viewModel.debugLogs.collectAsState()

    var selectedTab by remember { mutableStateOf(ScrollCutTab.Home) }
    var showInspectorSheet by remember { mutableStateOf(false) }
    var showNowProtectingSheet by remember { mutableStateOf(false) }

    // Remember last active pair when user pauses via the master play/pause button
    var lastActiveInstagram by remember { mutableStateOf(true) }
    var lastActiveYoutube by remember { mutableStateOf(true) }

    val serviceReady = serviceConnected || enabledInSettings
    val anyBlockerEnabled = settings.instagramEnabled || settings.youtubeEnabled
    val protectionActive = serviceReady && anyBlockerEnabled

    val homeScrollState = rememberScrollState()
    val controlsScrollState = rememberScrollState()
    val activeScrollState = if (selectedTab == ScrollCutTab.Home) homeScrollState else controlsScrollState

    // iOS 27 scroll-down compact dock behavior
    var dockCompact by remember { mutableStateOf(false) }
    var lastScrollValue by remember(selectedTab) { mutableIntStateOf(activeScrollState.value) }
    LaunchedEffect(activeScrollState) {
        dockCompact = false
        snapshotFlow { activeScrollState.value }
            .distinctUntilChanged()
            .collect { current ->
                val delta = current - lastScrollValue
                if (current <= 24) {
                    dockCompact = false
                } else if (delta > 16) {
                    dockCompact = true
                } else if (delta < -12) {
                    dockCompact = false
                }
                lastScrollValue = current
            }
    }

    val handleMasterToggle: () -> Unit = {
        if (anyBlockerEnabled) {
            lastActiveInstagram = settings.instagramEnabled
            lastActiveYoutube = settings.youtubeEnabled
            viewModel.setInstagramEnabled(false)
            viewModel.setYoutubeEnabled(false)
        } else {
            val restoreIg = if (lastActiveInstagram || lastActiveYoutube) lastActiveInstagram else true
            val restoreYt = if (lastActiveInstagram || lastActiveYoutube) lastActiveYoutube else true
            viewModel.setInstagramEnabled(restoreIg)
            viewModel.setYoutubeEnabled(restoreYt)
        }
    }

    val statusTitle = when {
        !serviceReady -> "Setup Required"
        protectionActive -> "Protection Active"
        else -> "Protection Paused"
    }
    val statusSubtitle = when {
        !serviceReady -> "Tap to enable Accessibility Service"
        settings.instagramEnabled && settings.youtubeEnabled -> "Instagram Reels · YouTube Shorts"
        settings.instagramEnabled -> "Instagram Reels only"
        settings.youtubeEnabled -> "YouTube Shorts only"
        else -> "Tap play to resume blocking"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Pure OLED black canvas with subtle monochrome ambient glow
        MonochromeAmbientBackdrop()

        // Scrollable tab content
        Crossfade(
            targetState = selectedTab,
            animationSpec = tween(220),
            label = "tabCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { tab ->
            when (tab) {
                ScrollCutTab.Home -> HomeTabContent(
                    scrollState = homeScrollState,
                    settings = settings,
                    serviceReady = serviceReady,
                    protectionActive = protectionActive,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenAppInfo = onOpenAppInfo,
                    onToggleInstagram = viewModel::setInstagramEnabled,
                    onToggleYoutube = viewModel::setYoutubeEnabled,
                    onResetStats = viewModel::resetStats,
                    onOpenControls = { selectedTab = ScrollCutTab.Controls },
                    onOpenNowProtecting = { showNowProtectingSheet = true }
                )

                ScrollCutTab.Controls -> ControlsTabContent(
                    scrollState = controlsScrollState,
                    settings = settings,
                    anyBlockerEnabled = anyBlockerEnabled,
                    logsCount = logs.size,
                    serviceReady = serviceReady,
                    onToggleInstagram = viewModel::setInstagramEnabled,
                    onToggleAllowShared = viewModel::setAllowSharedReels,
                    onToggleYoutube = viewModel::setYoutubeEnabled,
                    onToggleFeedback = viewModel::setShowBlockFeedback,
                    onToggleInspector = viewModel::setDebugInspectorEnabled,
                    onOpenLogs = { showInspectorSheet = true },
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenAppInfo = onOpenAppInfo,
                    onResetStats = viewModel::resetStats
                )
            }
        }

        // Bottom readability gradient behind the floating Liquid Glass dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(172.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xB3000000),
                            Color(0xF0000000)
                        )
                    )
                )
        )

        // Apple Music iOS 27 Floating Mini-Player + Tab Capsule + Detached Inspector Circle
        FloatingBottomDock(
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            onOpenInspector = { showInspectorSheet = true },
            inspectorActive = settings.debugInspectorEnabled,
            logsCount = logs.size,
            serviceReady = serviceReady,
            protectionActive = protectionActive,
            statusTitle = statusTitle,
            statusSubtitle = statusSubtitle,
            onMiniPlayerClick = { showNowProtectingSheet = true },
            onMasterToggle = handleMasterToggle,
            compact = dockCompact,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
    }

    if (showNowProtectingSheet) {
        NowProtectingSheet(
            settings = settings,
            serviceReady = serviceReady,
            protectionActive = protectionActive,
            onToggleInstagram = viewModel::setInstagramEnabled,
            onToggleYoutube = viewModel::setYoutubeEnabled,
            onToggleAllowShared = viewModel::setAllowSharedReels,
            onToggleFeedback = viewModel::setShowBlockFeedback,
            onMasterToggle = handleMasterToggle,
            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
            onOpenLogs = { showInspectorSheet = true },
            onDismiss = { showNowProtectingSheet = false }
        )
    }

    if (showInspectorSheet) {
        DebugInspectorSheet(
            logs = logs,
            inspectorEnabled = settings.debugInspectorEnabled,
            onToggleInspector = viewModel::setDebugInspectorEnabled,
            onCopyLogs = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText("ScrollCut Logs", viewModel.exportLogs())
                )
                Toast.makeText(context, "Logs copied", Toast.LENGTH_SHORT).show()
            },
            onClearLogs = viewModel::clearLogs,
            onDismiss = { showInspectorSheet = false }
        )
    }
}

@Composable
private fun HomeTabContent(
    scrollState: ScrollState,
    settings: ScrollCutSettings,
    serviceReady: Boolean,
    protectionActive: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onToggleInstagram: (Boolean) -> Unit,
    onToggleYoutube: (Boolean) -> Unit,
    onResetStats: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenNowProtecting: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 186.dp)
    ) {
        // Large Apple Music editorial header
        LargeTabHeader(
            title = "Home",
            subtitle = "ScrollCut · Scroll less. Live more.",
            trailingBadgeText = "SC",
            trailingActive = protectionActive,
            onTrailingClick = onOpenNowProtecting
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (!serviceReady) {
            PermissionBanner(
                onEnableClick = onOpenAccessibilitySettings,
                onOpenAppInfoClick = onOpenAppInfo
            )
            Spacer(modifier = Modifier.height(26.dp))
        }

        // Featured 2-column album-art-style blocker cards
        SectionHeader(
            title = "Blockers",
            actionLabel = "Edit",
            onActionClick = onOpenControls
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BlockerArtworkCard(
                title = "Instagram",
                subtitle = if (settings.instagramEnabled && settings.allowSharedReels) {
                    "Reels · DMs allowed"
                } else {
                    "Reels feed & tab"
                },
                enabled = settings.instagramEnabled,
                isInstagram = true,
                onClick = { onToggleInstagram(!settings.instagramEnabled) },
                modifier = Modifier.weight(1f)
            )
            BlockerArtworkCard(
                title = "YouTube",
                subtitle = "Shorts viewer & tab",
                enabled = settings.youtubeEnabled,
                isInstagram = false,
                onClick = { onToggleYoutube(!settings.youtubeEnabled) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Editorial stats shelf with tabular numerals
        SectionHeader(
            title = "Blocked so far",
            actionLabel = if (settings.reelsBlockedCount > 0 || settings.scrollsBlockedCount > 0) "Reset" else null,
            onActionClick = if (settings.reelsBlockedCount > 0 || settings.scrollsBlockedCount > 0) onResetStats else null
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatGlassCard(
                label = "Reels & Shorts",
                value = settings.reelsBlockedCount.toString(),
                caption = "Opened & bounced",
                modifier = Modifier.weight(1f)
            )
            StatGlassCard(
                label = "Swipes stopped",
                value = settings.scrollsBlockedCount.toString(),
                caption = "Next-reel blocks",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Quick glance summary rows
        SectionHeader(title = "At a glance")
        Spacer(modifier = Modifier.height(12.dp))
        GroupedListCard {
            SettingActionRow(
                title = "Shared Reels in DMs",
                subtitle = if (settings.allowSharedReels) {
                    "Watch one shared Reel; swiping blocked"
                } else {
                    "Shared Reels from DMs are also blocked"
                },
                trailingValue = if (settings.allowSharedReels) "On" else "Off",
                icon = Icons.Rounded.ChatBubbleOutline,
                onClick = onOpenControls
            )
            GroupedListDivider()
            SettingActionRow(
                title = "Block Feedback Toast",
                subtitle = "Brief confirmation on each block",
                trailingValue = if (settings.showBlockFeedback) "On" else "Off",
                icon = Icons.Rounded.NotificationsNone,
                onClick = onOpenControls
            )
            GroupedListDivider()
            SettingActionRow(
                title = "On-Device Privacy",
                subtitle = "Zero internet permission",
                trailingValue = "Local",
                icon = Icons.Rounded.Lock,
                onClick = onOpenAppInfo
            )
        }
    }
}

@Composable
private fun ControlsTabContent(
    scrollState: ScrollState,
    settings: ScrollCutSettings,
    anyBlockerEnabled: Boolean,
    logsCount: Int,
    serviceReady: Boolean,
    onToggleInstagram: (Boolean) -> Unit,
    onToggleAllowShared: (Boolean) -> Unit,
    onToggleYoutube: (Boolean) -> Unit,
    onToggleFeedback: (Boolean) -> Unit,
    onToggleInspector: (Boolean) -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onResetStats: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 186.dp)
    ) {
        LargeTabHeader(
            title = "Controls",
            subtitle = if (serviceReady) "Service connected · Local" else "Accessibility access needed",
            trailingBadgeText = null,
            trailingActive = serviceReady,
            onTrailingClick = onOpenAccessibilitySettings
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Blockers group
        SectionHeader(title = "Blockers")
        Spacer(modifier = Modifier.height(10.dp))
        GroupedListCard {
            SettingToggleRow(
                title = "Block Instagram Reels",
                description = "Bounce back to Home from the Reels tab or feed.",
                checked = settings.instagramEnabled,
                onCheckedChange = onToggleInstagram,
                icon = Icons.Rounded.Smartphone
            )
            GroupedListDivider()
            SettingToggleRow(
                title = "Allow Shared Reels",
                description = "Watch a single Reel from DMs; blocks swiping next.",
                checked = settings.allowSharedReels,
                enabled = settings.instagramEnabled,
                onCheckedChange = onToggleAllowShared,
                icon = Icons.Rounded.ChatBubbleOutline
            )
            GroupedListDivider()
            SettingToggleRow(
                title = "Block YouTube Shorts",
                description = "Bounce back to Home from the Shorts tab or viewer.",
                checked = settings.youtubeEnabled,
                onCheckedChange = onToggleYoutube,
                icon = Icons.Rounded.VideoLibrary
            )
            GroupedListDivider()
            SettingToggleRow(
                title = "Block Feedback Toast",
                description = "Show a brief message when a Reel, Short, or scroll is blocked.",
                checked = settings.showBlockFeedback,
                enabled = anyBlockerEnabled,
                onCheckedChange = onToggleFeedback,
                icon = Icons.Rounded.NotificationsNone
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Diagnostics group
        SectionHeader(title = "Diagnostics")
        Spacer(modifier = Modifier.height(10.dp))
        GroupedListCard {
            SettingToggleRow(
                title = "View Inspector",
                description = "Log detected screens & view IDs locally for layout updates.",
                checked = settings.debugInspectorEnabled,
                onCheckedChange = onToggleInspector,
                icon = Icons.Rounded.BugReport,
                badge = "DEBUG"
            )
            GroupedListDivider()
            SettingActionRow(
                title = "Inspector Logs",
                subtitle = "Filter, copy, or clear captured events",
                trailingValue = logsCount.toString(),
                icon = Icons.Rounded.Description,
                onClick = onOpenLogs
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        // System group
        SectionHeader(title = "System")
        Spacer(modifier = Modifier.height(10.dp))
        GroupedListCard {
            SettingActionRow(
                title = "Accessibility Settings",
                subtitle = if (serviceReady) "ScrollCut Blocker is enabled" else "Enable to start blocking",
                trailingValue = if (serviceReady) "On" else "Off",
                icon = Icons.Rounded.Shield,
                onClick = onOpenAccessibilitySettings
            )
            GroupedListDivider()
            SettingActionRow(
                title = "App Info",
                subtitle = "Allow restricted settings on Android 13+",
                icon = Icons.Rounded.Info,
                onClick = onOpenAppInfo
            )
            GroupedListDivider()
            SettingActionRow(
                title = "Reset Statistics",
                subtitle = "Clear blocked Reels and swipes counters",
                trailingValue = (settings.reelsBlockedCount + settings.scrollsBlockedCount).toString(),
                icon = Icons.Rounded.RestartAlt,
                enabled = settings.reelsBlockedCount > 0 || settings.scrollsBlockedCount > 0,
                onClick = onResetStats
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Runs 100% on-device · No internet permission · ScrollCut",
            color = ScrollCutColors.TextMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

@Composable
private fun LargeTabHeader(
    title: String,
    subtitle: String,
    trailingBadgeText: String?,
    trailingActive: Boolean,
    onTrailingClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = ScrollCutColors.TextPrimary,
                fontSize = 36.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.9).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = ScrollCutColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        LiquidGlassCircleButton(
            onClick = onTrailingClick,
            size = 42.dp,
            selected = trailingActive && trailingBadgeText != null
        ) {
            if (trailingBadgeText != null) {
                Text(
                    text = trailingBadgeText,
                    color = if (trailingActive) ScrollCutColors.PureBlack else ScrollCutColors.PureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Accessibility Status",
                    tint = ScrollCutColors.PureWhite,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun BlockerArtworkCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    isInstagram: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    LiquidGlassSurface(
        modifier = modifier
            .aspectRatio(0.86f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = RoundedCornerShape(24.dp),
        elevated = enabled
    ) {
        BlockerCardArtwork(
            isInstagram = isInstagram,
            enabled = enabled
        )

        // Top-left status pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            StatusPill(
                text = if (enabled) "ACTIVE" else "PAUSED",
                inverted = enabled
            )
        }

        // Bottom metadata overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                color = ScrollCutColors.PureWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color(0xB8FFFFFF),
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatGlassCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = label,
                color = ScrollCutColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                color = ScrollCutColors.TextPrimary,
                style = TextStyle(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.0).sp,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = caption,
                color = ScrollCutColors.TextMuted,
                fontSize = 11.5.sp
            )
        }
    }
}
