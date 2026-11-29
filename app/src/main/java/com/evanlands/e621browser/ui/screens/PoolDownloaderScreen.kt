package com.evanlands.e621browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.BatchDownloadItemStatus
import com.evanlands.e621browser.viewmodel.PoolDownloadItem
import com.evanlands.e621browser.viewmodel.PoolDownloaderUiState
import com.evanlands.e621browser.viewmodel.PoolPageNamingStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoolDownloaderScreen(
    uiState: PoolDownloaderUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    onSearchChange: (String) -> Unit,
    onPerformSearch: () -> Unit,
    onDismissSearchResults: () -> Unit,
    onSelectPool: (E621Pool, Boolean) -> Unit,
    onSelectFollowedPoolId: (Int) -> Unit,
    onSetNamingStyle: (PoolPageNamingStyle) -> Unit,
    onSetFolderOverride: (String) -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenPoolInReader: (Int) -> Unit,
    onOpenDownloaderSettings: () -> Unit,
    onOpenPoolsDirectory: () -> Unit,
    onSelectPost: (E621Post) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNamingMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (foldableState.isCompact) 8.dp else 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Configuration Header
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
                                    "Pool name or #ID…",
                                    fontSize = 13.sp,
                                    color = LiquidGlassColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = uiState.poolSearchText,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(LiquidGlassColors.Purple),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onPerformSearch() }),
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
                                    onSearchChange("")
                                    onDismissSearchResults()
                                }
                            )
                        }
                    }

                    LiquidGlassPillButton(
                        onClick = onPerformSearch,
                        enabled = uiState.poolSearchText.trim().isNotEmpty(),
                        isProminent = true,
                        tint = LiquidGlassColors.Purple,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Find Pool", modifier = Modifier.size(15.dp))
                    }

                    LiquidGlassPillButton(
                        onClick = onOpenDownloaderSettings,
                        tint = LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = "Base Folder", modifier = Modifier.size(15.dp))
                    }
                }

                // Followed Pools Quick-Pick Chips
                if (settings.followedPools.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Followed:", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
                        for (sub in settings.followedPools) {
                            val selected = uiState.selectedPool?.id == sub.poolId
                            Row(
                                modifier = Modifier
                                    .liquidGlassCapsule(isActive = selected, tint = LiquidGlassColors.Purple)
                                    .clickable { onSelectFollowedPoolId(sub.poolId) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(11.dp))
                                Text(sub.formattedName, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                            }
                        }
                    }
                }

                // Selected Pool Panel
                uiState.selectedPool?.let { pool ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.05f)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${pool.formattedName} • #${pool.id}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${pool.postIds.size} pages → ${settings.downloadDirectoryDisplayName}/${uiState.sanitizedPoolFolderName}",
                                    fontSize = 11.sp,
                                    color = LiquidGlassColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                LiquidGlassPillButton(
                                    onClick = { if (!uiState.isRunning) showNamingMenu = true },
                                    enabled = !uiState.isRunning,
                                    tint = LiquidGlassColors.Purple,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(uiState.namingStyle.displayName, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                DropdownMenu(
                                    expanded = showNamingMenu,
                                    onDismissRequest = { showNamingMenu = false }
                                ) {
                                    for (style in PoolPageNamingStyle.entries) {
                                        DropdownMenuItem(
                                            text = { Text(style.displayName) },
                                            onClick = {
                                                showNamingMenu = false
                                                onSetNamingStyle(style)
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .liquidGlassCapsule()
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Folder:", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
                                Box(modifier = Modifier.weight(1f, fill = false)) {
                                    if (uiState.customFolderNameOverride.isEmpty()) {
                                        Text(pool.formattedName, fontSize = 11.sp, color = LiquidGlassColors.TextSecondary, maxLines = 1)
                                    }
                                    BasicTextField(
                                        value = uiState.customFolderNameOverride,
                                        onValueChange = onSetFolderOverride,
                                        enabled = !uiState.isRunning,
                                        singleLine = true,
                                        textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 11.sp),
                                        cursorBrush = SolidColor(LiquidGlassColors.Cyan)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassPillButton(
                                onClick = { onOpenPoolInReader(pool.id) },
                                tint = LiquidGlassColors.Purple,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Open Reader", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }

                            if (uiState.isRunning) {
                                LiquidGlassPillButton(
                                    onClick = onCancelDownload,
                                    isProminent = true,
                                    tint = LiquidGlassColors.Red,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("Stop Download", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                LiquidGlassPillButton(
                                    onClick = onStartDownload,
                                    isProminent = true,
                                    tint = LiquidGlassColors.Cyan,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("Download ${pool.postIds.size} Pages in Order", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Pool Search Dropdown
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
                        Text("Select a Pool to Download", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LiquidGlassColors.TextSecondary, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(16.dp).clickable { onDismissSearchResults() })
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        for (pool in uiState.poolSearchResults) {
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
                                    onClick = { onSelectPool(pool, false) },
                                    tint = LiquidGlassColors.Purple,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Select", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                LiquidGlassPillButton(
                                    onClick = { onSelectPool(pool, true) },
                                    isProminent = true,
                                    tint = LiquidGlassColors.Cyan,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Download", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        }
                    }
                }
            }
        }

        // Progress & Stats Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 14.dp)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(uiState.statusHeadline, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("${uiState.downloadedCount} saved", fontSize = 11.sp, color = LiquidGlassColors.Green, fontWeight = FontWeight.SemiBold)
                Text("${uiState.skippedCount} skipped", fontSize = 11.sp, color = LiquidGlassColors.Orange, fontWeight = FontWeight.SemiBold)
                if (uiState.failedCount > 0) {
                    Text("${uiState.failedCount} failed", fontSize = 11.sp, color = LiquidGlassColors.Red, fontWeight = FontWeight.SemiBold)
                }
                Text(uiState.formattedBytesDownloaded, fontSize = 11.sp, color = LiquidGlassColors.Cyan, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { uiState.progressFraction },
                color = LiquidGlassColors.Cyan,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Queue Items
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp)
                        .liquidGlassPanel(cornerRadius = 18.dp)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.FormatListNumbered, contentDescription = null, tint = LiquidGlassColors.Purple, modifier = Modifier.size(34.dp))
                    Text(
                        text = if (uiState.selectedPool != null) {
                            "Ready: \"${uiState.selectedPool.formattedName}\""
                        } else {
                            "Sequential Pool Downloader"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (uiState.selectedPool != null) {
                            "Downloads all ${uiState.selectedPool.postIds.size} pages in strict numerical order (${uiState.namingStyle.samplePreview})."
                        } else {
                            "Search for a pool above or tap Download Pool on any pool in the Pool Browser."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LiquidGlassColors.TextSecondary
                    )
                    if (uiState.selectedPool != null) {
                        LiquidGlassPillButton(onClick = onStartDownload, isProminent = true, tint = LiquidGlassColors.Cyan) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Start Downloading", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        LiquidGlassPillButton(onClick = onOpenPoolsDirectory, isProminent = true, tint = LiquidGlassColors.Purple) {
                            Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Browse Pools Directory", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.pageNumber }) { item ->
                        PoolDownloadRow(item = item, onClick = { item.post?.let(onSelectPost) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PoolDownloadRow(item: PoolDownloadItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 12.dp)
            .clickable(enabled = item.post != null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 30.dp)
                .background(LiquidGlassColors.Purple.copy(alpha = 0.72f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("#${item.pageNumber}", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }

        AsyncImage(
            model = item.post?.resolvedPreviewUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A111E))
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.targetFilename,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    append("P.${item.pageNumber}/${item.totalPages} • #${item.postId}")
                    item.post?.let { append(" • ${it.formattedFileSize}") }
                },
                fontSize = 10.sp,
                color = LiquidGlassColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        BatchStatusPill(item.status)
    }
}

@Composable
fun BatchStatusPill(status: BatchDownloadItemStatus) {
    when (status) {
        BatchDownloadItemStatus.Queued -> {
            Text(
                "Queued",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = LiquidGlassColors.TextSecondary,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        BatchDownloadItemStatus.Downloading -> {
            Row(
                modifier = Modifier
                    .background(LiquidGlassColors.Cyan.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.5.dp, color = LiquidGlassColors.Cyan)
                Text("Saving", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = LiquidGlassColors.Cyan)
            }
        }
        is BatchDownloadItemStatus.Saved -> {
            Row(
                modifier = Modifier
                    .background(LiquidGlassColors.Green.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LiquidGlassColors.Green, modifier = Modifier.size(11.dp))
                Text("Saved", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = LiquidGlassColors.Green)
            }
        }
        is BatchDownloadItemStatus.SkippedExists -> {
            Text(
                "Skipped",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = LiquidGlassColors.Orange,
                modifier = Modifier
                    .background(LiquidGlassColors.Orange.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        is BatchDownloadItemStatus.Failed -> {
            Row(
                modifier = Modifier
                    .background(LiquidGlassColors.Red.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = LiquidGlassColors.Red, modifier = Modifier.size(11.dp))
                Text("Failed", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = LiquidGlassColors.Red)
            }
        }
    }
}
