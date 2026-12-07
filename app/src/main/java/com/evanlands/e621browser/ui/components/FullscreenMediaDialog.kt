package com.evanlands.e621browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.viewmodel.FullscreenViewerContext

@Composable
fun FullscreenMediaDialog(
    viewerContext: FullscreenViewerContext,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    loadedPools: Map<Int, E621Pool>,
    favoritingPostIds: Set<Int>,
    isDownloading: Boolean,
    onDismiss: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onRequestPoolInfo: (Int) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickSave: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onLoadPostById: (Int) -> Unit,
    onSearchTag: (String) -> Unit,
    onAppendTag: (String, Boolean) -> Unit,
    onToggleFollowTag: (String) -> Unit,
    onToggleSavedSearch: (String) -> Unit,
    onToggleBlacklistTag: (String) -> Unit = {},
    onOpenPool: (Int) -> Unit,
    onToggleFollowPoolById: (Int) -> Unit,
    onDownloadPoolById: (Int) -> Unit,
    onShowToast: (String) -> Unit
) {
    if (viewerContext.posts.isEmpty()) return

    var isInfoOpen by remember { mutableStateOf(false) }
    var showChrome by remember { mutableStateOf(true) }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(
        initialPage = viewerContext.currentIndex.coerceIn(0, viewerContext.posts.lastIndex),
        pageCount = { viewerContext.posts.size }
    )

    // Keep pager synced when external navigation changes index (e.g. keyboard arrows or parent/child jump)
    LaunchedEffect(viewerContext.currentIndex, viewerContext.posts.size) {
        val target = viewerContext.currentIndex.coerceIn(0, viewerContext.posts.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Report user swipe transitions back to ViewModel
    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
        onPageChanged(pagerState.currentPage)
    }

    val activePost = viewerContext.posts.getOrNull(pagerState.currentPage)
        ?: viewerContext.currentPost
        ?: return

    val uriHandler = LocalUriHandler.current
    val isFavoriting = favoritingPostIds.contains(activePost.id)

    Dialog(
        onDismissRequest = {
            if (isInfoOpen) {
                isInfoOpen = false
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Swipeable Fullscreen Media Pager (posts & pools)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed && !isInfoOpen,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val pagePost = viewerContext.posts[pageIndex]
                var useOriginalResolution by remember(pagePost.id, settings.useSampleForViewing) {
                    mutableStateOf(!settings.useSampleForViewing)
                }
                val pageWebUrl = "https://${settings.host.rawValue}/posts/${pagePost.id}"

                PostMediaViewer(
                    post = pagePost,
                    useOriginalResolution = useOriginalResolution,
                    onToggleOriginalResolution = { useOriginalResolution = !useOriginalResolution },
                    muteVideosByDefault = settings.muteVideosByDefault,
                    userAgent = settings.userAgent,
                    isFullscreen = true,
                    isActivePage = (pageIndex == pagerState.currentPage),
                    showFullscreenButton = false,
                    showControlsOverlay = showChrome || isInfoOpen,
                    onZoomChanged = { zoomed ->
                        if (pageIndex == pagerState.currentPage) {
                            isCurrentPageZoomed = zoomed
                        }
                    },
                    onSingleTap = {
                        if (isInfoOpen) {
                            isInfoOpen = false
                        } else {
                            showChrome = !showChrome
                        }
                    },
                    onToggleFullscreen = { onDismiss() },
                    onOpenInBrowser = { uriHandler.openUri(pageWebUrl) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Dimming scrim behind the slide-in info drawer so tapping outside closes it
            AnimatedVisibility(
                visible = isInfoOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            isInfoOpen = false
                        }
                )
            }

            // Slide-in Post Information Drawer from the Right Edge
            val drawerWidth = if (foldableState.isCompact) {
                (foldableState.windowWidthDp * 0.88f).coerceAtMost(380.dp)
            } else {
                400.dp
            }

            AnimatedVisibility(
                visible = isInfoOpen,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 62.dp)
            ) {
                val drawerShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                Box(
                    modifier = Modifier
                        .width(drawerWidth)
                        .fillMaxHeight()
                        .clip(drawerShape)
                        .background(Color(0xF00B1528))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), drawerShape)
                ) {
                    PostDetailInspector(
                        post = activePost,
                        settings = settings,
                        foldableState = foldableState,
                        loadedPools = loadedPools,
                        isFavoriting = isFavoriting,
                        isDownloading = isDownloading,
                        showMediaPreview = false,
                        isCoverScreenDetail = false,
                        onBack = null,
                        onPrevPost = null,
                        onNextPost = null,
                        onRequestPoolInfo = onRequestPoolInfo,
                        onToggleFavorite = onToggleFavorite,
                        onQuickSave = onQuickSave,
                        onSaveAs = onSaveAs,
                        onOpenFullscreen = {},
                        onLoadPostById = onLoadPostById,
                        onSearchTag = { tag ->
                            isInfoOpen = false
                            onDismiss()
                            onSearchTag(tag)
                        },
                        onAppendTag = { tag, negated ->
                            isInfoOpen = false
                            onDismiss()
                            onAppendTag(tag, negated)
                        },
                        onToggleFollowTag = onToggleFollowTag,
                        onToggleSavedSearch = onToggleSavedSearch,
                        onToggleBlacklistTag = onToggleBlacklistTag,
                        onOpenPool = { poolId ->
                            isInfoOpen = false
                            onDismiss()
                            onOpenPool(poolId)
                        },
                        onToggleFollowPoolById = onToggleFollowPoolById,
                        onDownloadPoolById = { poolId ->
                            isInfoOpen = false
                            onDismiss()
                            onDownloadPoolById(poolId)
                        },
                        onShowToast = onShowToast,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Fullscreen Top Menu Bar (kept above drawer so Info & Download buttons always stay accessible)
            AnimatedVisibility(
                visible = showChrome || isInfoOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left Controls: Close, Page/Post Indicator, Favorite
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassPillButton(
                                onClick = onDismiss,
                                tint = LiquidGlassColors.Cyan,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Close Fullscreen",
                                    modifier = Modifier.size(16.dp)
                                )
                                if (!foldableState.isCompact) {
                                    Text("Close", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            val totalCount = viewerContext.totalCountOverride ?: viewerContext.posts.size
                            val displayPage = viewerContext.pageNumberOffset + pagerState.currentPage + 1
                            val badgeLabel = when {
                                viewerContext.isPoolContext -> {
                                    val title = viewerContext.title?.takeIf { it.isNotBlank() } ?: "Pool"
                                    "$title • $displayPage/$totalCount"
                                }
                                viewerContext.posts.size > 1 -> "#${activePost.id} • $displayPage/$totalCount"
                                else -> "#${activePost.id}"
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .liquidGlassCapsule(isActive = false)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            LiquidGlassPillButton(
                                onClick = { onToggleFavorite(activePost) },
                                enabled = !isFavoriting,
                                isProminent = activePost.isFavorited,
                                tint = if (activePost.isFavorited) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    if (activePost.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    modifier = Modifier.size(15.dp)
                                )
                                Text("${activePost.favCount}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Right Side Controls: Info button (slides info in from right) + Download button next to it
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassPillButton(
                                onClick = { isInfoOpen = !isInfoOpen },
                                isProminent = isInfoOpen,
                                tint = LiquidGlassColors.Cyan,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Info,
                                    contentDescription = if (isInfoOpen) "Hide Post Info" else "Show Post Info",
                                    modifier = Modifier.size(16.dp)
                                )
                                if (!foldableState.isCompact) {
                                    Text(
                                        if (isInfoOpen) "Hide Info" else "Info",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            LiquidGlassPillButton(
                                onClick = { onQuickSave(activePost) },
                                enabled = !isDownloading,
                                isProminent = false,
                                tint = LiquidGlassColors.AccentBlue,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Download,
                                        contentDescription = "Download Photo or Video",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (!foldableState.isCompact) {
                                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
