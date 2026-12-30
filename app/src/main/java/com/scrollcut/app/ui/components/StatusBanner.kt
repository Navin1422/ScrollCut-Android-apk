package com.scrollcut.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollcut.app.ui.theme.ScrollCutColors

@Composable
fun PermissionBanner(
    onEnableClick: () -> Unit,
    onOpenAppInfoClick: () -> Unit
) {
    var showRestrictedHint by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ScrollCutColors.WarningBg,
        border = BorderStroke(1.dp, ScrollCutColors.StatusWarning.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(ScrollCutColors.StatusWarning)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Accessibility access needed",
                    color = ScrollCutColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enable ScrollCut in Accessibility Settings so it can detect when Instagram Reels opens and bounce you back to Home.",
                color = ScrollCutColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onEnableClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScrollCutColors.Purple,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Enable ScrollCut Service",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRestrictedHint = !showRestrictedHint }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "See \"Restricted setting\" on Android 13+?",
                    color = ScrollCutColors.StatusWarning,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = if (showRestrictedHint) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ScrollCutColors.StatusWarning,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = showRestrictedHint) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = "1. Open App Info below\n2. Tap the 3-dot menu (top right)\n3. Tap \"Allow restricted settings\"\n4. Return and enable ScrollCut in Accessibility",
                        color = ScrollCutColors.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Open App Info →",
                        color = ScrollCutColors.PurpleSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { onOpenAppInfoClick() }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
