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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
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
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.model.DataImportMode
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.FollowedFeedFilter
import com.evanlands.e621browser.data.model.FollowedTagSubscription
import com.evanlands.e621browser.data.model.filterOutBlacklisted
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.AutocompleteDropdownCard
import com.evanlands.e621browser.ui.components.PostThumbnailCard
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.FollowedTagsUiState
import com.evanlands.e621browser.viewmodel.GridDensity

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FollowedTagsScreen(
    uiState: FollowedTagsUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    isDualPaneActive: Boolean,
    gridDensity: GridDensity,
    selectedPostId: Int?,
    favoritingPostIds: Set<Int>,
    onInputChange: (String) -> Unit,
    onFollowInput: () -> Unit,
    onApplyAutocomplete: (AutocompleteTag) -> Unit,
    onCheckAll: () -> Unit,
    onCheckSingle: (FollowedTagSubscription) -> Unit,
    onSelectSubscription: (String?) -> Unit,
    onSelectFeedFilter: (FollowedFeedFilter) -> Unit,
    onMarkAsSeen: (String?) -> Unit,
    onClearSinglePost: (Int, String) -> Unit,
    onRewindLast5: (String) -> Unit,
    onUnfollow: (FollowedTagSubscription) -> Unit,
    onQuickSaveSection: (FollowedTagSubscription, List<E621Post>) -> Unit,
    onQuickSaveAllDisplayed: () -> Unit,
    onBrowseTag: (String) -> Unit,
    onSendToMassDownloader: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (DataImportMode) -> Unit,
    onSelectPost: (E621Post, List<E621Post>, String?) -> Unit,
    onQuickLook: (E621Post) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickDownload: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val subs = settings.followedTags
    val totalNew = uiState.totalNewPostsCount(subs)
    val displayedPosts = uiState.displayedPosts(subs)
    val sections = uiState.activeTagSections(subs)

    var showBackupMenu by remember { mutableStateOf(false) }
    var contextSub by remember { mutableStateOf<FollowedTagSubscription?>(null) }

    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (foldableState.isCompact) 8.dp else 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header Panel
        Box {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 16.dp, tint = LiquidGlassColors.Pink, tintOpacity = 0.04f)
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
                            .liquidGlassCapsule(isActive = uiState.newTagInput.isNotEmpty(), tint = LiquidGlassColors.Pink)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = LiquidGlassColors.Pink, modifier = Modifier.size(16.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.newTagInput.isEmpty()) {
                                Text(
                                    text = "Follow artist or tags…",
                                    fontSize = 13.sp,
                                    color = LiquidGlassColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = uiState.newTagInput,
                                onValueChange = onInputChange,
                                singleLine = true,
                                textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(LiquidGlassColors.Pink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { onFollowInput() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.newTagInput.isNotEmpty()) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Clear",
                                tint = LiquidGlassColors.TextSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onInputChange("") }
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onFollowInput,
                        enabled = uiState.newTagInput.trim().isNotEmpty(),
                        isProminent = true,
                        tint = LiquidGlassColors.Pink,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        if (!foldableState.isCompact) Text("Follow", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

                    Box {
                        LiquidGlassPillButton(
                            onClick = { showBackupMenu = true },
                            tint = LiquidGlassColors.Cyan,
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

                // Followed Tag Pills Strip
                if (subs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isAll = uiState.selectedSubscriptionId == null
                        Row(
                            modifier = Modifier
                                .liquidGlassCapsule(isActive = isAll, tint = LiquidGlassColors.Pink)
                                .clickable { onSelectSubscription(null) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(12.dp))
                            Text(
                                "All (${subs.size})",
                                fontSize = 11.sp,
                                fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium
                            )
                            if (totalNew > 0) {
                                Text(
                                    "+$totalNew",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .background(LiquidGlassColors.Pink, CircleShape)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        for (sub in subs) {
                            val isSelected = uiState.selectedSubscriptionId == sub.id
                            val count = uiState.newCount(sub.id)
                            Row(
                                modifier = Modifier
                                    .liquidGlassCapsule(
                                        isActive = isSelected,
                                        tint = if (count > 0) LiquidGlassColors.Pink else LiquidGlassColors.Cyan
                                    )
                                    .combinedClickable(
                                        onClick = { onSelectSubscription(sub.id) },
                                        onLongClick = { contextSub = sub }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (count > 0) Icons.Filled.NotificationsActive else Icons.Filled.Tag,
                                    contentDescription = null,
                                    tint = if (count > 0) LiquidGlassColors.Pink else if (isSelected) Color.White else LiquidGlassColors.Cyan,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = sub.query,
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

                // Filter & Batch Actions Row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (mode in FollowedFeedFilter.entries) {
                        val selected = uiState.feedFilter == mode
                        val badgeCount = uiState.selectedSubscriptionId?.let { uiState.newCount(it) } ?: totalNew
                        Row(
                            modifier = Modifier
                                .liquidGlassCapsule(
                                    isActive = selected,
                                    tint = if (mode == FollowedFeedFilter.NEW_ONLY) LiquidGlassColors.Pink else LiquidGlassColors.Cyan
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
                            Text(
                                text = if (mode == FollowedFeedFilter.NEW_ONLY) "${mode.displayName} ($badgeCount)" else mode.displayName,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }

                    if (totalNew > 0) {
                        LiquidGlassPillButton(
                            onClick = { onMarkAsSeen(uiState.selectedSubscriptionId) },
                            tint = LiquidGlassColors.Green,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp), tint = LiquidGlassColors.Green)
                            Text(
                                if (uiState.selectedSubscriptionId == null) "Clear All New" else "Clear New",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (displayedPosts.isNotEmpty()) {
                        LiquidGlassPillButton(
                            onClick = onQuickSaveAllDisplayed,
                            enabled = !uiState.isSavingAllDisplayed,
                            tint = LiquidGlassColors.AccentBlue,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            if (uiState.isSavingAllDisplayed) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                Text("Saving ${uiState.savingAllProgressText ?: ""}", fontSize = 11.sp)
                            } else {
                                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text("Quick Save All (${displayedPosts.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                uiState.checkingStatusText?.let { status ->
                    Text(status, fontSize = 11.sp, color = LiquidGlassColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (uiState.autocompleteSuggestions.isNotEmpty()) {
                AutocompleteDropdownCard(
                    suggestions = uiState.autocompleteSuggestions,
                    tint = LiquidGlassColors.Pink,
                    onSelect = onApplyAutocomplete,
                    modifier = Modifier.padding(top = 54.dp)
                )
            }
        }

        // Main Feed Content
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = LiquidGlassColors.Pink, modifier = Modifier.size(34.dp))
                        Text("No Followed Tags Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Follow artists, characters, or tag combinations above (or from any tag in the inspector). New uploads stay in New Posts until you clear them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiquidGlassColors.TextSecondary
                        )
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
                        CircularProgressIndicator(color = LiquidGlassColors.Pink)
                        Text(
                            uiState.checkingStatusText ?: "Checking followed tags…",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiquidGlassColors.TextSecondary
                        )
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
                            if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) Icons.Filled.CheckCircle else Icons.Filled.Search,
                            contentDescription = null,
                            tint = if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) LiquidGlassColors.Green else LiquidGlassColors.TextSecondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) "No Unread New Posts" else "No Uploads Found",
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
                                    tint = LiquidGlassColors.Cyan
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("View Recent History", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                uiState.selectedSubscriptionId?.let { selId ->
                                    LiquidGlassPillButton(
                                        onClick = { onRewindLast5(selId) },
                                        tint = LiquidGlassColors.Pink
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Text("Show Last 5 as New", fontSize = 12.sp)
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
                            val newCount = uiState.newCount(sub.id)
                            val isSavingSection = uiState.savingSubscriptionIds.contains(sub.id)
                            val savingProgress = uiState.savingProgressBySubscriptionId[sub.id]

                            item(
                                key = "header_${sub.id}",
                                span = StaggeredGridItemSpan.FullLine
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Pink, tintOpacity = 0.05f)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            if (newCount > 0) Icons.Filled.NotificationsActive else Icons.Filled.Tag,
                                            contentDescription = null,
                                            tint = if (newCount > 0) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = sub.query,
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
                                            Text(
                                                text = buildString {
                                                    append("${section.posts.size} post${if (section.posts.size == 1) "" else "s"}")
                                                    sub.baselinePostId?.let { append(" • Baseline #$it") }
                                                },
                                                fontSize = 11.sp,
                                                color = LiquidGlassColors.TextSecondary
                                            )
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LiquidGlassPillButton(
                                            onClick = { onQuickSaveSection(sub, section.posts) },
                                            enabled = !isSavingSection,
                                            tint = LiquidGlassColors.AccentBlue,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            if (isSavingSection) {
                                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                                Text("Saving ${savingProgress ?: ""}", fontSize = 11.sp)
                                            } else {
                                                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Text("Quick Save All (${section.posts.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        if (newCount > 0) {
                                            LiquidGlassPillButton(
                                                onClick = { onMarkAsSeen(sub.id) },
                                                tint = LiquidGlassColors.Green,
                                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Text("Clear New", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        } else {
                                            LiquidGlassPillButton(
                                                onClick = { onRewindLast5(sub.id) },
                                                tint = LiquidGlassColors.Pink,
                                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Text("Last 5 as New", fontSize = 11.sp)
                                            }
                                        }

                                        LiquidGlassPillButton(
                                            onClick = { onBrowseTag(sub.query) },
                                            isProminent = true,
                                            tint = LiquidGlassColors.Cyan,
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                        ) {
                                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Text("Browse Tag", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            items(visibleSectionPosts, key = { "${sub.id}_${it.id}" }) { post ->
                                val isNewPost = uiState.isPostNew(post.id, sub.id, subs)
                                val webUrl = "https://${settings.host.rawValue}/posts/${post.id}"
                                PostThumbnailCard(
                                    post = post,
                                    isSelected = selectedPostId == post.id,
                                    isFavoriting = favoritingPostIds.contains(post.id),
                                    autoplayGifs = settings.autoplayGifsInThumbnails,
                                    onSelect = { onSelectPost(post, visibleSectionPosts, sub.query) },
                                    onQuickLook = { onQuickLook(post) },
                                    onToggleFavorite = { onToggleFavorite(post) },
                                    onQuickDownload = { onQuickDownload(post) },
                                    onSaveAs = { onSaveAs(post) },
                                    onOpenInBrowser = { uriHandler.openUri(webUrl) },
                                    onCopyLink = {
                                        clipboard.setText(AnnotatedString(webUrl))
                                        onShowToast("Copied post URL")
                                    },
                                    topStartOverlay = if (isNewPost) {
                                        {
                                            Row(
                                                modifier = Modifier
                                                    .background(LiquidGlassColors.Pink, CircleShape)
                                                    .clickable { onClearSinglePost(post.id, sub.id) }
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

    contextSub?.let { sub ->
        val newCount = uiState.newCount(sub.id)
        val sectionPosts = if (uiState.feedFilter == FollowedFeedFilter.NEW_ONLY) {
            uiState.newPostsBySubscriptionId[sub.id].orEmpty()
        } else {
            uiState.recentPostsBySubscriptionId[sub.id].orEmpty()
        }
        ModalBottomSheet(
            onDismissRequest = { contextSub = null },
            containerColor = LiquidGlassColors.PanelElevated,
            contentColor = LiquidGlassColors.TextPrimary
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    sub.query,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                SubActionRow(Icons.Filled.Refresh, "Check \"${sub.query}\" Now", LiquidGlassColors.Cyan) {
                    contextSub = null
                    onCheckSingle(sub)
                }
                if (newCount > 0) {
                    SubActionRow(Icons.Filled.CheckCircle, "Clear New Posts", LiquidGlassColors.Green) {
                        contextSub = null
                        onMarkAsSeen(sub.id)
                    }
                }
                SubActionRow(Icons.Filled.History, "Show Last 5 Uploads as New", LiquidGlassColors.Pink) {
                    contextSub = null
                    onRewindLast5(sub.id)
                }
                SubActionRow(Icons.Filled.Search, "Open in Browse Uploads") {
                    contextSub = null
                    onBrowseTag(sub.query)
                }
                if (sectionPosts.isNotEmpty()) {
                    SubActionRow(Icons.Filled.CreateNewFolder, "Quick Save ${sectionPosts.size} Posts…", LiquidGlassColors.AccentBlue) {
                        contextSub = null
                        onQuickSaveSection(sub, sectionPosts)
                    }
                }
                SubActionRow(Icons.Filled.Download, "Send to Mass Downloader") {
                    contextSub = null
                    onSendToMassDownloader(sub.query)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                SubActionRow(Icons.Filled.NotificationsOff, "Unfollow \"${sub.query}\"", LiquidGlassColors.Red) {
                    contextSub = null
                    onUnfollow(sub)
                }
            }
        }
    }
}

@Composable
private fun SubActionRow(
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
