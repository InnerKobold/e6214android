package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassPanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesBottomSheet(
    tagUpdatesCount: Int,
    poolUpdatesCount: Int,
    isChecking: Boolean,
    onDismiss: () -> Unit,
    onOpenFollowedTags: () -> Unit,
    onOpenFollowedPools: () -> Unit,
    onCheckNow: () -> Unit,
    onClearAll: () -> Unit
) {
    val total = tagUpdatesCount + poolUpdatesCount
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LiquidGlassColors.PanelElevated,
        contentColor = LiquidGlassColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Pets,
                    contentDescription = null,
                    tint = if (total > 0) LiquidGlassColors.Pink else LiquidGlassColors.Cyan
                )
                Text(
                    text = if (total > 0) "Followed Updates ($total)" else "Followed Updates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(
                        cornerRadius = 14.dp,
                        tint = LiquidGlassColors.Pink,
                        tintOpacity = if (tagUpdatesCount > 0) 0.10f else 0.03f
                    )
                    .clickable {
                        onDismiss()
                        onOpenFollowedTags()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (tagUpdatesCount > 0) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = if (tagUpdatesCount > 0) LiquidGlassColors.Pink else LiquidGlassColors.TextSecondary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Followed Tags",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (tagUpdatesCount == 1) "1 New Post Available" else "$tagUpdatesCount New Posts Available",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (tagUpdatesCount > 0) LiquidGlassColors.Pink else LiquidGlassColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(
                        cornerRadius = 14.dp,
                        tint = LiquidGlassColors.Purple,
                        tintOpacity = if (poolUpdatesCount > 0) 0.10f else 0.03f
                    )
                    .clickable {
                        onDismiss()
                        onOpenFollowedPools()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoStories,
                    contentDescription = null,
                    tint = if (poolUpdatesCount > 0) LiquidGlassColors.Purple else LiquidGlassColors.TextSecondary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Followed Pools",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (poolUpdatesCount == 1) "1 New Pool Page Available" else "$poolUpdatesCount New Pool Pages Available",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (poolUpdatesCount > 0) LiquidGlassColors.Purple else LiquidGlassColors.TextSecondary
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPillButton(
                    onClick = onCheckNow,
                    enabled = !isChecking,
                    isProminent = true,
                    tint = LiquidGlassColors.Cyan,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Text(if (isChecking) "Checking…" else "Check Now", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                }

                if (total > 0) {
                    LiquidGlassPillButton(
                        onClick = {
                            onClearAll()
                            onDismiss()
                        },
                        tint = LiquidGlassColors.Green
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = LiquidGlassColors.Green)
                        Text("Clear All ($total)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
