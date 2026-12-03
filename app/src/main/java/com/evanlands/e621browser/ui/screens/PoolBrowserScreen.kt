package com.evanlands.e621browser.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PoolCategoryFilter
import com.evanlands.e621browser.data.model.PoolSortOrder
import com.evanlands.e621browser.data.model.filterOutBlacklisted
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.PostThumbnailCard
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.GridDensity
import com.evanlands.e621browser.viewmodel.PoolBrowserUiState

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PoolBrowserScreen(
    uiState: PoolBrowserUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    isDualPaneActive: Boolean,
    gridDensity: GridDensity,
    selectedPostId: Int?,
    favoritingPostIds: Set<Int>,
    onSearchTextChange: (String) -> Unit,
    onPerformSearch: () -> Unit,
    onSelectCategory: (PoolCategoryFilter) -> Unit,
    onSelectSort: (PoolSortOrder) -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onOpenPool: (E621Pool) -> Unit,
    onCloseActivePool: () -> Unit,
    onNextPoolBatch: () -> Unit,
    onPreviousPoolBatch: () -> Unit,
    onToggleFollowPool: (E621Pool) -> Unit,
    onDownloadPool: (E621Pool) -> Unit,
    onSearchPoolInBrowse: (Int) -> Unit,
    onSelectPost: (E621Post) -> Unit,
    onQuickLook: (E621Post) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickDownload: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePool = uiState.activePool
    if (activePool != null) {
        ActivePoolReaderContent(
            pool = activePool,
            uiState = uiState,
            settings = settings,
            foldableState = foldableState,
            isDualPaneActive = isDualPaneActive,
            gridDensity = gridDensity,
            selectedPostId = selectedPostId,
            favoritingPostIds = favoritingPostIds,
            onClose = onCloseActivePool,
            onNextBatch = onNextPoolBatch,
            onPreviousBatch = onPreviousPoolBatch,
            onToggleFollowPool = onToggleFollowPool,
            onDownloadPool = onDownloadPool,
            onSelectPost = onSelectPost,
            onQuickLook = onQuickLook,
            onToggleFavorite = onToggleFavorite,
            onQuickDownload = onQuickDownload,
            onSaveAs = onSaveAs,
            onShowToast = onShowToast,
            modifier = modifier
        )
        return
    }

    val gridState = rememberLazyGridState()
    var showSortMenu by remember { mutableStateOf(false) }
    var contextPool by remember { mutableStateOf<E621Pool?>(null) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(uiState.currentPage, uiState.pools.firstOrNull()?.id) {
        gridState.scrollToItem(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (foldableState.isCompact) 8.dp else 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pool Search Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 16.dp, tint = LiquidGlassColors.Purple, tintOpacity = 0.04f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .liquidGlassCapsule(isActive = uiState.searchText.isNotEmpty(), tint = LiquidGlassColors.Purple)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = LiquidGlassColors.Purple, modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.searchText.isEmpty()) {
                            Text(
                                "Search pool names…",
                                fontSize = 13.sp,
                                color = LiquidGlassColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = uiState.searchText,
                            onValueChange = onSearchTextChange,
                            singleLine = true,
                            textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(LiquidGlassColors.Purple),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onPerformSearch() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (uiState.searchText.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Clear",
                            tint = LiquidGlassColors.TextSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    onSearchTextChange("")
                                    onPerformSearch()
                                }
                        )
                    }
                }

                LiquidGlassPillButton(
                    onClick = onPerformSearch,
                    isProminent = true,
                    tint = LiquidGlassColors.Purple,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Search Pools", modifier = Modifier.size(16.dp))
                    if (!foldableState.isCompact) Text("Search", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (cat in PoolCategoryFilter.entries) {
                        val selected = uiState.categoryFilter == cat
                        Text(
                            text = cat.displayName,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) Color.White else LiquidGlassColors.TextPrimary,
                            modifier = Modifier
                                .liquidGlassCapsule(isActive = selected, tint = LiquidGlassColors.Purple)
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Box {
                    LiquidGlassPillButton(
                        onClick = { showSortMenu = true },
                        tint = LiquidGlassColors.Purple,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Filled.Sort, contentDescription = null, modifier = Modifier.size(13.dp))
                        Text(uiState.sortOrder.displayName, fontSize = 11.sp)
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        for (order in PoolSortOrder.entries) {
                            DropdownMenuItem(
                                text = { Text(order.displayName) },
                                onClick = {
                                    showSortMenu = false
                                    onSelectSort(order)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Pool Directory Grid
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                uiState.isLoadingPools && uiState.pools.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = LiquidGlassColors.Purple)
                        Text("Loading pools from ${settings.host.rawValue}…", color = LiquidGlassColors.TextSecondary)
                    }
                }

                uiState.errorMessage != null && uiState.pools.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .liquidGlassPanel(cornerRadius = 18.dp, tint = LiquidGlassColors.Orange, tintOpacity = 0.08f)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = LiquidGlassColors.Orange, modifier = Modifier.size(30.dp))
                        Text("Unable to Load Pools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(uiState.errorMessage, style = MaterialTheme.typography.bodySmall, color = LiquidGlassColors.TextSecondary)
                        LiquidGlassPillButton(onClick = onPerformSearch, isProminent = true, tint = LiquidGlassColors.Cyan) {
                            Text("Retry", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                uiState.pools.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(30.dp))
                        Text("No Pools Found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("No pools matched \"${uiState.searchText}\".", style = MaterialTheme.typography.bodySmall, color = LiquidGlassColors.TextSecondary)
                    }
                }

                else -> {
                    val columns = foldableState.gridColumns(gridDensity, isDualPaneActive)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        state = gridState,
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.pools, key = { it.id }) { pool ->
                            val isFollowed = settings.followedPools.any { it.poolId == pool.id }
                            PoolCardItem(
                                pool = pool,
                                coverPost = uiState.coverPostsByPoolId[pool.id],
                                isFollowed = isFollowed,
                                onOpen = { onOpenPool(pool) },
                                onToggleFollow = { onToggleFollowPool(pool) },
                                onLongPress = { contextPool = pool }
                            )
                        }
                    }
                }
            }
        }

        // Pagination Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassCapsule()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (uiState.searchText.isEmpty()) "Pools (${uiState.sortOrder.displayName})" else "Pool: ${uiState.searchText}",
                fontSize = 11.sp,
                color = LiquidGlassColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (uiState.isLoadingPools) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = LiquidGlassColors.Purple)
            }
            LiquidGlassPillButton(
                onClick = onPreviousPage,
                enabled = uiState.currentPage > 1 && !uiState.isLoadingPools,
                tint = LiquidGlassColors.Purple,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous", modifier = Modifier.size(14.dp))
            }
            Text("P.${uiState.currentPage}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            LiquidGlassPillButton(
                onClick = onNextPage,
                enabled = uiState.pools.isNotEmpty() && !uiState.isLoadingPools,
                tint = LiquidGlassColors.Purple,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next", modifier = Modifier.size(14.dp))
            }
        }
    }

    contextPool?.let { pool ->
        val isFollowed = settings.followedPools.any { it.poolId == pool.id }
        ModalBottomSheet(
            onDismissRequest = { contextPool = null },
            containerColor = LiquidGlassColors.PanelElevated,
            contentColor = LiquidGlassColors.TextPrimary
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    "${pool.formattedName} (${pool.postCount} pages)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                PoolActionRow(Icons.Filled.MenuBook, "Open Pool Reader", LiquidGlassColors.Purple) {
                    contextPool = null
                    onOpenPool(pool)
                }
                PoolActionRow(
                    if (isFollowed) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                    if (isFollowed) "Unfollow Pool Updates" else "Follow Pool for New Pages",
                    LiquidGlassColors.Pink
                ) {
                    contextPool = null
                    onToggleFollowPool(pool)
                }
                PoolActionRow(Icons.Filled.FormatListNumbered, "Download Pool in Sequential Order…", LiquidGlassColors.Cyan) {
                    contextPool = null
                    onDownloadPool(pool)
                }
                PoolActionRow(Icons.Filled.Search, "Search pool:${pool.id} in Browse Uploads") {
                    contextPool = null
                    onSearchPoolInBrowse(pool.id)
                }
                PoolActionRow(Icons.Filled.OpenInBrowser, "Open Pool #${pool.id} in Browser") {
                    contextPool = null
                    uriHandler.openUri("https://${settings.host.rawValue}/pools/${pool.id}")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PoolCardItem(
    pool: E621Pool,
    coverPost: E621Post?,
    isFollowed: Boolean,
    onOpen: () -> Unit,
    onToggleFollow: () -> Unit,
    onLongPress: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.16f))
                ),
                RoundedCornerShape(14.dp)
            )
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Color(0xFF0A111E))
        ) {
            if (coverPost != null) {
                AsyncImage(
                    model = coverPost.resolvedPreviewUrl,
                    contentDescription = pool.formattedName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(28.dp))
                    Text("${pool.postCount} pages", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pool.categoryDisplay,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .background(
                            (if (pool.isSeries) LiquidGlassColors.Purple else LiquidGlassColors.Cyan).copy(alpha = 0.85f),
                            CircleShape
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${pool.postCount}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(onClick = onToggleFollow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFollowed) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                    contentDescription = "Follow Pool",
                    tint = if (isFollowed) LiquidGlassColors.Pink else Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xEB1C2942), Color(0xF2121C30))))
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = pool.formattedName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = LiquidGlassColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(32.dp)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = pool.creatorName?.let { "by $it" } ?: "Pool #${pool.id}",
                    fontSize = 10.sp,
                    color = LiquidGlassColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text("#${pool.id}", fontSize = 10.sp, color = LiquidGlassColors.TextSecondary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivePoolReaderContent(
    pool: E621Pool,
    uiState: PoolBrowserUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    isDualPaneActive: Boolean,
    gridDensity: GridDensity,
    selectedPostId: Int?,
    favoritingPostIds: Set<Int>,
    onClose: () -> Unit,
    onNextBatch: () -> Unit,
    onPreviousBatch: () -> Unit,
    onToggleFollowPool: (E621Pool) -> Unit,
    onDownloadPool: (E621Pool) -> Unit,
    onSelectPost: (E621Post) -> Unit,
    onQuickLook: (E621Post) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickDownload: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyStaggeredGridState()
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val isFollowing = settings.followedPools.any { it.poolId == pool.id }

    LaunchedEffect(uiState.activePoolPage, uiState.activePoolPosts.firstOrNull()?.id) {
        gridState.scrollToItem(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (foldableState.isCompact) 8.dp else 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 16.dp, tint = LiquidGlassColors.Purple, tintOpacity = 0.05f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPillButton(
                    onClick = onClose,
                    tint = LiquidGlassColors.Purple,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text("All Pools", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pool.formattedName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pool.categoryDisplay} • ${pool.postCount} pages",
                        fontSize = 11.sp,
                        color = LiquidGlassColors.TextSecondary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassPillButton(
                    onClick = { onToggleFollowPool(pool) },
                    isProminent = isFollowing,
                    tint = LiquidGlassColors.Pink,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        if (isFollowing) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(if (isFollowing) "Following Pool" else "Follow Pool", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                LiquidGlassPillButton(
                    onClick = { onDownloadPool(pool) },
                    isProminent = true,
                    tint = LiquidGlassColors.Cyan,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Filled.FormatListNumbered, contentDescription = null, modifier = Modifier.size(13.dp))
                    Text("Download Pool", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                uiState.isLoadingPoolPosts && uiState.activePoolPosts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = LiquidGlassColors.Purple)
                        Text("Loading ${pool.postCount} pages…", color = LiquidGlassColors.TextSecondary)
                    }
                }

                uiState.activePoolPosts.isEmpty() -> {
                    Text(
                        "No Pages Available",
                        modifier = Modifier.align(Alignment.Center),
                        color = LiquidGlassColors.TextSecondary
                    )
                }

                else -> {
                    val visiblePoolPosts = remember(uiState.activePoolPosts, settings.blacklistEnabled, settings.blacklistedTags) {
                        uiState.activePoolPosts.filterOutBlacklisted(settings)
                    }
                    val columns = foldableState.gridColumns(gridDensity, isDualPaneActive)
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(columns),
                        state = gridState,
                        contentPadding = PaddingValues(0.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalItemSpacing = 2.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(visiblePoolPosts, key = { _, p -> p.id }) { index, post ->
                            val rawIdx = pool.postIds.indexOf(post.id)
                            val pageNumber = if (rawIdx >= 0) rawIdx + 1 else (uiState.activePoolPage - 1) * 75 + index + 1
                            val webUrl = "https://${settings.host.rawValue}/posts/${post.id}"
                            PostThumbnailCard(
                                post = post,
                                isSelected = selectedPostId == post.id,
                                isFavoriting = favoritingPostIds.contains(post.id),
                                autoplayGifs = settings.autoplayGifsInThumbnails,
                                onSelect = { onSelectPost(post) },
                                onQuickLook = { onQuickLook(post) },
                                onToggleFavorite = { onToggleFavorite(post) },
                                onQuickDownload = { onQuickDownload(post) },
                                onSaveAs = { onSaveAs(post) },
                                onOpenInBrowser = { uriHandler.openUri(webUrl) },
                                onCopyLink = {
                                    clipboard.setText(AnnotatedString(webUrl))
                                    onShowToast("Copied post URL")
                                },
                                bottomLabel = "Page $pageNumber of ${pool.postIds.size}"
                            )
                        }
                    }
                }
            }
        }

        if (uiState.totalActivePoolPages > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCapsule()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "${pool.formattedName} • ${pool.postIds.size} pages",
                    fontSize = 11.sp,
                    color = LiquidGlassColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassPillButton(
                    onClick = onPreviousBatch,
                    enabled = uiState.activePoolPage > 1 && !uiState.isLoadingPoolPosts,
                    tint = LiquidGlassColors.Purple,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous", modifier = Modifier.size(14.dp))
                }
                Text("Batch ${uiState.activePoolPage}/${uiState.totalActivePoolPages}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LiquidGlassPillButton(
                    onClick = onNextBatch,
                    enabled = uiState.activePoolPage < uiState.totalActivePoolPages && !uiState.isLoadingPoolPosts,
                    tint = LiquidGlassColors.Purple,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next", modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun PoolActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
