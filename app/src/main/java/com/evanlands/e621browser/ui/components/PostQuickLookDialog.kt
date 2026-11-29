package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel

@Composable
fun PostQuickLookDialog(
    post: E621Post,
    settings: AppSettingsState,
    isFavoriting: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickSave: (E621Post) -> Unit,
    onOpenInInspector: (E621Post) -> Unit,
    onOpenFullscreen: (E621Post) -> Unit
) {
    var useOriginalResolution by remember(post.id, settings.useSampleForViewing) {
        mutableStateOf(!settings.useSampleForViewing)
    }
    val uriHandler = LocalUriHandler.current
    val webUrl = "https://${settings.host.rawValue}/posts/${post.id}"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.76f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .fillMaxHeight(0.88f)
                    .liquidGlassPanel(cornerRadius = 20.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.05f)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = LiquidGlassColors.Cyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Post #${post.id}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = post.ratingDisplay,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .background(post.ratingColor.copy(alpha = 0.85f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "by ${post.artistSummary} • ${post.dimensionsText} • ${post.fileExtension.uppercase()} (${post.formattedFileSize})",
                            fontSize = 11.sp,
                            color = LiquidGlassColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Quick Look")
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                PostMediaViewer(
                    post = post,
                    useOriginalResolution = useOriginalResolution,
                    onToggleOriginalResolution = { useOriginalResolution = !useOriginalResolution },
                    muteVideosByDefault = settings.muteVideosByDefault,
                    userAgent = settings.userAgent,
                    onToggleFullscreen = { onOpenFullscreen(post) },
                    onOpenInBrowser = { uriHandler.openUri(webUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .liquidGlassCapsule()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                if (post.score.total >= 0) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                tint = if (post.score.total >= 0) LiquidGlassColors.Green else LiquidGlassColors.Red,
                                modifier = Modifier.size(12.dp)
                            )
                            Text("${post.score.total}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = if (post.isFavorited) LiquidGlassColors.Pink else LiquidGlassColors.TextSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text("${post.favCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    LiquidGlassPillButton(
                        onClick = { onToggleFavorite(post) },
                        enabled = !isFavoriting,
                        isProminent = true,
                        tint = if (post.isFavorited) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(if (post.isFavorited) "Favorited" else "Favorite", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    LiquidGlassPillButton(
                        onClick = { onQuickSave(post) },
                        tint = LiquidGlassColors.AccentBlue,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Save", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    LiquidGlassPillButton(
                        onClick = {
                            onDismiss()
                            onOpenInInspector(post)
                        },
                        tint = LiquidGlassColors.Purple,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Inspect", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
