package com.evanlands.e621browser.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.background.BackgroundMonitorScheduler
import com.evanlands.e621browser.data.model.BrowseLayoutMode
import com.evanlands.e621browser.data.model.DataImportMode
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.FollowedPoolSubscription
import com.evanlands.e621browser.data.model.FollowedTagSubscription
import com.evanlands.e621browser.data.model.filterOutBlacklisted
import com.evanlands.e621browser.ui.components.AppUpdateDialog
import com.evanlands.e621browser.ui.components.FullscreenMediaDialog
import com.evanlands.e621browser.ui.components.PostDetailInspector
import com.evanlands.e621browser.ui.components.PostQuickLookDialog
import com.evanlands.e621browser.ui.components.TagBlacklistDialog
import com.evanlands.e621browser.ui.components.UpdatesBottomSheet
import com.evanlands.e621browser.ui.components.rememberChromeScrollState
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.foldable.rememberFoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassCanvasBackground
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.AppDestination
import com.evanlands.e621browser.viewmodel.BrowserViewModel
import com.evanlands.e621browser.viewmodel.FollowedPoolsViewModel
import com.evanlands.e621browser.viewmodel.FollowedTagsViewModel
import com.evanlands.e621browser.viewmodel.MassDownloaderViewModel
import com.evanlands.e621browser.viewmodel.PoolBrowserViewModel
import com.evanlands.e621browser.viewmodel.PoolDownloaderViewModel
import com.evanlands.e621browser.viewmodel.UpdateViewModel
import kotlinx.coroutines.launch

private sealed interface FolderPickerAction {
    data object BaseDownloadFolder : FolderPickerAction
    data class AssignPoolFolder(val poolId: Int, val autoQuickSavePosts: List<E621Post>? = null) : FolderPickerAction
    data class QuickSaveTagSection(val subscription: FollowedTagSubscription, val posts: List<E621Post>) : FolderPickerAction
    data object QuickSaveAllTagsDisplayed : FolderPickerAction
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAdaptiveScaffold(
    activity: Activity,
    initialDestinationExtra: String?,
    onClearInitialDestinationExtra: () -> Unit,
    browserVM: BrowserViewModel = viewModel(),
    followedTagsVM: FollowedTagsViewModel = viewModel(),
    followedPoolsVM: FollowedPoolsViewModel = viewModel(),
    poolBrowserVM: PoolBrowserViewModel = viewModel(),
    poolDownloaderVM: PoolDownloaderViewModel = viewModel(),
    massDownloaderVM: MassDownloaderViewModel = viewModel(),
    updateVM: UpdateViewModel = viewModel()
) {
    val context = LocalContext.current
    val app = context.applicationContext as E621Application
    val settingsRepo = app.settingsRepository

    val foldableState = rememberFoldableWindowState(activity)
    val browserState by browserVM.uiState.collectAsState()
    val tagsState by followedTagsVM.uiState.collectAsState()
    val poolsFollowState by followedPoolsVM.uiState.collectAsState()
    val poolBrowserState by poolBrowserVM.uiState.collectAsState()
    val poolDlState by poolDownloaderVM.uiState.collectAsState()
    val massDlState by massDownloaderVM.uiState.collectAsState()
    val updateState by updateVM.uiState.collectAsState()
    val settings by settingsRepo.state.collectAsState()

    val totalNewTags = tagsState.totalNewPostsCount(settings.followedTags)
    val totalNewPools = poolsFollowState.totalNewPagesCount(settings.followedPools)
    val totalBadge = totalNewTags + totalNewPools

    var showMoreSheet by remember { mutableStateOf(false) }
    var showBlacklistDialog by remember { mutableStateOf(false) }
    var pendingSaveAsPost by remember { mutableStateOf<E621Post?>(null) }
    var pendingFolderAction by remember { mutableStateOf<FolderPickerAction?>(null) }
    var pendingImportMode by remember { mutableStateOf(DataImportMode.MERGE) }
    var backupStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val chromeScrollState = rememberChromeScrollState()

    LaunchedEffect(
        browserState.destination,
        browserState.currentPage,
        browserState.layoutMode,
        poolBrowserState.activePool?.id,
        browserState.isCoverDetailOpen
    ) {
        chromeScrollState.showBars()
    }

    // SAF Launchers
    val saveAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val post = pendingSaveAsPost
        pendingSaveAsPost = null
        if (uri != null && post != null) {
            browserVM.savePostToUri(post, uri)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val action = pendingFolderAction
        pendingFolderAction = null
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val uriStr = uri.toString()
            when (action) {
                FolderPickerAction.BaseDownloadFolder -> {
                    settingsRepo.setDownloadDirectoryUri(uriStr)
                    browserVM.showToast("Download folder set to ${settingsRepo.resolveTreeUriDisplayName(uriStr)}")
                }
                is FolderPickerAction.AssignPoolFolder -> {
                    settingsRepo.setAssignedFolder(uriStr, action.poolId)
                    val postsToSave = action.autoQuickSavePosts
                    if (postsToSave != null) {
                        val sub = settingsRepo.current.followedPools.firstOrNull { it.poolId == action.poolId }
                        if (sub != null) {
                            followedPoolsVM.quickSavePoolSection(
                                subscription = sub,
                                posts = postsToSave,
                                treeUriOverride = uriStr,
                                onToast = { browserVM.showToast(it) }
                            )
                        }
                    } else {
                        browserVM.showToast("Assigned folder ${settingsRepo.resolveTreeUriDisplayName(uriStr)}")
                    }
                }
                is FolderPickerAction.QuickSaveTagSection -> {
                    followedTagsVM.quickSaveSection(
                        subscription = action.subscription,
                        posts = action.posts,
                        treeUriString = uriStr,
                        onToast = { browserVM.showToast(it) }
                    )
                }
                FolderPickerAction.QuickSaveAllTagsDisplayed -> {
                    followedTagsVM.quickSaveAllDisplayed(
                        treeUriString = uriStr,
                        onToast = { browserVM.showToast(it) }
                    )
                }
                null -> Unit
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val jsonStr = settingsRepo.exportTagsAndPoolsJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonStr.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot write export file")
            }.onSuccess {
                backupStatus = true to "Exported tags & pools backup!"
                browserVM.showToast("Exported tags & pools backup")
            }.onFailure { t ->
                backupStatus = false to "Export failed: ${t.message}"
                browserVM.showToast("Export failed: ${t.message}")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Cannot read backup file")
                settingsRepo.importTagsAndPoolsJson(raw, pendingImportMode)
            }.onSuccess { summary ->
                backupStatus = true to summary.statusDescription
                browserVM.showToast(summary.statusDescription)
            }.onFailure { t ->
                backupStatus = false to "Import failed: ${t.message}"
                browserVM.showToast("Import failed: ${t.message}")
            }
        }
    }

    // Startup & Cross-Screen Signals
    LaunchedEffect(Unit) {
        browserVM.ensureInitialLoad()
        followedTagsVM.performStartupCheckIfNeeded { browserVM.showToast(it) }
        followedPoolsVM.performStartupCheckIfNeeded { browserVM.showToast(it) }
        updateVM.checkOnLaunchIfEnabled()
    }

    LaunchedEffect(initialDestinationExtra) {
        when (initialDestinationExtra) {
            "followed_tags" -> {
                followedTagsVM.selectSubscription(null)
                followedTagsVM.setFeedFilter(com.evanlands.e621browser.data.model.FollowedFeedFilter.NEW_ONLY)
                browserVM.navigateTo(AppDestination.FollowedTags)
                onClearInitialDestinationExtra()
            }
            "followed_pools" -> {
                followedPoolsVM.selectPool(null)
                followedPoolsVM.setFeedFilter(com.evanlands.e621browser.data.model.FollowedFeedFilter.NEW_ONLY)
                browserVM.navigateTo(AppDestination.FollowedPools)
                onClearInitialDestinationExtra()
            }
        }
    }

    LaunchedEffect(browserState.destination) {
        if (browserState.destination == AppDestination.Pools) {
            poolBrowserVM.ensureInitialLoad()
        }
    }

    LaunchedEffect(browserState.requestedPoolIdToOpen) {
        browserState.requestedPoolIdToOpen?.let { id ->
            poolBrowserVM.openPoolById(id)
            browserVM.clearRequestedPoolIdToOpen()
        }
    }
    LaunchedEffect(browserState.requestedTagToFollow) {
        browserState.requestedTagToFollow?.let { tag ->
            followedTagsVM.followTagQuery(tag)
            browserVM.clearRequestedTagToFollow()
        }
    }
    LaunchedEffect(browserState.requestedPoolToFollow) {
        browserState.requestedPoolToFollow?.let { pool ->
            followedPoolsVM.followPool(pool)
            browserVM.clearRequestedPoolToFollow()
        }
    }
    LaunchedEffect(browserState.requestedPoolIdToFollow) {
        browserState.requestedPoolIdToFollow?.let { id ->
            followedPoolsVM.followPoolById(id)
            browserVM.clearRequestedPoolToFollow()
        }
    }
    LaunchedEffect(browserState.requestedPoolForDownloader, browserState.requestedPoolIdForDownloader) {
        browserState.requestedPoolForDownloader?.let { pool ->
            poolDownloaderVM.selectPool(pool, startImmediately = true)
            browserVM.clearRequestedPoolForDownloader()
        }
        browserState.requestedPoolIdForDownloader?.let { id ->
            poolDownloaderVM.selectPoolById(id, startImmediately = true)
            browserVM.clearRequestedPoolForDownloader()
        }
    }

    // Back handling for Compact cover-screen detail & active Pool Reader
    BackHandler(enabled = (foldableState.isCompact && browserState.isCoverDetailOpen) ||
        (browserState.destination == AppDestination.Pools && poolBrowserState.activePool != null)) {
        if (foldableState.isCompact && browserState.isCoverDetailOpen) {
            browserVM.closeCoverDetail()
        } else if (browserState.destination == AppDestination.Pools && poolBrowserState.activePool != null) {
            poolBrowserVM.closeActivePool()
        }
    }

    val isDualPaneActive = !foldableState.isCompact && browserState.isInspectorOpen

    val activeScreenContent: @Composable () -> Unit = {
        when (browserState.destination) {
            AppDestination.FollowedTags -> FollowedTagsScreen(
                uiState = tagsState,
                settings = settings,
                foldableState = foldableState,
                isDualPaneActive = isDualPaneActive,
                gridDensity = browserState.gridDensity,
                selectedPostId = browserState.selectedPost?.id,
                favoritingPostIds = browserState.favoritingPostIds,
                onInputChange = { followedTagsVM.setNewTagInput(it) },
                onFollowInput = { followedTagsVM.followInputTag() },
                onApplyAutocomplete = { followedTagsVM.applyAutocompleteTag(it) },
                onCheckAll = { followedTagsVM.checkAllFollowedTags() },
                onCheckSingle = { followedTagsVM.checkSingleSubscription(it) },
                onSelectSubscription = { followedTagsVM.selectSubscription(it) },
                onSelectFeedFilter = { followedTagsVM.setFeedFilter(it) },
                onMarkAsSeen = { followedTagsVM.markAsSeen(it) },
                onClearSinglePost = { postId, subId -> followedTagsVM.clearSinglePost(postId, subId) },
                onRewindLast5 = { followedTagsVM.rewindBaselineToShowRecentAsNew(it, 5) },
                onUnfollow = { followedTagsVM.unfollowSubscription(it) },
                onQuickSaveSection = { sub, posts ->
                    pendingFolderAction = FolderPickerAction.QuickSaveTagSection(sub, posts)
                    folderPickerLauncher.launch(null)
                },
                onQuickSaveAllDisplayed = {
                    pendingFolderAction = FolderPickerAction.QuickSaveAllTagsDisplayed
                    folderPickerLauncher.launch(null)
                },
                onBrowseTag = { browserVM.searchForTag(it) },
                onSendToMassDownloader = { query ->
                    massDownloaderVM.setTagQuery(query)
                    browserVM.navigateTo(AppDestination.MassDownloader)
                },
                onExportJson = { exportJsonLauncher.launch("E621Browser-TagsAndPools.json") },
                onImportJson = { mode ->
                    pendingImportMode = mode
                    importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onSelectPost = { post, sectionPosts, title ->
                    browserVM.openFullscreen(
                        posts = sectionPosts,
                        initialPost = post,
                        title = title,
                        isPoolContext = false
                    )
                },
                onQuickLook = { post -> browserVM.openQuickLook(post) },
                onToggleFavorite = { post -> browserVM.toggleFavorite(post) },
                onQuickDownload = { post -> browserVM.quickSavePost(post) },
                onSaveAs = { post ->
                    pendingSaveAsPost = post
                    saveAsLauncher.launch(settings.formattedFilename(post))
                },
                onShowToast = { browserVM.showToast(it) }
            )

            AppDestination.Pools -> PoolBrowserScreen(
                uiState = poolBrowserState,
                settings = settings,
                foldableState = foldableState,
                isDualPaneActive = isDualPaneActive,
                gridDensity = browserState.gridDensity,
                selectedPostId = browserState.selectedPost?.id,
                favoritingPostIds = browserState.favoritingPostIds,
                onSearchTextChange = { poolBrowserVM.setSearchText(it) },
                onPerformSearch = { poolBrowserVM.performSearch() },
                onSelectCategory = { poolBrowserVM.setCategoryFilter(it) },
                onSelectSort = { poolBrowserVM.setSortOrder(it) },
                onNextPage = { poolBrowserVM.nextPage() },
                onPreviousPage = { poolBrowserVM.previousPage() },
                onOpenPool = { poolBrowserVM.openPool(it) },
                onCloseActivePool = { poolBrowserVM.closeActivePool() },
                onNextPoolBatch = { poolBrowserVM.nextActivePoolPage() },
                onPreviousPoolBatch = { poolBrowserVM.previousActivePoolPage() },
                onToggleFollowPool = { browserVM.toggleFollowPool(it) },
                onDownloadPool = { browserVM.openPoolInDownloader(it) },
                onSearchPoolInBrowse = { poolId -> browserVM.searchForTag("pool:$poolId") },
                onSelectPost = { post ->
                    val pool = poolBrowserState.activePool
                    val offset = ((poolBrowserState.activePoolPage - 1) * 75).coerceAtLeast(0)
                    browserVM.openFullscreen(
                        posts = poolBrowserState.activePoolPosts.filterOutBlacklisted(settings),
                        initialPost = post,
                        title = pool?.formattedName,
                        isPoolContext = true,
                        pageNumberOffset = offset,
                        totalCountOverride = pool?.postIds?.size
                    )
                },
                onQuickLook = { post -> browserVM.openQuickLook(post) },
                onToggleFavorite = { post -> browserVM.toggleFavorite(post) },
                onQuickDownload = { post -> browserVM.quickSavePost(post) },
                onSaveAs = { post ->
                    pendingSaveAsPost = post
                    saveAsLauncher.launch(settings.formattedFilename(post))
                },
                onShowToast = { browserVM.showToast(it) }
            )

            AppDestination.FollowedPools -> FollowedPoolsScreen(
                uiState = poolsFollowState,
                settings = settings,
                foldableState = foldableState,
                isDualPaneActive = isDualPaneActive,
                gridDensity = browserState.gridDensity,
                selectedPostId = browserState.selectedPost?.id,
                favoritingPostIds = browserState.favoritingPostIds,
                resolveFolderDisplayName = { settingsRepo.resolveTreeUriDisplayName(it) },
                resolvePageFilename = { post, poolId, fallback ->
                    followedPoolsVM.resolvedPageFilename(post, poolId, fallback)
                },
                onPoolSearchChange = { followedPoolsVM.setPoolSearchText(it) },
                onPerformPoolSearch = { followedPoolsVM.performPoolNameSearch() },
                onDismissSearchResults = { followedPoolsVM.dismissSearchResults() },
                onFollowPool = { followedPoolsVM.followPool(it) },
                onUnfollowPool = { followedPoolsVM.unfollowPool(it) },
                onCheckAll = { followedPoolsVM.checkAllFollowedPools() },
                onCheckSingle = { followedPoolsVM.checkSinglePool(it) },
                onSelectPool = { followedPoolsVM.selectPool(it) },
                onSelectFeedFilter = { followedPoolsVM.setFeedFilter(it) },
                onMarkPoolSeen = { followedPoolsVM.markPoolAsSeen(it) },
                onClearSinglePost = { postId, poolId -> followedPoolsVM.clearSinglePoolPost(postId, poolId) },
                onRewindLast4 = { followedPoolsVM.rewindPoolBaselineToShowLastPagesAsNew(it, 4) },
                onPickPoolFolder = { poolId ->
                    pendingFolderAction = FolderPickerAction.AssignPoolFolder(poolId)
                    folderPickerLauncher.launch(null)
                },
                onClearPoolFolder = { poolId -> settingsRepo.setAssignedFolder(null, poolId) },
                onOpenPoolFoldersSettings = { browserVM.setSettingsSheetOpen(true, tabIndex = 2) },
                onQuickSavePoolSection = { sub, posts ->
                    if (sub.hasAssignedFolder) {
                        followedPoolsVM.quickSavePoolSection(sub, posts) { browserVM.showToast(it) }
                    } else {
                        pendingFolderAction = FolderPickerAction.AssignPoolFolder(sub.poolId, autoQuickSavePosts = posts)
                        folderPickerLauncher.launch(null)
                    }
                },
                onQuickSaveSinglePage = { post, sub ->
                    if (sub.hasAssignedFolder) {
                        followedPoolsVM.quickSaveSinglePoolPage(post, sub) { browserVM.showToast(it) }
                    } else {
                        pendingFolderAction = FolderPickerAction.AssignPoolFolder(sub.poolId, autoQuickSavePosts = listOf(post))
                        folderPickerLauncher.launch(null)
                    }
                },
                onOpenPoolReader = { browserVM.openPoolInBrowser(it) },
                onDownloadPoolSequential = { browserVM.openPoolIdInDownloader(it) },
                onOpenPoolsDirectory = { browserVM.navigateTo(AppDestination.Pools) },
                onExportJson = { exportJsonLauncher.launch("E621Browser-TagsAndPools.json") },
                onImportJson = { mode ->
                    pendingImportMode = mode
                    importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onSelectPost = { post, sectionPosts, title ->
                    browserVM.openFullscreen(
                        posts = sectionPosts,
                        initialPost = post,
                        title = title,
                        isPoolContext = true
                    )
                },
                onQuickLook = { post -> browserVM.openQuickLook(post) },
                onToggleFavorite = { post -> browserVM.toggleFavorite(post) },
                onSaveAs = { post ->
                    pendingSaveAsPost = post
                    saveAsLauncher.launch(settings.formattedFilename(post))
                },
                onShowToast = { browserVM.showToast(it) }
            )

            AppDestination.PoolDownloader -> PoolDownloaderScreen(
                uiState = poolDlState,
                settings = settings,
                foldableState = foldableState,
                onSearchChange = { poolDownloaderVM.setPoolSearchText(it) },
                onPerformSearch = { poolDownloaderVM.performPoolSearch() },
                onDismissSearchResults = { poolDownloaderVM.dismissSearchResults() },
                onSelectPool = { pool, immediate -> poolDownloaderVM.selectPool(pool, immediate) },
                onSelectFollowedPoolId = { poolDownloaderVM.selectPoolById(it, false) },
                onSetNamingStyle = { poolDownloaderVM.setNamingStyle(it) },
                onSetFolderOverride = { poolDownloaderVM.setCustomFolderNameOverride(it) },
                onStartDownload = { poolDownloaderVM.startPoolDownload() },
                onCancelDownload = { poolDownloaderVM.cancelPoolDownload() },
                onOpenPoolInReader = { browserVM.openPoolInBrowser(it) },
                onOpenDownloaderSettings = { browserVM.setSettingsSheetOpen(true, tabIndex = 1) },
                onOpenPoolsDirectory = { browserVM.navigateTo(AppDestination.Pools) },
                onSelectPost = { post ->
                    val posts = poolDlState.items.mapNotNull { it.post }
                    browserVM.openFullscreen(
                        posts = posts,
                        initialPost = post,
                        title = poolDlState.selectedPool?.formattedName,
                        isPoolContext = true
                    )
                }
            )

            AppDestination.MassDownloader -> MassDownloaderScreen(
                uiState = massDlState,
                settings = settings,
                foldableState = foldableState,
                browseSearchText = browserState.searchText,
                onTagQueryChange = { massDownloaderVM.setTagQuery(it) },
                onApplyAutocomplete = { massDownloaderVM.applyAutocompleteTag(it) },
                onUseCurrentBrowseSearch = {
                    massDownloaderVM.applyFromBrowse(
                        browserState.searchText,
                        browserState.ratingFilter,
                        browserState.sortOrder
                    )
                },
                onSelectRating = { massDownloaderVM.setRatingFilter(it) },
                onSelectSort = { massDownloaderVM.setSortOrder(it) },
                onSelectMaxFiles = { massDownloaderVM.setMaxPostsLimit(it) },
                onSetStartPage = { massDownloaderVM.setStartPage(it) },
                onStartDownload = { massDownloaderVM.startBatchDownload() },
                onCancelDownload = { massDownloaderVM.cancelBatchDownload() },
                onOpenDownloaderSettings = { browserVM.setSettingsSheetOpen(true, tabIndex = 1) },
                onSelectPost = { post ->
                    val posts = massDlState.items.mapNotNull { it.post }
                    browserVM.openFullscreen(
                        posts = posts,
                        initialPost = post,
                        title = "Mass Downloader"
                    )
                }
            )

            else -> BrowseScreen(
                uiState = browserState,
                settings = settings,
                foldableState = foldableState,
                isDualPaneActive = isDualPaneActive,
                onSearchTextChange = { browserVM.setSearchText(it) },
                onPerformSearch = { browserVM.performSearch() },
                onApplyAutocomplete = { browserVM.applyAutocompleteTag(it) },
                onSelectRating = { browserVM.setRatingFilter(it) },
                onSelectSort = { browserVM.setSortOrder(it) },
                onSelectLayoutMode = { browserVM.setLayoutMode(it) },
                onCycleGridDensity = { browserVM.cycleGridDensity() },
                onToggleFollowTag = { browserVM.toggleFollowTag(it) },
                onToggleSavedSearch = { settingsRepo.toggleSavedSearch(it) },
                onSendToMassDownloader = {
                    massDownloaderVM.applyFromBrowse(
                        browserState.effectiveQuery(settings.host, settings.username),
                        browserState.ratingFilter,
                        browserState.sortOrder
                    )
                    browserVM.navigateTo(AppDestination.MassDownloader)
                },
                onSelectPost = { post -> browserVM.selectPost(post, openCoverDetail = false) },
                onOpenFullscreen = { post ->
                    browserVM.openFullscreen(
                        posts = browserState.posts.filterOutBlacklisted(settings),
                        initialPost = post
                    )
                },
                onQuickLook = { post -> browserVM.openQuickLook(post) },
                onToggleFavorite = { post -> browserVM.toggleFavorite(post) },
                onQuickDownload = { post -> browserVM.quickSavePost(post) },
                onSaveAs = { post ->
                    pendingSaveAsPost = post
                    saveAsLauncher.launch(settings.formattedFilename(post))
                },
                onNextPage = { browserVM.nextPage() },
                onPreviousPage = { browserVM.previousPage() },
                onOpenSettings = { browserVM.setSettingsSheetOpen(true, tabIndex = 0) },
                onDismissError = { browserVM.clearError() },
                onShowToast = { browserVM.showToast(it) },
                barsVisible = chromeScrollState.barsVisible,
                onToggleCompactFiltersExpanded = {
                    settingsRepo.setCompactFiltersExpanded(!settings.isCompactFiltersExpanded)
                },
                onOpenBlacklist = { showBlacklistDialog = true },
                onToggleBlacklistEnabled = {
                    val next = !settings.blacklistEnabled
                    settingsRepo.setBlacklistEnabled(next)
                    browserVM.showToast(if (next) "Tag blacklist enabled" else "Tag blacklist paused")
                }
            )
        }
    }

    val isGalleryActiveOnFeed = browserState.layoutMode == BrowseLayoutMode.GALLERY &&
        (browserState.destination == AppDestination.Browse ||
            browserState.destination == AppDestination.Favorites ||
            browserState.destination is AppDestination.SavedSearch)

    val inspectorComposable: @Composable (Boolean, () -> Unit) -> Unit = { isCoverDetail, onBack ->
        val selected = browserState.selectedPost
        if (selected != null) {
            PostDetailInspector(
                post = selected,
                settings = settings,
                foldableState = foldableState,
                loadedPools = browserState.loadedPools,
                isFavoriting = browserState.favoritingPostIds.contains(selected.id),
                isDownloading = browserState.isDownloading,
                showMediaPreview = isCoverDetail || !isGalleryActiveOnFeed,
                isCoverScreenDetail = isCoverDetail,
                onBack = onBack,
                onPrevPost = if (browserState.posts.size > 1) { { browserVM.selectPreviousPost() } } else null,
                onNextPost = if (browserState.posts.size > 1) { { browserVM.selectNextPost() } } else null,
                onRequestPoolInfo = { browserVM.fetchPoolIfNeeded(it) },
                onToggleFavorite = { browserVM.toggleFavorite(it) },
                onQuickSave = { browserVM.quickSavePost(it) },
                onSaveAs = { post ->
                    pendingSaveAsPost = post
                    saveAsLauncher.launch(settings.formattedFilename(post))
                },
                onOpenFullscreen = { post ->
                    if (browserState.destination == AppDestination.Pools && poolBrowserState.activePool != null) {
                        val pool = poolBrowserState.activePool
                        browserVM.openFullscreen(
                            posts = poolBrowserState.activePoolPosts.filterOutBlacklisted(settings),
                            initialPost = post,
                            title = pool?.formattedName,
                            isPoolContext = true,
                            pageNumberOffset = ((poolBrowserState.activePoolPage - 1) * 75).coerceAtLeast(0),
                            totalCountOverride = pool?.postIds?.size
                        )
                    } else {
                        browserVM.openFullscreen(
                            posts = browserState.posts.filterOutBlacklisted(settings),
                            initialPost = post
                        )
                    }
                },
                onLoadPostById = { browserVM.loadPostById(it) },
                onSearchTag = { browserVM.searchForTag(it) },
                onAppendTag = { tag, neg -> browserVM.appendTagToSearch(tag, neg) },
                onToggleFollowTag = { browserVM.toggleFollowTag(it) },
                onToggleSavedSearch = { tag ->
                    settingsRepo.toggleSavedSearch(tag)
                    browserVM.showToast(
                        if (settingsRepo.isSavedSearch(tag)) "Pinned \"$tag\"" else "Unpinned \"$tag\""
                    )
                },
                onToggleBlacklistTag = { tag ->
                    val added = settingsRepo.toggleBlacklistedTag(tag)
                    browserVM.showToast(
                        if (added) "Blacklisted \"$tag\"" else "Removed \"$tag\" from blacklist"
                    )
                },
                onOpenPool = { browserVM.openPoolInBrowser(it) },
                onToggleFollowPoolById = { browserVM.toggleFollowPoolById(it) },
                onDownloadPoolById = { browserVM.openPoolIdInDownloader(it) },
                onShowToast = { browserVM.showToast(it) }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LiquidGlassCanvasBackground()
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .liquidGlassPanel(cornerRadius = 18.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = LiquidGlassColors.Cyan, modifier = Modifier.size(34.dp))
                    Text("No Post Selected", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Tap any upload in the grid to inspect media, categorized tags, pools, and favorites.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LiquidGlassColors.TextSecondary
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.Escape -> {
                        when {
                            browserState.fullscreenContext != null -> { browserVM.closeFullscreen(); true }
                            browserState.quickLookPost != null -> { browserVM.openQuickLook(null); true }
                            else -> false
                        }
                    }
                    Key.DirectionLeft -> {
                        if (browserState.fullscreenContext != null || browserState.quickLookPost != null) {
                            browserVM.selectPreviousPost(); true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (browserState.fullscreenContext != null || browserState.quickLookPost != null) {
                            browserVM.selectNextPost(); true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        LiquidGlassCanvasBackground()

        if (foldableState.isCompact) {
            // Z Fold 8 Folded Cover Screen Layout
            Scaffold(
                containerColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                topBar = {
                    AnimatedVisibility(
                        visible = !browserState.isCoverDetailOpen && chromeScrollState.barsVisible,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                    ) {
                        CompactTopBar(
                            destination = browserState.destination,
                            host = settings.host,
                            layoutMode = browserState.layoutMode,
                            totalBadge = totalBadge,
                            onToggleHost = {
                                val nextHost = if (settings.host == E621Host.E621) E621Host.E926 else E621Host.E621
                                settingsRepo.setHost(nextHost)
                                browserVM.performSearch()
                            },
                            onToggleLayoutMode = {
                                browserVM.setLayoutMode(
                                    if (browserState.layoutMode == BrowseLayoutMode.GRID) BrowseLayoutMode.GALLERY else BrowseLayoutMode.GRID
                                )
                            },
                            onRefresh = { browserVM.loadPosts(resetPage = false) },
                            onOpenUpdates = { browserVM.setUpdatesSheetOpen(true) },
                            onOpenSettings = { browserVM.setSettingsSheetOpen(true, tabIndex = 0) }
                        )
                    }
                },
                bottomBar = {
                    AnimatedVisibility(
                        visible = !browserState.isCoverDetailOpen && chromeScrollState.barsVisible,
                        enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
                    ) {
                        NavigationBar(
                            containerColor = Color(0xEB0B1528),
                            contentColor = LiquidGlassColors.TextPrimary
                        ) {
                            NavigationBarItem(
                                selected = browserState.destination == AppDestination.Browse || browserState.destination is AppDestination.SavedSearch,
                                onClick = { browserVM.navigateTo(AppDestination.Browse) },
                                icon = { Icon(Icons.Filled.GridView, contentDescription = "Browse") },
                                label = { Text("Browse", fontSize = 10.sp) }
                            )
                            NavigationBarItem(
                                selected = browserState.destination == AppDestination.Favorites,
                                onClick = { browserVM.navigateTo(AppDestination.Favorites) },
                                icon = { Icon(Icons.Filled.Favorite, contentDescription = "Favorites") },
                                label = { Text("Favs", fontSize = 10.sp) }
                            )
                            NavigationBarItem(
                                selected = browserState.destination == AppDestination.FollowedTags || browserState.destination == AppDestination.FollowedPools,
                                onClick = {
                                    if (totalNewPools > totalNewTags && totalNewPools > 0) {
                                        browserVM.navigateTo(AppDestination.FollowedPools)
                                    } else {
                                        browserVM.navigateTo(AppDestination.FollowedTags)
                                    }
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (totalBadge > 0) {
                                                Badge(containerColor = LiquidGlassColors.Pink) { Text("$totalBadge") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = "Followed")
                                    }
                                },
                                label = { Text("Followed", fontSize = 10.sp) }
                            )
                            NavigationBarItem(
                                selected = browserState.destination == AppDestination.Pools,
                                onClick = { browserVM.navigateTo(AppDestination.Pools) },
                                icon = { Icon(Icons.Filled.AutoStories, contentDescription = "Pools") },
                                label = { Text("Pools", fontSize = 10.sp) }
                            )
                            NavigationBarItem(
                                selected = browserState.destination == AppDestination.PoolDownloader ||
                                    browserState.destination == AppDestination.MassDownloader,
                                onClick = { showMoreSheet = true },
                                icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = "More") },
                                label = { Text("More", fontSize = 10.sp) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .nestedScroll(chromeScrollState.nestedScrollConnection)
                ) {
                    if (browserState.isCoverDetailOpen && browserState.selectedPost != null) {
                        inspectorComposable(true) { browserVM.closeCoverDetail() }
                    } else {
                        activeScreenContent()
                    }
                }
            }
        } else {
            // Z Fold 8 Unfolded / Book Mode Dual-Pane Layout
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Color(0xF50E192E),
                        drawerContentColor = LiquidGlassColors.TextPrimary,
                        modifier = Modifier.width(270.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "e621 Browser",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LiquidGlassColors.Cyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                            DrawerDestItem("Browse Uploads", Icons.Filled.GridView, browserState.destination == AppDestination.Browse) {
                                browserVM.navigateTo(AppDestination.Browse)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem("My Favorites", Icons.Filled.Favorite, browserState.destination == AppDestination.Favorites) {
                                browserVM.navigateTo(AppDestination.Favorites)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem(
                                "Followed Tags",
                                Icons.Filled.NotificationsActive,
                                browserState.destination == AppDestination.FollowedTags,
                                badgeCount = totalNewTags
                            ) {
                                browserVM.navigateTo(AppDestination.FollowedTags)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem("Pool Browser", Icons.Filled.AutoStories, browserState.destination == AppDestination.Pools) {
                                browserVM.navigateTo(AppDestination.Pools)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem(
                                "Followed Pools",
                                Icons.Filled.MenuBook,
                                browserState.destination == AppDestination.FollowedPools,
                                badgeCount = totalNewPools
                            ) {
                                browserVM.navigateTo(AppDestination.FollowedPools)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem("Pool Downloader", Icons.Filled.FormatListNumbered, browserState.destination == AppDestination.PoolDownloader) {
                                browserVM.navigateTo(AppDestination.PoolDownloader)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem("Mass Downloader", Icons.Filled.Download, browserState.destination == AppDestination.MassDownloader) {
                                browserVM.navigateTo(AppDestination.MassDownloader)
                                scope.launch { drawerState.close() }
                            }
                            DrawerDestItem(
                                "Tag Blacklist",
                                Icons.Filled.Block,
                                false,
                                badgeCount = if (settings.blacklistEnabled) settings.blacklistedTags.size else 0
                            ) {
                                scope.launch { drawerState.close() }
                                showBlacklistDialog = true
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.White.copy(alpha = 0.14f))
                            Text(
                                "SAVED TAG SEARCHES",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LiquidGlassColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            for (query in settings.savedSearches) {
                                NavigationDrawerItem(
                                    selected = browserState.destination == AppDestination.SavedSearch(query),
                                    onClick = {
                                        browserVM.navigateTo(AppDestination.SavedSearch(query))
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    badge = {
                                        IconButton(
                                            onClick = { settingsRepo.toggleSavedSearch(query) },
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassPanel(cornerRadius = 12.dp)
                                    .clickable {
                                        scope.launch { drawerState.close() }
                                        browserVM.setSettingsSheetOpen(true, tabIndex = 0)
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = if (settings.hasCredentials) LiquidGlassColors.Green else LiquidGlassColors.Orange
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (settings.hasCredentials) settings.username else "Not Signed In",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (settings.hasCredentials) "API Key Active" else "Tap to set API Key",
                                        fontSize = 10.sp,
                                        color = LiquidGlassColors.TextSecondary
                                    )
                                }
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    val railWidthDp = 76.dp
                    NavigationRail(
                        containerColor = Color(0xEB0B1528),
                        contentColor = LiquidGlassColors.TextPrimary,
                        modifier = Modifier.width(railWidthDp),
                        header = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open Sidebar")
                            }
                        }
                    ) {
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.Browse || browserState.destination is AppDestination.SavedSearch,
                            onClick = { browserVM.navigateTo(AppDestination.Browse) },
                            icon = { Icon(Icons.Filled.GridView, contentDescription = "Browse") },
                            label = { Text("Browse", fontSize = 10.sp) }
                        )
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.Favorites,
                            onClick = { browserVM.navigateTo(AppDestination.Favorites) },
                            icon = { Icon(Icons.Filled.Favorite, contentDescription = "Favorites") },
                            label = { Text("Favs", fontSize = 10.sp) }
                        )
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.FollowedTags,
                            onClick = { browserVM.navigateTo(AppDestination.FollowedTags) },
                            icon = {
                                BadgedBox(badge = { if (totalNewTags > 0) Badge(containerColor = LiquidGlassColors.Pink) { Text("$totalNewTags") } }) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Followed Tags")
                                }
                            },
                            label = { Text("Tags", fontSize = 10.sp) }
                        )
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.Pools,
                            onClick = { browserVM.navigateTo(AppDestination.Pools) },
                            icon = { Icon(Icons.Filled.AutoStories, contentDescription = "Pools") },
                            label = { Text("Pools", fontSize = 10.sp) }
                        )
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.FollowedPools,
                            onClick = { browserVM.navigateTo(AppDestination.FollowedPools) },
                            icon = {
                                BadgedBox(badge = { if (totalNewPools > 0) Badge(containerColor = LiquidGlassColors.Purple) { Text("$totalNewPools") } }) {
                                    Icon(Icons.Filled.MenuBook, contentDescription = "Followed Pools")
                                }
                            },
                            label = { Text("F.Pools", fontSize = 10.sp) }
                        )
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.PoolDownloader,
                            onClick = { browserVM.navigateTo(AppDestination.PoolDownloader) },
                            icon = {
                                if (poolDlState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.FormatListNumbered, contentDescription = "Pool Downloader")
                                }
                            },
                            label = { Text("Pool DL", fontSize = 10.sp) }
                        )
                        NavigationRailItem(
                            selected = browserState.destination == AppDestination.MassDownloader,
                            onClick = { browserVM.navigateTo(AppDestination.MassDownloader) },
                            icon = {
                                if (massDlState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Download, contentDescription = "Mass Downloader")
                                }
                            },
                            label = { Text("Mass DL", fontSize = 10.sp) }
                        )

                        Spacer(Modifier.weight(1f))

                        IconButton(onClick = { browserVM.setSettingsSheetOpen(true, tabIndex = 0) }) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = if (settings.hasCredentials) LiquidGlassColors.Cyan else LiquidGlassColors.Orange
                            )
                        }
                    }

                    // Content Column + Top Action Bar + Hinge-Aware Dual-Pane Split
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedVisibility(
                            visible = chromeScrollState.barsVisible,
                            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                        ) {
                            UnfoldedTopBar(
                                host = settings.host,
                                layoutMode = browserState.layoutMode,
                                totalBadge = totalBadge,
                                isInspectorOpen = browserState.isInspectorOpen,
                                onToggleHost = {
                                    val nextHost = if (settings.host == E621Host.E621) E621Host.E926 else E621Host.E621
                                    settingsRepo.setHost(nextHost)
                                    browserVM.performSearch()
                                },
                                onToggleLayoutMode = {
                                    browserVM.setLayoutMode(
                                        if (browserState.layoutMode == BrowseLayoutMode.GRID) BrowseLayoutMode.GALLERY else BrowseLayoutMode.GRID
                                    )
                                },
                                onRefresh = { browserVM.loadPosts(resetPage = false) },
                                onOpenUpdates = { browserVM.setUpdatesSheetOpen(true) },
                                onOpenSettings = { browserVM.setSettingsSheetOpen(true, tabIndex = 0) },
                                onToggleInspector = { browserVM.toggleInspector() }
                            )
                        }

                        if (browserState.isInspectorOpen) {
                            if (foldableState.isBookMode && foldableState.hingeLeftDp > railWidthDp + 160.dp) {
                                val leftPaneWidth = (foldableState.hingeLeftDp - railWidthDp).coerceAtLeast(220.dp)
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .width(leftPaneWidth)
                                            .fillMaxHeight()
                                            .nestedScroll(chromeScrollState.nestedScrollConnection)
                                    ) {
                                        activeScreenContent()
                                    }
                                    if (foldableState.hingeWidthDp > 0.dp) {
                                        Spacer(Modifier.width(foldableState.hingeWidthDp))
                                    }
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        inspectorComposable(false) {}
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.54f)
                                            .fillMaxHeight()
                                            .nestedScroll(chromeScrollState.nestedScrollConnection)
                                    ) {
                                        activeScreenContent()
                                    }
                                    Box(modifier = Modifier.weight(0.46f).fillMaxHeight()) {
                                        inspectorComposable(false) {}
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .nestedScroll(chromeScrollState.nestedScrollConnection)
                            ) {
                                activeScreenContent()
                            }
                        }
                    }
                }
            }
        }

        // Global Toast Overlay
        AnimatedVisibility(
            visible = browserState.statusToast != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = if (foldableState.isCompact) {
                        if (chromeScrollState.barsVisible) 88.dp else 24.dp
                    } else {
                        44.dp
                    },
                    start = 16.dp,
                    end = 16.dp
                )
        ) {
            browserState.statusToast?.let { msg ->
                Row(
                    modifier = Modifier
                        .liquidGlassCapsule(isActive = true, tint = LiquidGlassColors.Cyan)
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LiquidGlassColors.Cyan, modifier = Modifier.size(15.dp))
                    Text(msg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    // Cover Screen "More" Sheet (Followed Tags, Followed Pools, Downloaders, Saved Searches, Settings)
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = LiquidGlassColors.PanelElevated,
            contentColor = LiquidGlassColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Explore & Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                MoreMenuRow("Followed Tags", Icons.Filled.NotificationsActive, LiquidGlassColors.Pink, badge = totalNewTags) {
                    showMoreSheet = false
                    browserVM.navigateTo(AppDestination.FollowedTags)
                }
                MoreMenuRow("Followed Pools", Icons.Filled.MenuBook, LiquidGlassColors.Purple, badge = totalNewPools) {
                    showMoreSheet = false
                    browserVM.navigateTo(AppDestination.FollowedPools)
                }
                MoreMenuRow("Pool Downloader (001…)", Icons.Filled.FormatListNumbered, LiquidGlassColors.Purple) {
                    showMoreSheet = false
                    browserVM.navigateTo(AppDestination.PoolDownloader)
                }
                MoreMenuRow("Mass Tag Downloader", Icons.Filled.Download, LiquidGlassColors.Cyan) {
                    showMoreSheet = false
                    browserVM.navigateTo(AppDestination.MassDownloader)
                }
                MoreMenuRow(
                    "Tag Blacklist",
                    Icons.Filled.Block,
                    LiquidGlassColors.Red,
                    badge = if (settings.blacklistEnabled) settings.blacklistedTags.size else 0
                ) {
                    showMoreSheet = false
                    showBlacklistDialog = true
                }
                MoreMenuRow("Settings & Account", Icons.Filled.Settings, if (settings.hasCredentials) LiquidGlassColors.Green else LiquidGlassColors.Orange) {
                    showMoreSheet = false
                    browserVM.setSettingsSheetOpen(true, tabIndex = 0)
                }
                updateState.availableRelease?.let { release ->
                    MoreMenuRow("App Update Available (v${release.versionName})", Icons.Filled.SystemUpdate, LiquidGlassColors.Cyan, badge = 1) {
                        showMoreSheet = false
                        updateVM.openUpdateDialog()
                    }
                }

                if (settings.savedSearches.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = Color.White.copy(alpha = 0.14f))
                    Text("Saved Tag Searches", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LiquidGlassColors.TextSecondary)
                    for (query in settings.savedSearches) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 10.dp)
                                .clickable {
                                    showMoreSheet = false
                                    browserVM.navigateTo(AppDestination.SavedSearch(query))
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = LiquidGlassColors.Orange, modifier = Modifier.size(16.dp))
                            Text(query, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(
                                onClick = { settingsRepo.toggleSavedSearch(query) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (browserState.showUpdatesSheet) {
        UpdatesBottomSheet(
            tagUpdatesCount = totalNewTags,
            poolUpdatesCount = totalNewPools,
            isChecking = tagsState.isChecking || poolsFollowState.isChecking,
            onDismiss = { browserVM.setUpdatesSheetOpen(false) },
            onOpenFollowedTags = {
                followedTagsVM.selectSubscription(null)
                followedTagsVM.setFeedFilter(com.evanlands.e621browser.data.model.FollowedFeedFilter.NEW_ONLY)
                browserVM.navigateTo(AppDestination.FollowedTags)
            },
            onOpenFollowedPools = {
                followedPoolsVM.selectPool(null)
                followedPoolsVM.setFeedFilter(com.evanlands.e621browser.data.model.FollowedFeedFilter.NEW_ONLY)
                browserVM.navigateTo(AppDestination.FollowedPools)
            },
            onCheckNow = {
                followedTagsVM.checkAllFollowedTags()
                followedPoolsVM.checkAllFollowedPools()
            },
            onClearAll = {
                followedTagsVM.markAsSeen(null)
                followedPoolsVM.markPoolAsSeen(null)
            }
        )
    }

    if (browserState.showSettingsSheet) {
        SettingsDialog(
            settings = settings,
            settingsRepo = settingsRepo,
            apiClient = app.apiClient,
            updateState = updateState,
            onCheckForUpdates = { updateVM.checkForUpdates(manual = true) },
            onOpenAvailableUpdate = {
                browserVM.setSettingsSheetOpen(false)
                updateVM.openUpdateDialog()
            },
            onOpenBlacklist = {
                browserVM.setSettingsSheetOpen(false)
                showBlacklistDialog = true
            },
            onPickDownloadFolder = {
                pendingFolderAction = FolderPickerAction.BaseDownloadFolder
                folderPickerLauncher.launch(null)
            },
            onPickPoolFolder = { poolId ->
                pendingFolderAction = FolderPickerAction.AssignPoolFolder(poolId)
                folderPickerLauncher.launch(null)
            },
            onExportJson = { exportJsonLauncher.launch("E621Browser-TagsAndPools.json") },
            onImportJson = { mode ->
                pendingImportMode = mode
                importJsonLauncher.launch(arrayOf("application/json", "*/*"))
            },
            backupStatus = backupStatus,
            onSyncMonitorSchedule = { BackgroundMonitorScheduler.syncSchedule(context, settingsRepo.current) },
            onDismiss = {
                browserVM.setSettingsSheetOpen(false)
                if (browserState.destination == AppDestination.Favorites) {
                    browserVM.loadPosts(resetPage = true)
                }
            }
        )
    }

    browserState.quickLookPost?.let { qlPost ->
        PostQuickLookDialog(
            post = qlPost,
            settings = settings,
            isFavoriting = browserState.favoritingPostIds.contains(qlPost.id),
            onDismiss = { browserVM.openQuickLook(null) },
            onToggleFavorite = { browserVM.toggleFavorite(it) },
            onQuickSave = { browserVM.quickSavePost(it) },
            onOpenInInspector = { post ->
                browserVM.selectPost(
                    post,
                    openCoverDetail = foldableState.isCompact,
                    openInspector = true
                )
            },
            onOpenFullscreen = { post ->
                browserVM.openQuickLook(null)
                if (browserState.destination == AppDestination.Pools && poolBrowserState.activePool != null) {
                    val pool = poolBrowserState.activePool
                    browserVM.openFullscreen(
                        posts = poolBrowserState.activePoolPosts.filterOutBlacklisted(settings),
                        initialPost = post,
                        title = pool?.formattedName,
                        isPoolContext = true,
                        pageNumberOffset = ((poolBrowserState.activePoolPage - 1) * 75).coerceAtLeast(0),
                        totalCountOverride = pool?.postIds?.size
                    )
                } else {
                    browserVM.openFullscreen(
                        posts = browserState.posts.filterOutBlacklisted(settings),
                        initialPost = post
                    )
                }
            }
        )
    }

    browserState.fullscreenContext?.let { fsContext ->
        FullscreenMediaDialog(
            viewerContext = fsContext,
            settings = settings,
            foldableState = foldableState,
            loadedPools = browserState.loadedPools,
            favoritingPostIds = browserState.favoritingPostIds,
            isDownloading = browserState.isDownloading,
            onDismiss = { browserVM.closeFullscreen() },
            onPageChanged = { pageIdx -> browserVM.onFullscreenPageChanged(pageIdx) },
            onRequestPoolInfo = { browserVM.fetchPoolIfNeeded(it) },
            onToggleFavorite = { browserVM.toggleFavorite(it) },
            onQuickSave = { browserVM.quickSavePost(it) },
            onSaveAs = { post ->
                pendingSaveAsPost = post
                saveAsLauncher.launch(settings.formattedFilename(post))
            },
            onLoadPostById = { browserVM.loadPostById(it) },
            onSearchTag = { browserVM.searchForTag(it) },
            onAppendTag = { tag, neg -> browserVM.appendTagToSearch(tag, neg) },
            onToggleFollowTag = { browserVM.toggleFollowTag(it) },
            onToggleSavedSearch = { tag ->
                settingsRepo.toggleSavedSearch(tag)
                browserVM.showToast(
                    if (settingsRepo.isSavedSearch(tag)) "Pinned \"$tag\"" else "Unpinned \"$tag\""
                )
            },
            onToggleBlacklistTag = { tag ->
                val added = settingsRepo.toggleBlacklistedTag(tag)
                browserVM.showToast(
                    if (added) "Blacklisted \"$tag\"" else "Removed \"$tag\" from blacklist"
                )
            },
            onOpenPool = { browserVM.openPoolInBrowser(it) },
            onToggleFollowPoolById = { browserVM.toggleFollowPoolById(it) },
            onDownloadPoolById = { browserVM.openPoolIdInDownloader(it) },
            onShowToast = { browserVM.showToast(it) }
        )
    }

    if (showBlacklistDialog) {
        TagBlacklistDialog(
            settings = settings,
            apiClient = app.apiClient,
            onSetEnabled = { settingsRepo.setBlacklistEnabled(it) },
            onAddTags = { raw -> settingsRepo.addBlacklistedTags(raw) },
            onRemoveTag = { rule -> settingsRepo.removeBlacklistedTag(rule) },
            onClearAll = { settingsRepo.clearBlacklistedTags() },
            onDismiss = { showBlacklistDialog = false }
        )
    }

    if (updateState.showUpdateDialog) {
        updateState.availableRelease?.let { release ->
            AppUpdateDialog(
                release = release,
                state = updateState,
                onDownloadAndInstall = { updateVM.downloadAndInstall() },
                onCancelDownload = { updateVM.cancelDownload() },
                onRetryInstall = { updateVM.installDownloadedApk(context) },
                onOpenUnknownSourcesSettings = { updateVM.openInstallUnknownAppsSettings(context) },
                onSkipVersion = { updateVM.skipAvailableVersion() },
                onDismiss = { updateVM.dismissDialog() }
            )
        }
    }
}

@Composable
private fun CompactTopBar(
    destination: AppDestination,
    host: E621Host,
    layoutMode: BrowseLayoutMode,
    totalBadge: Int,
    onToggleHost: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onRefresh: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val title = when (destination) {
        AppDestination.Browse -> "e621 Browser"
        AppDestination.Favorites -> "My Favorites"
        AppDestination.FollowedTags -> "Followed Tags"
        AppDestination.Pools -> "Pool Browser"
        AppDestination.FollowedPools -> "Followed Pools"
        AppDestination.PoolDownloader -> "Pool Downloader"
        AppDestination.MassDownloader -> "Mass Downloader"
        is AppDestination.SavedSearch -> destination.query
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        LiquidGlassPillButton(
            onClick = onToggleHost,
            isProminent = host == E621Host.E926,
            tint = if (host == E621Host.E926) LiquidGlassColors.Green else LiquidGlassColors.Cyan,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(if (host == E621Host.E621) "e621" else "e926", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        if (destination == AppDestination.Browse || destination == AppDestination.Favorites || destination is AppDestination.SavedSearch) {
            IconButton(onClick = onToggleLayoutMode, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (layoutMode == BrowseLayoutMode.GRID) Icons.Filled.PhotoLibrary else Icons.Filled.GridView,
                    contentDescription = "Toggle Gallery/Grid",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
        }

        IconButton(onClick = onOpenUpdates, modifier = Modifier.size(32.dp)) {
            BadgedBox(badge = { if (totalBadge > 0) Badge(containerColor = LiquidGlassColors.Pink) { Text("$totalBadge") } }) {
                Icon(
                    Icons.Filled.Pets,
                    contentDescription = "Updates",
                    tint = if (totalBadge > 0) LiquidGlassColors.Pink else LiquidGlassColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        IconButton(onClick = onOpenSettings, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun UnfoldedTopBar(
    host: E621Host,
    layoutMode: BrowseLayoutMode,
    totalBadge: Int,
    isInspectorOpen: Boolean,
    onToggleHost: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onRefresh: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleInspector: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("e621 Browser", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))

        LiquidGlassPillButton(
            onClick = onToggleHost,
            isProminent = host == E621Host.E926,
            tint = if (host == E621Host.E926) LiquidGlassColors.Green else LiquidGlassColors.Cyan,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(if (host == E621Host.E621) "e621.net" else "e926.net (Safe)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        LiquidGlassPillButton(
            onClick = onToggleLayoutMode,
            isProminent = layoutMode == BrowseLayoutMode.GALLERY,
            tint = LiquidGlassColors.Cyan,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                if (layoutMode == BrowseLayoutMode.GRID) Icons.Filled.GridView else Icons.Filled.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(layoutMode.rawValue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
        }

        LiquidGlassPillButton(
            onClick = onOpenUpdates,
            isProminent = totalBadge > 0,
            tint = LiquidGlassColors.Pink,
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(Icons.Filled.Pets, contentDescription = "Updates", modifier = Modifier.size(14.dp))
            if (totalBadge > 0) {
                Text("$totalBadge", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        IconButton(onClick = onOpenSettings, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
        }

        LiquidGlassPillButton(
            onClick = onToggleInspector,
            isProminent = isInspectorOpen,
            tint = LiquidGlassColors.Cyan,
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(Icons.Filled.ViewSidebar, contentDescription = "Toggle Inspector", modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun DrawerDestItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text(label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        badge = if (badgeCount > 0) {
            {
                Text(
                    text = "$badgeCount NEW",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .background(LiquidGlassColors.Pink, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        } else null
    )
}

@Composable
private fun MoreMenuRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 12.dp, tint = tint, tintOpacity = 0.06f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (badge > 0) {
            Text(
                "$badge NEW",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier
                    .background(tint, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}
