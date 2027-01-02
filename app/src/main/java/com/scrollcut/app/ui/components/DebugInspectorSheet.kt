package com.scrollcut.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.data.DebugLogEntry
import com.scrollcut.app.ui.theme.ScrollCutColors

/**
 * Monochrome View Inspector modal styled like Apple Music's Search / Lyrics sheet,
 * with live filtering, quick debug capture toggle, Copy, and Clear controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugInspectorSheet(
    logs: List<DebugLogEntry>,
    inspectorEnabled: Boolean,
    onToggleInspector: (Boolean) -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filteredLogs = remember(logs, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) logs
        else logs.filter {
            it.tag.contains(trimmed, ignoreCase = true) ||
                it.message.contains(trimmed, ignoreCase = true) ||
                it.timestamp.contains(trimmed, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E0E10),
        contentColor = ScrollCutColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0x47FFFFFF))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Inspector",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        color = ScrollCutColors.TextPrimary
                    )
                    Text(
                        text = "${filteredLogs.size} of ${logs.size} events",
                        fontSize = 12.sp,
                        color = ScrollCutColors.TextMuted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassCircleButton(
                        onClick = { if (logs.isNotEmpty()) onCopyLogs() },
                        size = 38.dp,
                        modifier = Modifier.alpha(if (logs.isNotEmpty()) 1f else 0.35f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Logs",
                            tint = ScrollCutColors.PureWhite,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    LiquidGlassCircleButton(
                        onClick = { if (logs.isNotEmpty()) onClearLogs() },
                        size = 38.dp,
                        modifier = Modifier.alpha(if (logs.isNotEmpty()) 1f else 0.35f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear Logs",
                            tint = ScrollCutColors.PureWhite,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick toggle pill for live capture
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleInspector(!inspectorEnabled) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Capture View IDs",
                            color = ScrollCutColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (inspectorEnabled) "Recording Instagram & YouTube events locally"
                            else "Turn on to debug app layout updates",
                            color = ScrollCutColors.TextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    IosMonochromeSwitch(
                        checked = inspectorEnabled,
                        onCheckedChange = onToggleInspector
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Apple Music style capsule search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x1CFFFFFF))
                    .border(0.5.dp, Color(0x28FFFFFF), CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = ScrollCutColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Filter by tag or view ID",
                            color = ScrollCutColors.TextMuted,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = ScrollCutColors.TextPrimary,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(ScrollCutColors.PureWhite),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = ScrollCutColors.TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { query = "" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Monospace console
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 210.dp, max = 420.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ScrollCutColors.Background)
                    .border(0.5.dp, ScrollCutColors.Hairline, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                if (filteredLogs.isEmpty()) {
                    Text(
                        text = if (logs.isEmpty()) "No events captured yet." else "No logs match \"$query\".",
                        color = ScrollCutColors.TextMuted,
                        fontSize = 12.5.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredLogs) { entry ->
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0x26FFFFFF))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = entry.tag,
                                            color = ScrollCutColors.PureWhite,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        text = entry.timestamp,
                                        color = ScrollCutColors.TextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.message,
                                    color = ScrollCutColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = ScrollCutColors.Hairline, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
