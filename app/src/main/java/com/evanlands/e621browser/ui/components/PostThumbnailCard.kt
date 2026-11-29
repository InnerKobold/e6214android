package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.ui.theme.LiquidGlassColors

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PostThumbnailCard(
    post: E621Post,
    isSelected: Boolean,
    isFavoriting: Boolean,
    autoplayGifs: Boolean,
    onSelect: () -> Unit,
    onQuickLook: () -> Unit,
    onToggleFavorite: () -> Unit,
    onQuickDownload: () -> Unit,
    onSaveAs: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    modifier: Modifier = Modifier,
    bottomLabel: String? = null,
    bottomLabelHighlight: Boolean = false,
    topStartOverlay: (@Composable BoxScope.() -> Unit)? = null
) {
    var showContextSheet by remember { mutableStateOf(false) }

    val imageModel = when {
        post.isAnimatedGif && autoplayGifs -> post.resolvedFileUrl ?: post.resolvedPreviewUrl
        post.isVideo || post.isFlash -> post.sample.url?.takeIf { it.isNotEmpty() } ?: post.resolvedPreviewUrl
        else -> post.resolvedSampleUrl ?: post.resolvedPreviewUrl
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(post.displayAspectRatio)
            .background(Color(0xFF0A111E))
            .combinedClickable(
                onClick = onSelect,
                onLongClick = { showContextSheet = true }
            )
    ) {
        AsyncImage(
            model = imageModel,
            contentDescription = "Post #${post.id}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Top badges + Favorite toggle (borderless floating overlays)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (topStartOverlay != null) {
                Box(content = topStartOverlay)
            } else {
                Text(
                    text = post.ratingShort,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .background(post.ratingColor.copy(alpha = 0.82f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (post.isVideo) {
                Row(
                    modifier = Modifier
                        .background(LiquidGlassColors.Cyan.copy(alpha = 0.84f), CircleShape)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = post.fileExtension.uppercase(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else if (post.isAnimatedGif) {
                Text(
                    text = "GIF",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .background(LiquidGlassColors.Purple.copy(alpha = 0.84f), CircleShape)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(LiquidGlassColors.Cyan, CircleShape)
                )
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(enabled = !isFavoriting, onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (post.isFavorited) "Remove from Favorites" else "Add to Favorites",
                    tint = if (post.isFavorited) LiquidGlassColors.Pink else Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Subtle translucent bottom gradient scrim for stats / pool page label
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                    )
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (bottomLabel != null) {
                Text(
                    text = bottomLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (bottomLabelHighlight) LiquidGlassColors.Pink else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (post.score.total >= 0) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                        contentDescription = null,
                        tint = when {
                            post.score.total > 0 -> LiquidGlassColors.Green
                            post.score.total < 0 -> LiquidGlassColors.Red
                            else -> Color.White.copy(alpha = 0.85f)
                        },
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = post.score.total.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = if (post.isFavorited) LiquidGlassColors.Pink else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = post.favCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.weight(1f))
            }
        }
    }

    if (showContextSheet) {
        ModalBottomSheet(
            onDismissRequest = { showContextSheet = false },
            containerColor = LiquidGlassColors.PanelElevated,
            contentColor = LiquidGlassColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Post #${post.id} • by ${post.artistSummary}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                SheetActionRow(Icons.Filled.Visibility, "Quick Look Post") {
                    showContextSheet = false
                    onQuickLook()
                }
                SheetActionRow(
                    if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (post.isFavorited) "Remove from Favorites" else "Add to Favorites",
                    tint = LiquidGlassColors.Pink
                ) {
                    showContextSheet = false
                    onToggleFavorite()
                }
                SheetActionRow(Icons.Filled.Download, "Quick Save to Downloads", tint = LiquidGlassColors.Cyan) {
                    showContextSheet = false
                    onQuickDownload()
                }
                SheetActionRow(Icons.Filled.SaveAs, "Save Media As…") {
                    showContextSheet = false
                    onSaveAs()
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                SheetActionRow(Icons.Filled.OpenInBrowser, "Open Post #${post.id} in Browser") {
                    showContextSheet = false
                    onOpenInBrowser()
                }
                SheetActionRow(Icons.Filled.Link, "Copy Post Link") {
                    showContextSheet = false
                    onCopyLink()
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = LiquidGlassColors.TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = LiquidGlassColors.TextPrimary)
    }
}
