package com.scrollcut.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.ui.components.DebugInspectorSheet
import com.scrollcut.app.ui.components.PermissionBanner
import com.scrollcut.app.ui.components.SettingToggleRow
import com.scrollcut.app.ui.theme.ScrollCutColors
import com.scrollcut.app.ui.theme.ScrollCutTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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

    var showInspectorSheet by remember { mutableStateOf(false) }

    val serviceReady = serviceConnected || enabledInSettings
    val anyBlockerEnabled = settings.instagramEnabled || settings.youtubeEnabled
    val protectionActive = serviceReady && anyBlockerEnabled

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ScrollCutColors.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Header — mirrors the ScrollCut Chrome extension popup.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ScrollCutColors.Purple, ScrollCutColors.Indigo)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SC",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "ScrollCut",
                        color = ScrollCutColors.PurpleSoft,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Scroll less. Live more.",
                        color = ScrollCutColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (!serviceReady) {
                PermissionBanner(
                    onEnableClick = onOpenAccessibilitySettings,
                    onOpenAppInfoClick = onOpenAppInfo
                )
                Spacer(modifier = Modifier.height(18.dp))
            }

            // Stats card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ScrollCutColors.Surface,
                border = BorderStroke(1.dp, ScrollCutColors.Divider)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Blocked so far",
                            color = ScrollCutColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (settings.reelsBlockedCount > 0 || settings.scrollsBlockedCount > 0) {
                            TextButton(onClick = { viewModel.resetStats() }) {
                                Text(
                                    text = "Reset",
                                    color = ScrollCutColors.TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StatColumn(
                            label = "Reels blocked",
                            value = settings.reelsBlockedCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatColumn(
                            label = "Swipes stopped",
                            value = settings.scrollsBlockedCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main settings card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ScrollCutColors.Surface,
                border = BorderStroke(1.dp, ScrollCutColors.Divider)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    SettingToggleRow(
                        title = "Block Instagram Reels",
                        description = "Bounce back to Home when you open the Reels tab or feed.",
                        checked = settings.instagramEnabled,
                        onCheckedChange = viewModel::setInstagramEnabled
                    )

                    HorizontalDivider(
                        color = ScrollCutColors.Divider,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingToggleRow(
                        title = "Allow Shared Reels",
                        description = "Watch a single Reel sent in DMs; blocks scrolling to the next.",
                        checked = settings.allowSharedReels,
                        enabled = settings.instagramEnabled,
                        onCheckedChange = viewModel::setAllowSharedReels
                    )

                    HorizontalDivider(
                        color = ScrollCutColors.Divider,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingToggleRow(
                        title = "Block YouTube Shorts",
                        description = "Bounce back to Home when you open the Shorts tab or viewer.",
                        checked = settings.youtubeEnabled,
                        onCheckedChange = viewModel::setYoutubeEnabled
                    )

                    HorizontalDivider(
                        color = ScrollCutColors.Divider,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    SettingToggleRow(
                        title = "Block Feedback Toast",
                        description = "Show a brief message whenever a Reel, Short, or scroll is blocked.",
                        checked = settings.showBlockFeedback,
                        enabled = anyBlockerEnabled,
                        onCheckedChange = viewModel::setShowBlockFeedback
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Developer / troubleshooting card for Instagram layout updates
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ScrollCutColors.Surface,
                border = BorderStroke(1.dp, ScrollCutColors.Divider)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    SettingToggleRow(
                        title = "View Inspector (Debug)",
                        description = "Log detected screens & view IDs locally if Instagram or YouTube updates its UI.",
                        checked = settings.debugInspectorEnabled,
                        onCheckedChange = viewModel::setDebugInspectorEnabled
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showInspectorSheet = true }) {
                            Text(
                                text = "Open Logs (${logs.size})",
                                color = ScrollCutColors.PurpleSoft,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(color = ScrollCutColors.Divider)
            Spacer(modifier = Modifier.height(14.dp))

            // Footer status row — mirrors extension popup footer.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val dotColor = when {
                    !serviceReady -> ScrollCutColors.StatusWarning
                    protectionActive -> ScrollCutColors.StatusActive
                    else -> ScrollCutColors.StatusPaused
                }
                val statusText = when {
                    !serviceReady -> "Enable Accessibility Service to activate"
                    settings.instagramEnabled && settings.youtubeEnabled ->
                        "Instagram Reels & YouTube Shorts blocking is active"
                    settings.instagramEnabled -> "Instagram Reels blocking is active"
                    settings.youtubeEnabled -> "YouTube Shorts blocking is active"
                    else -> "ScrollCut protection is paused"
                }

                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusText,
                    color = ScrollCutColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Runs 100% on-device · No internet permission",
                color = ScrollCutColors.TextMuted,
                fontSize = 11.sp
            )
        }
    }

    if (showInspectorSheet) {
        DebugInspectorSheet(
            logs = logs,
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
private fun StatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            color = ScrollCutColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = ScrollCutColors.TextMuted,
            fontSize = 12.sp
        )
    }
}
