package com.evanlands.e621browser.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evanlands.e621browser.data.model.BrowseLayoutMode
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PostRatingFilter
import com.evanlands.e621browser.data.model.PostSortOrder
import com.evanlands.e621browser.data.model.filterOutBlacklisted
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.AutocompleteDropdownCard
import com.evanlands.e621browser.ui.components.PostThumbnailCard
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.AppDestination
import com.evanlands.e621browser.viewmodel.BrowserUiState

@Composable
fun BrowseScreen(
    uiState: BrowserUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    isDualPaneActive: Boolean,
    onSearchTextChange: (String) -> Unit,
    onPerformSearch: () -> Unit,
    onApplyAutocomplete: (com.evanlands.e621browser.data.model.AutocompleteTag) -> Unit,
    onSelectRating: (PostRatingFilter) -> Unit,
    onSelectSort: (PostSortOrder) -> Unit,
    onSelectLayoutMode: (BrowseLayoutMode) -> Unit,
    onCycleGridDensity: () -> Unit,
    onToggleFollowTag: (String) -> Unit,
    onToggleSavedSearch: (String) -> Unit,
    onSendToMassDownloader: () -> Unit,
    onSelectPost: (E621Post) -> Unit,
    onOpenFullscreen: (E621Post) -> Unit = onSelectPost,
    onQuickLook: (E621Post) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickDownload: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissError: () -> Unit,
    onShowToast: (String) -> Unit,
    barsVisible: Boolean = true,
    onToggleCompactFiltersExpanded: () -> Unit = {},
    onOpenBlacklist: () -> Unit = {},
    onToggleBlacklistEnabled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyStaggeredGridState()
    var showSortMenu by remember { mutableStateOf(false) }

    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val effectiveQuery = uiState.effectiveQuery(settings.host, settings.username)
    val visiblePosts = remember(uiState.posts, settings.blacklistEnabled, settings.blacklistedTags) {
        uiState.posts.filterOutBlacklisted(settings)
    }
    val hiddenByBlacklist = (uiState.posts.size - visiblePosts.size).coerceAtLeast(0)

    LaunchedEffect(uiState.currentPage, uiState.posts.firstOrNull()?.id) {
        gridState.scrollToItem(0)
    }

    val showTopFilterBar = barsVisible ||
        uiState.autocompleteSuggestions.isNotEmpty() ||
        uiState.layoutMode == BrowseLayoutMode.GALLERY
    val showBottomPagerBar = barsVisible ||
        uiState.layoutMode == BrowseLayoutMode.GALLERY ||
        uiState.posts.isEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = if (foldableState.isCompact) 8.dp else 12.dp,
                vertical = if (showTopFilterBar || showBottomPagerBar) 6.dp else 0.dp
            )
    ) {
        // Search & Filter Header
        AnimatedVisibility(
            visible = showTopFilterBar,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            Box(modifier = Modifier.padding(bottom = 8.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 16.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.03f)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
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
                            .liquidGlassCapsule(isActive = uiState.searchText.isNotEmpty(), tint = LiquidGlassColors.Cyan)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = LiquidGlassColors.Cyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.searchText.isEmpty()) {
                                Text(
                                    text = if (uiState.destination is AppDestination.Favorites) {
                                        "Filter favorites…"
                                    } else {
                                        "Search e621 tags…"
                                    },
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
                                cursorBrush = SolidColor(LiquidGlassColors.Cyan),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onPerformSearch() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.searchText.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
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
                        tint = LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (foldableState.isCompact) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", modifier = Modifier.size(16.dp))
                        } else {
                            Text("Search", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (foldableState.isCompact) {
                        LiquidGlassPillButton(
                            onClick = onToggleCompactFiltersExpanded,
                            isProminent = settings.isCompactFiltersExpanded,
                            tint = LiquidGlassColors.Cyan,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (settings.isCompactFiltersExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle Filters",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        FeedActionIconButtons(
                            searchText = uiState.searchText,
                            settings = settings,
                            onSendToMassDownloader = onSendToMassDownloader,
                            onToggleFollowTag = onToggleFollowTag,
                            onToggleSavedSearch = onToggleSavedSearch
                        )
                    }
                }

                // Filter Strip (always shown on unfolded/expanded, collapsible on compact cover screen)
                AnimatedVisibility(visible = !foldableState.isCompact || settings.isCompactFiltersExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (foldableState.isCompact) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FeedActionIconButtons(
                                    searchText = uiState.searchText,
                                    settings = settings,
                                    onSendToMassDownloader = onSendToMassDownloader,
                                    onToggleFollowTag = onToggleFollowTag,
                                    onToggleSavedSearch = onToggleSavedSearch
                                )
                                Spacer(Modifier.weight(1f))
                                LiquidGlassPillButton(
                                    onClick = onCycleGridDensity,
                                    tint = LiquidGlassColors.Cyan,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Text(uiState.gridDensity.label, fontSize = 11.sp)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (settings.host == E621Host.E621) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (filter in PostRatingFilter.entries) {
                                        val selected = uiState.ratingFilter == filter
                                        Text(
                                            text = filter.displayName,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (selected) Color.White else LiquidGlassColors.TextPrimary,
                                            modifier = Modifier
                                                .liquidGlassCapsule(isActive = selected, tint = LiquidGlassColors.Cyan)
                                                .clickable { onSelectRating(filter) }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .liquidGlassCapsule(isActive = true, tint = LiquidGlassColors.Green)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = LiquidGlassColors.Green, modifier = Modifier.size(13.dp))
                                    Text("e926 Safe Mode", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LiquidGlassColors.Green)
                                }
                                Spacer(Modifier.weight(1f))
                            }

                            if (!foldableState.isCompact) {
                                LiquidGlassPillButton(
                                    onClick = {
                                        onSelectLayoutMode(
                                            if (uiState.layoutMode == BrowseLayoutMode.GRID) BrowseLayoutMode.GALLERY else BrowseLayoutMode.GRID
                                        )
                                    },
                                    isProminent = uiState.layoutMode == BrowseLayoutMode.GALLERY,
                                    tint = LiquidGlassColors.Cyan,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.layoutMode == BrowseLayoutMode.GRID) Icons.Filled.PhotoLibrary else Icons.Filled.GridView,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(uiState.layoutMode.rawValue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                LiquidGlassPillButton(
                                    onClick = onCycleGridDensity,
                                    tint = LiquidGlassColors.Cyan,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Text(uiState.gridDensity.label, fontSize = 11.sp)
                                }
                            }

                            Box {
                                LiquidGlassPillButton(
                                    onClick = { showSortMenu = true },
                                    tint = LiquidGlassColors.Cyan,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Filled.Sort, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Text(uiState.sortOrder.rawValue, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    val availableSortOrders = if (uiState.destination is AppDestination.Favorites) {
                                        PostSortOrder.entries
                                    } else {
                                        PostSortOrder.browseEntries
                                    }
                                    for (order in availableSortOrders) {
                                        DropdownMenuItem(
                                            text = { Text(order.rawValue) },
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
                }
            }

            if (uiState.autocompleteSuggestions.isNotEmpty()) {
                AutocompleteDropdownCard(
                    suggestions = uiState.autocompleteSuggestions,
                    tint = LiquidGlassColors.Cyan,
                    onSelect = onApplyAutocomplete,
                    modifier = Modifier.padding(top = 54.dp)
                )
            }
        }
        }

        // Main Content Stage (Grid or Gallery)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                uiState.isLoading && uiState.posts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = LiquidGlassColors.Cyan)
                        Text(
                            text = "Loading posts from ${settings.host.rawValue}…",
                            color = LiquidGlassColors.TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                uiState.errorMessage != null && uiState.posts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .liquidGlassPanel(cornerRadius = 18.dp, tint = LiquidGlassColors.Orange, tintOpacity = 0.08f)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = LiquidGlassColors.Orange, modifier = Modifier.size(32.dp))
                        Text("Unable to Load Posts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(uiState.errorMessage, style = MaterialTheme.typography.bodySmall, color = LiquidGlassColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassPillButton(onClick = onPerformSearch, tint = LiquidGlassColors.Cyan) {
                                Text("Retry", fontWeight = FontWeight.SemiBold)
                            }
                            if (!settings.hasCredentials) {
                                LiquidGlassPillButton(onClick = onOpenSettings, isProminent = true, tint = LiquidGlassColors.Cyan) {
                                    Text("Open Settings", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                uiState.posts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(30.dp))
                        Text("No Posts Found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "No uploads matched \"$effectiveQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiquidGlassColors.TextSecondary
                        )
                    }
                }

                uiState.posts.isNotEmpty() && visiblePosts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .liquidGlassPanel(cornerRadius = 18.dp, tint = LiquidGlassColors.Red, tintOpacity = 0.06f)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Block,
                            contentDescription = null,
                            tint = LiquidGlassColors.Red,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            "All ${uiState.posts.size} posts on this page are blacklisted",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tap Manage Blacklist to edit rules or temporarily show hidden posts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiquidGlassColors.TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPillButton(onClick = onOpenBlacklist, isProminent = true, tint = LiquidGlassColors.Red) {
                                Text("Manage Blacklist", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            LiquidGlassPillButton(onClick = onToggleBlacklistEnabled, tint = LiquidGlassColors.Cyan) {
                                Text("Show Hidden", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                uiState.layoutMode == BrowseLayoutMode.GALLERY -> {
                    PostGalleryScreen(
                        posts = visiblePosts,
                        selectedPost = uiState.selectedPost,
                        settings = settings,
                        foldableState = foldableState,
                        favoritingPostIds = uiState.favoritingPostIds,
                        isDownloading = uiState.isDownloading,
                        onSelectPost = onSelectPost,
                        onToggleFavorite = onToggleFavorite,
                        onQuickSave = onQuickDownload,
                        onNextPage = onNextPage,
                        onOpenFullscreen = onOpenFullscreen
                    )
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (uiState.errorMessage != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .liquidGlassPanel(cornerRadius = 10.dp, tint = LiquidGlassColors.Orange, tintOpacity = 0.12f)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = LiquidGlassColors.Orange, modifier = Modifier.size(16.dp))
                                Text(uiState.errorMessage, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Text(
                                    "Dismiss",
                                    fontSize = 11.sp,
                                    color = LiquidGlassColors.Cyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable(onClick = onDismissError)
                                )
                            }
                        }

                        val columns = foldableState.gridColumns(uiState.gridDensity, isDualPaneActive)
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(columns),
                            state = gridState,
                            contentPadding = PaddingValues(0.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalItemSpacing = 2.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(visiblePosts, key = { it.id }) { post ->
                                val webUrl = "https://${settings.host.rawValue}/posts/${post.id}"
                                PostThumbnailCard(
                                    post = post,
                                    isSelected = uiState.selectedPost?.id == post.id,
                                    isFavoriting = uiState.favoritingPostIds.contains(post.id),
                                    autoplayGifs = settings.autoplayGifsInThumbnails,
                                    onSelect = { onOpenFullscreen(post) },
                                    onQuickLook = { onQuickLook(post) },
                                    onToggleFavorite = { onToggleFavorite(post) },
                                    onQuickDownload = { onQuickDownload(post) },
                                    onSaveAs = { onSaveAs(post) },
                                    onOpenInBrowser = { uriHandler.openUri(webUrl) },
                                    onCopyLink = {
                                        clipboard.setText(AnnotatedString(webUrl))
                                        onShowToast("Copied post URL to clipboard")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pagination Footer
        AnimatedVisibility(
            visible = showBottomPagerBar,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .liquidGlassCapsule(isActive = false)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (foldableState.isCompact) {
                    effectiveQuery.ifEmpty { "Latest uploads" }
                } else {
                    "Query: ${effectiveQuery.ifEmpty { "(latest uploads)" }}"
                },
                fontSize = 11.sp,
                color = LiquidGlassColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (hiddenByBlacklist > 0) {
                Row(
                    modifier = Modifier
                        .liquidGlassCapsule(isActive = true, tint = LiquidGlassColors.Red)
                        .clickable(onClick = onOpenBlacklist)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = LiquidGlassColors.Red, modifier = Modifier.size(11.dp))
                    Text("$hiddenByBlacklist", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = LiquidGlassColors.Cyan)
            }
            LiquidGlassPillButton(
                onClick = onPreviousPage,
                enabled = uiState.currentPage > 1 && !uiState.isLoading,
                tint = LiquidGlassColors.Cyan,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous page", modifier = Modifier.size(14.dp))
                if (!foldableState.isCompact) Text("Prev", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "P.${uiState.currentPage}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            LiquidGlassPillButton(
                onClick = onNextPage,
                enabled = uiState.posts.isNotEmpty() && !uiState.isLoading,
                tint = LiquidGlassColors.Cyan,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
            ) {
                if (!foldableState.isCompact) Text("Next", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next page", modifier = Modifier.size(14.dp))
            }
        }
        }
    }
}

@Composable
private fun FeedActionIconButtons(
    searchText: String,
    settings: AppSettingsState,
    onSendToMassDownloader: () -> Unit,
    onToggleFollowTag: (String) -> Unit,
    onToggleSavedSearch: (String) -> Unit
) {
    LiquidGlassPillButton(
        onClick = onSendToMassDownloader,
        tint = LiquidGlassColors.AccentBlue,
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Icon(Icons.Filled.Download, contentDescription = "Mass Download Query", modifier = Modifier.size(15.dp))
    }

    val trimmed = searchText.trim()
    if (trimmed.isNotEmpty()) {
        val isFollowing = settings.followedTags.any { it.query.equals(trimmed, ignoreCase = true) }
        LiquidGlassPillButton(
            onClick = { onToggleFollowTag(trimmed) },
            isProminent = isFollowing,
            tint = LiquidGlassColors.Pink,
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Icon(
                if (isFollowing) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                contentDescription = if (isFollowing) "Unfollow Tag" else "Follow Tag",
                modifier = Modifier.size(15.dp)
            )
        }

        val isSaved = settings.savedSearches.contains(trimmed)
        LiquidGlassPillButton(
            onClick = { onToggleSavedSearch(trimmed) },
            isProminent = isSaved,
            tint = LiquidGlassColors.Orange,
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Icon(
                if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = if (isSaved) "Remove Saved Search" else "Save Search",
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
