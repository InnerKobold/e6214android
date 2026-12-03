package com.evanlands.e621browser.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import com.evanlands.e621browser.data.model.DataImportMode
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.FollowedFeedFilter
import com.evanlands.e621browser.data.model.FollowedPoolSubscription
import com.evanlands.e621browser.data.model.filterOutBlacklisted
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.PostThumbnailCard
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.FollowedPoolsUiState
import com.evanlands.e621browser.viewmodel.GridDensity

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FollowedPoolsScreen(
    uiState: FollowedPoolsUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    isDualPaneActive: Boolean,
    gridDensity: GridDensity,
    selectedPostId: Int?,
    favoritingPostIds: Set<Int>,
    resolveFolderDisplayName: (String?) -> String,
    resolvePageFilename: (E621Post, Int, Int) -> String,
    onPoolSearchChange: (String) -> Unit,
    onPerformPoolSearch: () -> Unit,
    onDismissSearchResults: () -> Unit,
    onFollowPool: (E621Pool) -> Unit,
    onUnfollowPool: (Int) -> Unit,
    onCheckAll: () -> Unit,
    onCheckSingle: (Int) -> Unit,
    onSelectPool: (Int?) -> Unit,
    onSelectFeedFilter: (FollowedFeedFilter) -> Unit,
    onMarkPoolSeen: (Int?) -> Unit,
    onClearSinglePost: (Int, Int) -> Unit,
    onRewindLast4: (Int) -> Unit,
    onPickPoolFolder: (Int) -> Unit,
    onClearPoolFolder: (Int) -> Unit,
    onOpenPoolFoldersSettings: () -> Unit,
    onQuickSavePoolSection: (FollowedPoolSubscription, List<E621Post>) -> Unit,
    onQuickSaveSinglePage: (E621Post, FollowedPoolSubscription) -> Unit,
    onOpenPoolReader: (Int) -> Unit,
    onDownloadPoolSequential: (Int) -> Unit,
    onOpenPoolsDirectory: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (DataImportMode) -> Unit,
    onSelectPost: (E621Post, List<E621Post>, String?) -> Unit,
    onQuickLook: (E621Post) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val subs = settings.followedPools
    val totalNewPages = uiState.totalNewPagesCount(subs)
    val sections = uiState.activePoolSections(subs)

    var showBackupMenu by remember { mutableStateOf(false) }
    var contextPoolSub by remember { mutableStateOf<FollowedPoolSubscription?>(null) }

    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (foldableState.isCompact) 8.dp else 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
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
                            .liquidGlassCapsule(isActive = uiState.poolSearchText.isNotEmpty(), tint = LiquidGlassColors.Purple)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = LiquidGlassColors.Purple, modifier = Modifier.size(16.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.poolSearchText.isEmpty()) {
                                Text(
                                    "Search pool name to follow…",
                                    fontSize = 13.sp,
                                    color = LiquidGlassColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = uiState.poolSearchText,
                                onValueChange = onPoolSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(LiquidGlassColors.Purple),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onPerformPoolSearch() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.isSearchingPools) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else if (uiState.poolSearchText.isNotEmpty()) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Clear",
                                tint = LiquidGlassColors.TextSecondary,
                                modifier = Modifier.size(16.dp).clickable {
                                    onPoolSearchChange("")
                                    onDismissSearchResults()
                                }
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onPerformPoolSearch,
                        enabled = uiState.poolSearchText.trim().isNotEmpty(),
                        isProminent = true,
                        tint = LiquidGlassColors.Purple,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Find Pools", modifier = Modifier.size(15.dp))
                    }

                    LiquidGlassPillButton(
                        onClick = onCheckAll,
                        enabled = !uiState.isChecking && subs.isNotEmpty(),
                        tint = LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        if (uiState.isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Check Now", modifier = Modifier.size(15.dp))
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onOpenPoolFoldersSettings,
                        tint = LiquidGlassColors.Purple,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Filled.FolderSpecial, contentDescription = "Pool Folders", modifier = Modifier.size(15.dp))
                    }

                    Box {
                        LiquidGlassPillButton(
                            onClick = { showBackupMenu = true },
                            tint = LiquidGlassColors.Purple,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Filled.ImportExport, contentDescription = "Export/Import", modifier = Modifier.size(15.dp))
                        }
                        DropdownMenu(
                            expanded = showBackupMenu,
                            onDismissRequest = { showBackupMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export Saved Tags & Pools (.json)") },
                                leadingIcon = { Icon(Icons.Filled.FileUpload, contentDescription = null) },
                                onClick = {
                                    showBackupMenu = false
                                    onExportJson()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import & Merge (.json)") },
                                leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                                onClick = {
                                    showBackupMenu = false
                                    onImportJson(DataImportMode.MERGE)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import & Replace (.json)") },
                                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                onClick = {
                                    showBackupMenu = false
                                    onImportJson(DataImportMode.REPLACE)
                                }
                            )
                        }
                    }
                }

                // Followed Pool Pills Strip
                if (subs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isAll = uiState.selectedPoolId == null
                        Row(
                            modifier = Modifier
                                .liquidGlassCapsule(isActive = isAll, tint = LiquidGlassColors.Purple)
                                .clickable { onSelectPool(null) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(12.dp))
                            Text("All (${subs.size})", fontSize = 11.sp, fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium)
                            if (totalNewPages > 0) {
                                Text(
                                    "+$totalNewPages",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .background(LiquidGlassColors.Purple, CircleShape)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        for (sub in subs) {
                            val isSelected = uiState.selectedPoolId == sub.poolId
                            val count = uiState.newCount(sub.poolId)
                            Row(
                                modifier = Modifier
                                    .liquidGlassCapsule(
                                        isActive = isSelected,
                                        tint = if (count > 0) LiquidGlassColors.Pink else LiquidGlassColors.Purple
                                    )
                                    .combinedClickable(
                                        onClick = { onSelectPool(sub.poolId) },
                                        onLongClick = { contextPoolSub = sub }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    if (count > 0) Icons.Filled.NotificationsActive else Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = if (count > 0) LiquidGlassColors.Pink else if (isSelected) Color.White else LiquidGlassColors.Purple,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    sub.formattedName,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (count > 0) {
                                    Text(
                                        "+$count",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .background(LiquidGlassColors.Pink, CircleShape)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter Strip
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (mode in FollowedFeedFilter.entries) {
                        val selected = uiState.feedFilter == mode
                        val label = if (mode == FollowedFeedFilter.NEW_ONLY) {
                            val c = uiState.selectedPoolId?.let { uiState.newCount(it) } ?: totalNewPages
                            "New Posts ($c)"
                        } else {
                            "Recent Pool Pages"
                        }
                        Row(
                            modifier = Modifier
                                .liquidGlassCapsule(
                                    isActive = selected,
                                    tint = if (mode == FollowedFeedFilter.NEW_ONLY) LiquidGlassColors.Pink else LiquidGlassColors.Purple
                                )
                                .clickable { onSelectFeedFilter(mode) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (mode == FollowedFeedFilter.NEW_ONLY) Icons.Filled.AutoAwesome else Icons.Filled.History,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(label, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }

                    if (totalNewPages > 0) {
                        LiquidGlassPillButton(
                            onClick = { onMarkPoolSeen(uiState.selectedPoolId) },
                            tint = LiquidGlassColors.Green,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp), tint = LiquidGlassColors.Green)
                            Text(
                                if (uiState.selectedPoolId == null) "Clear All New" else "Clear New",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                uiState.checkingStatusText?.let { status ->
                    Text(status, fontSize = 11.sp, color = LiquidGlassColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Live Pool Search Results Dropdown
            if (uiState.poolSearchResults.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(top = 56.dp)
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Purple, tintOpacity = 0.08f)
                        .heightIn(max = 280.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Matching Pools on ${settings.host.rawValue}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LiquidGlassColors.TextSecondary, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = LiquidGlassColors.TextSecondary,
                            modifier = Modifier.size(16.dp).clickable { onDismissSearchResults() }
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        for (pool in uiState.poolSearchResults) {
                            val isAlready = settings.followedPools.any { it.poolId == pool.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pool.formattedName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Pool #${pool.id} • ${pool.categoryDisplay} • ${pool.postCount} pages", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
                                }
                                LiquidGlassPillButton(
                                    onClick = {
                                        if (isAlready) onUnfollowPool(pool.id) else onFollowPool(pool)
                                    },
                                    isProminent = true,
                                    tint = if (isAlready) LiquidGlassColors.Pink else LiquidGlassColors.Purple,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        if (isAlready) Icons.Filled.NotificationsActive else Icons.Filled.AddCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(if (isAlready) "Following" else "Follow", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        }
                    }
                }
            }
        }

        // Main Pool Feed
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                subs.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = LiquidGlassColors.Purple, modifier = Modifier.size(34.dp))
                        Text("No Followed Pools Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Search for a pool above or follow pools from the Pool Browser. Newly added pages stay in New Posts until cleared.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiquidGlassColors.TextSecondary
                        )
                        LiquidGlassPillButton(onClick = onOpenPoolsDirectory, isProminent = true, tint = LiquidGlassColors.Purple) {
                            Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Browse Pools Directory", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                uiState.isChecking && sections.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = LiquidGlassColors.Purple)
                        Text(uiState.checkingStatusText ?: "Checking followed pools…", color = LiquidGlassColors.TextSecondary)
                    }
                }

                sections.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .liquidGlassPanel(cornerRadius = 18.dp)
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) Icons.Filled.CheckCircle else Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) LiquidGlassColors.Green else LiquidGlassColors.TextSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) "No Unread Pool Pages" else "No Pool Pages Found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPillButton(
                                    onClick = { onSelectFeedFilter(FollowedFeedFilter.ALL_RECENT) },
                                    isProminent = true,
                                    tint = LiquidGlassColors.Purple
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("View Recent Pages", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                uiState.selectedPoolId?.let { selId ->
                                    LiquidGlassPillButton(
                                        onClick = { onRewindLast4(selId) },
                                        tint = LiquidGlassColors.Pink
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text("Last 4 as New", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val columns = foldableState.gridColumns(gridDensity, isDualPaneActive)
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(columns),
                        contentPadding = PaddingValues(0.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalItemSpacing = 2.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        sections.forEach { section ->
                            val sub = section.subscription
                            val visibleSectionPosts = section.posts.filterOutBlacklisted(settings)
                            val newCount = uiState.newCount(sub.poolId)
                            val totalPages = uiState.latestPoolsById[sub.poolId]?.postIds?.size
                                ?: sub.latestObservedPostIds.size
                            val isSavingPool = uiState.savingPoolIds.contains(sub.poolId)
                            val savingProgress = uiState.savingProgressByPoolId[sub.poolId]

                            item(
                                key = "pool_header_${sub.poolId}",
                                span = StaggeredGridItemSpan.FullLine
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Purple, tintOpacity = 0.05f)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = LiquidGlassColors.Purple, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    sub.formattedName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (newCount > 0) {
                                                    Text(
                                                        "+$newCount NEW",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        modifier = Modifier
                                                            .background(LiquidGlassColors.Pink, CircleShape)
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("Pool #${sub.poolId} • $totalPages pages", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
                                                Row(
                                                    modifier = Modifier
                                                        .liquidGlassCapsule(
                                                            isActive = false,
                                                            tint = if (sub.hasAssignedFolder) LiquidGlassColors.Cyan else LiquidGlassColors.Orange
                                                        )
                                                        .clickable { onPickPoolFolder(sub.poolId) }
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        if (sub.hasAssignedFolder) Icons.Filled.Folder else Icons.Filled.CreateNewFolder,
                                                        contentDescription = null,
                                                        tint = if (sub.hasAssignedFolder) LiquidGlassColors.Cyan else LiquidGlassColors.Orange,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = if (sub.hasAssignedFolder) {
                                                            resolveFolderDisplayName(sub.assignedFolderPath)
                                                        } else {
                                                            "Assign Folder…"
                                                        },
                                                        fontSize = 10.sp,
                                                        color = if (sub.hasAssignedFolder) LiquidGlassColors.Cyan else LiquidGlassColors.Orange,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LiquidGlassPillButton(
                                            onClick = { onQuickSavePoolSection(sub, section.posts) },
                                            enabled = !isSavingPool,
                                            isProminent = sub.hasAssignedFolder,
                                            tint = LiquidGlassColors.AccentBlue,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            if (isSavingPool) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                                Text("Saving ${savingProgress ?: ""}", fontSize = 11.sp)
                                            } else {
                                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Text(
                                                    if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) {
                                                        "Quick Save New (${section.posts.size})"
                                                    } else {
                                                        "Quick Save (${section.posts.size})"
                                                    },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        if (newCount > 0) {
                                            LiquidGlassPillButton(
                                                onClick = { onMarkPoolSeen(sub.poolId) },
                                                tint = LiquidGlassColors.Green,
                                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Text("Clear New", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        } else {
                                            LiquidGlassPillButton(
                                                onClick = { onRewindLast4(sub.poolId) },
                                                tint = LiquidGlassColors.Pink,
                                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Text("Last 4 as New", fontSize = 11.sp)
                                            }
                                        }

                                        LiquidGlassPillButton(
                                            onClick = { onDownloadPoolSequential(sub.poolId) },
                                            tint = LiquidGlassColors.Cyan,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Icon(Icons.Filled.FormatListNumbered, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Text("Download Pool", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }

                                        LiquidGlassPillButton(
                                            onClick = { onOpenPoolReader(sub.poolId) },
                                            isProminent = true,
                                            tint = LiquidGlassColors.Purple,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Text("Open Reader", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            items(visibleSectionPosts, key = { "${sub.poolId}_${it.id}" }) { post ->
                                val isNewPage = uiState.isPostNew(post.id, sub.poolId)
                                val pageInfo = uiState.pagePosition(post.id, sub.poolId, subs)
                                val webUrl = "https://${settings.host.rawValue}/posts/${post.id}"
                                val labelText = pageInfo?.let {
                                    val fname = resolvePageFilename(post, sub.poolId, it.first)
                                    "P.${it.first}/${it.second} ($fname)"
                                }
                                PostThumbnailCard(
                                    post = post,
                                    isSelected = selectedPostId == post.id,
                                    isFavoriting = favoritingPostIds.contains(post.id),
                                    autoplayGifs = settings.autoplayGifsInThumbnails,
                                    onSelect = { onSelectPost(post, visibleSectionPosts, sub.formattedName) },
                                    onQuickLook = { onQuickLook(post) },
                                    onToggleFavorite = { onToggleFavorite(post) },
                                    onQuickDownload = { onQuickSaveSinglePage(post, sub) },
                                    onSaveAs = { onSaveAs(post) },
                                    onOpenInBrowser = { uriHandler.openUri(webUrl) },
                                    onCopyLink = {
                                        clipboard.setText(AnnotatedString(webUrl))
                                        onShowToast("Copied post URL")
                                    },
                                    bottomLabel = labelText,
                                    bottomLabelHighlight = isNewPage,
                                    topStartOverlay = if (isNewPage) {
                                        {
                                            Row(
                                                modifier = Modifier
                                                    .background(LiquidGlassColors.Pink, CircleShape)
                                                    .clickable { onClearSinglePost(post.id, sub.poolId) }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text("NEW", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(9.dp))
                                            }
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    contextPoolSub?.let { sub ->
        val newCount = uiState.newCount(sub.poolId)
        val poolPosts = if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) {
            uiState.newPostsByPoolId[sub.poolId].orEmpty()
        } else {
            uiState.recentPostsByPoolId[sub.poolId].orEmpty()
        }
        ModalBottomSheet(
            onDismissRequest = { contextPoolSub = null },
            containerColor = LiquidGlassColors.PanelElevated,
            contentColor = LiquidGlassColors.TextPrimary
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    sub.formattedName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                PoolSubSheetItem(Icons.Filled.Refresh, "Check \"${sub.formattedName}\" Now", LiquidGlassColors.Cyan) {
                    contextPoolSub = null
                    onCheckSingle(sub.poolId)
                }
                if (newCount > 0) {
                    PoolSubSheetItem(Icons.Filled.CheckCircle, "Clear New Pages", LiquidGlassColors.Green) {
                        contextPoolSub = null
                        onMarkPoolSeen(sub.poolId)
                    }
                }
                PoolSubSheetItem(Icons.Filled.History, "Show Last 4 Pages as New", LiquidGlassColors.Pink) {
                    contextPoolSub = null
                    onRewindLast4(sub.poolId)
                }
                PoolSubSheetItem(
                    Icons.Filled.CreateNewFolder,
                    if (sub.hasAssignedFolder) "Reselect Designated Folder…" else "Assign Designated Folder…",
                    LiquidGlassColors.Cyan
                ) {
                    contextPoolSub = null
                    onPickPoolFolder(sub.poolId)
                }
                if (sub.hasAssignedFolder) {
                    PoolSubSheetItem(Icons.Filled.Delete, "Unassign Folder", LiquidGlassColors.Orange) {
                        contextPoolSub = null
                        onClearPoolFolder(sub.poolId)
                    }
                }
                if (poolPosts.isNotEmpty()) {
                    PoolSubSheetItem(Icons.Filled.Download, "Quick Save ${poolPosts.size} Pages (000 Format)", LiquidGlassColors.AccentBlue) {
                        contextPoolSub = null
                        onQuickSavePoolSection(sub, poolPosts)
                    }
                }
                PoolSubSheetItem(Icons.Filled.MenuBook, "Open Full Pool Reader", LiquidGlassColors.Purple) {
                    contextPoolSub = null
                    onOpenPoolReader(sub.poolId)
                }
                PoolSubSheetItem(Icons.Filled.FormatListNumbered, "Download Pool in Sequential Order…") {
                    contextPoolSub = null
                    onDownloadPoolSequential(sub.poolId)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                PoolSubSheetItem(Icons.Filled.NotificationsOff, "Unfollow Pool", LiquidGlassColors.Red) {
                    contextPoolSub = null
                    onUnfollowPool(sub.poolId)
                }
            }
        }
    }
}

@Composable
private fun PoolSubSheetItem(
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
