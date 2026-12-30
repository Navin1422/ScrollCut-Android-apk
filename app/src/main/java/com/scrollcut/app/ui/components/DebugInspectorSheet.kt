package com.scrollcut.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.data.DebugLogEntry
import com.scrollcut.app.ui.theme.ScrollCutColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugInspectorSheet(
    logs: List<DebugLogEntry>,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ScrollCutColors.Surface,
        contentColor = ScrollCutColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View Inspector Logs",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = ScrollCutColors.PurpleSoft
                )
                Row {
                    TextButton(onClick = onCopyLogs, enabled = logs.isNotEmpty()) {
                        Text("Copy", color = ScrollCutColors.PurpleSoft, fontSize = 12.sp)
                    }
                    TextButton(onClick = onClearLogs, enabled = logs.isNotEmpty()) {
                        Text("Clear", color = ScrollCutColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            Text(
                text = "Turn on View Inspector above, open Instagram Reels or DMs, then check detected screens and view IDs here.",
                color = ScrollCutColors.TextMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 420.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ScrollCutColors.Background)
                    .padding(12.dp)
            ) {
                if (logs.isEmpty()) {
                    Text(
                        text = "No events captured yet.",
                        color = ScrollCutColors.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(logs) { entry ->
                            Column {
                                Text(
                                    text = "${entry.timestamp}  [${entry.tag}]",
                                    color = ScrollCutColors.PurpleSoft,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = entry.message,
                                    color = ScrollCutColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = ScrollCutColors.Divider)
                            }
                        }
                    }
                }
            }
        }
    }
}
