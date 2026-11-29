package com.evanlands.e621browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.PostMediaViewer
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PostGalleryScreen(
    posts: List<E621Post>,
    selectedPost: E621Post?,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    favoritingPostIds: Set<Int>,
    isDownloading: Boolean,
    onSelectPost: (E621Post) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickSave: (E621Post) -> Unit,
    onNextPage: () -> Unit,
    onOpenFullscreen: (E621Post) -> Unit,
    modifier: Modifier = Modifier
) {
    if (posts.isEmpty()) return

    val initialPage = remember(posts) {
        val idx = selectedPost?.let { sel -> posts.indexOfFirst { it.id == sel.id } } ?: 0
        idx.coerceIn(0, posts.lastIndex)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { posts.size })
    val filmstripState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    var useOriginalResolution by remember(settings.useSampleForViewing) {
        mutableStateOf(!settings.useSampleForViewing)
    }
    var isSlideshowPlaying by remember { mutableStateOf(false) }

    val activePost = posts.getOrElse(pagerState.currentPage) { posts.first() }

    LaunchedEffect(selectedPost?.id) {
        val targetIdx = selectedPost?.let { sel -> posts.indexOfFirst { it.id == sel.id } } ?: -1
        if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetIdx)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val current = posts.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        if (selectedPost?.id != current.id) {
            onSelectPost(current)
        }
        filmstripState.animateScrollToItem(pagerState.currentPage)
    }

    LaunchedEffect(isSlideshowPlaying, pagerState.currentPage, posts.size) {
        if (!isSlideshowPlaying) return@LaunchedEffect
        delay(4500)
        if (pagerState.currentPage + 1 < posts.size) {
            pagerState.animateScrollToPage(pagerState.currentPage + 1)
        } else {
            isSlideshowPlaying = false
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Gallery Info & Quick Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${pagerState.currentPage + 1} / ${posts.size}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .liquidGlassCapsule(isActive = true, tint = LiquidGlassColors.Cyan)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Post #${activePost.id} • ${activePost.artistSummary}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activePost.ratingDisplay} • ↑${activePost.score.total} • ♥${activePost.favCount} • ${activePost.dimensionsText}",
                    fontSize = 10.sp,
                    color = LiquidGlassColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!foldableState.isCompact) {
                LiquidGlassPillButton(
                    onClick = { useOriginalResolution = !useOriginalResolution },
                    isProminent = useOriginalResolution,
                    tint = LiquidGlassColors.Purple,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(
                        if (useOriginalResolution) Icons.Filled.AutoAwesome else Icons.Filled.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(if (useOriginalResolution) "Original" else "Sample", fontSize = 11.sp)
                }
            }

            LiquidGlassPillButton(
                onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                isProminent = isSlideshowPlaying,
                tint = LiquidGlassColors.Orange,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(
                    if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Slideshow",
                    modifier = Modifier.size(14.dp)
                )
            }

            LiquidGlassPillButton(
                onClick = { onQuickSave(activePost) },
                enabled = !isDownloading,
                tint = LiquidGlassColors.AccentBlue,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = "Quick Save", modifier = Modifier.size(14.dp))
            }

            LiquidGlassPillButton(
                onClick = { onToggleFavorite(activePost) },
                enabled = !favoritingPostIds.contains(activePost.id),
                isProminent = true,
                tint = if (activePost.isFavorited) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(
                    if (activePost.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Swipeable Stage + Prev/Next Buttons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .liquidGlassPanel(cornerRadius = 18.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.03f)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val item = posts[pageIndex]
                val webUrl = "https://${settings.host.rawValue}/posts/${item.id}"
                PostMediaViewer(
                    post = item,
                    useOriginalResolution = useOriginalResolution,
                    onToggleOriginalResolution = { useOriginalResolution = !useOriginalResolution },
                    muteVideosByDefault = settings.muteVideosByDefault,
                    userAgent = settings.userAgent,
                    onToggleFullscreen = { onOpenFullscreen(item) },
                    onOpenInBrowser = { uriHandler.openUri(webUrl) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassPillButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    tint = LiquidGlassColors.Cyan,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous", modifier = Modifier.size(20.dp))
                }

                if (pagerState.currentPage + 1 >= posts.size) {
                    LiquidGlassPillButton(
                        onClick = onNextPage,
                        isProminent = true,
                        tint = LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Filled.FastForward, contentDescription = "Next Page", modifier = Modifier.size(18.dp))
                        Text("Next Page", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    LiquidGlassPillButton(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        tint = LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Horizontal Filmstrip Scrubber
        LazyRow(
            state = filmstripState,
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.03f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(posts, key = { _, p -> p.id }) { index, item ->
                val isSelected = index == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = if (isSelected) 1.05f else 0.95f
                            scaleY = if (isSelected) 1.05f else 0.95f
                            alpha = if (isSelected) 1f else 0.72f
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) LiquidGlassColors.Cyan else Color.White.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                ) {
                    AsyncImage(
                        model = item.resolvedPreviewUrl,
                        contentDescription = "Post #${item.id}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.isVideo || item.isAnimatedGif || item.isFlash) {
                        Text(
                            text = item.fileExtension.uppercase(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .background(
                                    (if (item.isVideo) LiquidGlassColors.Purple else LiquidGlassColors.Orange).copy(alpha = 0.88f),
                                    CircleShape
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    } else if (item.isFavorited) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = LiquidGlassColors.Pink,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(14.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                .padding(2.dp)
                        )
                    }
                }
            }
        }
    }
}
