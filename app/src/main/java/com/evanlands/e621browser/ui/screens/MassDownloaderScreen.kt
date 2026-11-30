package com.evanlands.e621browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PostRatingFilter
import com.evanlands.e621browser.data.model.PostSortOrder
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.AutocompleteDropdownCard
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.MassDownloaderUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MassDownloaderScreen(
    uiState: MassDownloaderUiState,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    browseSearchText: String,
    onTagQueryChange: (String) -> Unit,
    onApplyAutocomplete: (AutocompleteTag) -> Unit,
    onUseCurrentBrowseSearch: () -> Unit,
    onSelectRating: (PostRatingFilter) -> Unit,
    onSelectSort: (PostSortOrder) -> Unit,
    onSelectMaxFiles: (Int) -> Unit,
    onSetStartPage: (Int) -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenDownloaderSettings: () -> Unit,
    onSelectPost: (E621Post) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRatingMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showMaxMenu by remember { mutableStateOf(false) }

    val maxOptions = listOf(
        25 to "25 files",
        50 to "50 files",
        100 to "100 files",
        200 to "200 files",
        320 to "320 (1 page)",
        500 to "500 files",
        1000 to "1,000 files",
        0 to "No Limit"
    )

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
                    .liquidGlassPanel(cornerRadius = 16.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Mass Tag Downloader", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (browseSearchText.trim().isNotEmpty()) {
                        LiquidGlassPillButton(
                            onClick = onUseCurrentBrowseSearch,
                            tint = LiquidGlassColors.Cyan,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text("Use Browse Search", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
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
                            .liquidGlassCapsule(isActive = uiState.tagQuery.isNotEmpty(), tint = LiquidGlassColors.Cyan)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Tag, contentDescription = null, tint = LiquidGlassColors.Cyan, modifier = Modifier.size(16.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.tagQuery.isEmpty()) {
                                Text("Enter tags to mass download…", fontSize = 13.sp, color = LiquidGlassColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            BasicTextField(
                                value = uiState.tagQuery,
                                onValueChange = onTagQueryChange,
                                enabled = !uiState.isRunning,
                                singleLine = true,
                                textStyle = TextStyle(color = LiquidGlassColors.TextPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(LiquidGlassColors.Cyan),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { if (!uiState.isRunning) onStartDownload() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.tagQuery.isNotEmpty() && !uiState.isRunning) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(16.dp).clickable { onTagQueryChange("") })
                        }
                    }

                    if (uiState.isRunning) {
                        LiquidGlassPillButton(
                            onClick = onCancelDownload,
                            isProminent = true,
                            tint = LiquidGlassColors.Red,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop", modifier = Modifier.size(15.dp))
                            if (!foldableState.isCompact) Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LiquidGlassPillButton(
                            onClick = onStartDownload,
                            isProminent = true,
                            tint = LiquidGlassColors.Cyan,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = "Start", modifier = Modifier.size(15.dp))
                            if (!foldableState.isCompact) Text("Start", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Filters & Limits Row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (settings.host == E621Host.E621) {
                        Box {
                            LiquidGlassPillButton(
                                onClick = { if (!uiState.isRunning) showRatingMenu = true },
                                enabled = !uiState.isRunning,
                                tint = LiquidGlassColors.Cyan,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text("Rating: ${uiState.ratingFilter.displayName}", fontSize = 11.sp)
                            }
                            DropdownMenu(expanded = showRatingMenu, onDismissRequest = { showRatingMenu = false }) {
                                for (r in PostRatingFilter.entries) {
                                    DropdownMenuItem(text = { Text(r.displayName) }, onClick = { showRatingMenu = false; onSelectRating(r) })
                                }
                            }
                        }
                    }

                    Box {
                        LiquidGlassPillButton(
                            onClick = { if (!uiState.isRunning) showSortMenu = true },
                            enabled = !uiState.isRunning,
                            tint = LiquidGlassColors.Cyan,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text("Sort: ${uiState.sortOrder.rawValue}", fontSize = 11.sp)
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            for (o in PostSortOrder.browseEntries) {
                                DropdownMenuItem(text = { Text(o.rawValue) }, onClick = { showSortMenu = false; onSelectSort(o) })
                            }
                        }
                    }

                    Box {
                        val maxLabel = maxOptions.firstOrNull { it.first == uiState.maxPostsLimit }?.second ?: "${uiState.maxPostsLimit}"
                        LiquidGlassPillButton(
                            onClick = { if (!uiState.isRunning) showMaxMenu = true },
                            enabled = !uiState.isRunning,
                            tint = LiquidGlassColors.Cyan,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text("Max: $maxLabel", fontSize = 11.sp)
                        }
                        DropdownMenu(expanded = showMaxMenu, onDismissRequest = { showMaxMenu = false }) {
                            for ((v, label) in maxOptions) {
                                DropdownMenuItem(text = { Text(label) }, onClick = { showMaxMenu = false; onSelectMaxFiles(v) })
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .liquidGlassCapsule()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Page:", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
                        Icon(
                            Icons.Filled.Remove,
                            contentDescription = "Decrease start page",
                            modifier = Modifier.size(14.dp).clickable(enabled = !uiState.isRunning && uiState.startPage > 1) {
                                onSetStartPage(uiState.startPage - 1)
                            }
                        )
                        Text("${uiState.startPage}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Increase start page",
                            modifier = Modifier.size(14.dp).clickable(enabled = !uiState.isRunning && uiState.startPage < 750) {
                                onSetStartPage(uiState.startPage + 1)
                            }
                        )
                    }
                }
            }

            if (uiState.autocompleteSuggestions.isNotEmpty()) {
                AutocompleteDropdownCard(
                    suggestions = uiState.autocompleteSuggestions,
                    tint = LiquidGlassColors.Cyan,
                    onSelect = onApplyAutocomplete,
                    modifier = Modifier.padding(top = 92.dp)
                )
            }
        }

        // Settings Summary Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.AccentBlue, tintOpacity = 0.04f)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Folder, contentDescription = null, tint = LiquidGlassColors.Cyan, modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    settings.downloadDirectoryDisplayName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Filename: ${settings.sampleFilenamePreview}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = LiquidGlassColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LiquidGlassPillButton(
                onClick = onOpenDownloaderSettings,
                tint = LiquidGlassColors.Cyan,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(13.dp))
                Text("Settings", fontSize = 11.sp)
            }
        }

        // Progress Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Green, tintOpacity = 0.03f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(uiState.statusHeadline, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("${uiState.downloadedCount} Saved", fontSize = 11.sp, color = LiquidGlassColors.Green, fontWeight = FontWeight.SemiBold)
                Text("${uiState.skippedCount} Skipped", fontSize = 11.sp, color = LiquidGlassColors.Orange, fontWeight = FontWeight.SemiBold)
                if (uiState.failedCount > 0) {
                    Text("${uiState.failedCount} Failed", fontSize = 11.sp, color = LiquidGlassColors.Red, fontWeight = FontWeight.SemiBold)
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

        // Queue List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp)
                        .liquidGlassPanel(cornerRadius = 18.dp)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = LiquidGlassColors.Cyan, modifier = Modifier.size(34.dp))
                    Text("Mass Downloader Ready", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Enter any tag search above (e.g., an artist, character, or fav:${settings.username.ifEmpty { "username" }}) and tap Start.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LiquidGlassColors.TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.post.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 12.dp)
                                .clickable { onSelectPost(item.post) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = item.post.resolvedPreviewUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A111E))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${item.targetFilename} (#${item.post.id})",
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "by ${item.post.artistSummary} • ${item.post.dimensionsText} • ${item.post.formattedFileSize}",
                                    fontSize = 10.sp,
                                    color = LiquidGlassColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BatchStatusPill(item.status)
                            IconButton(onClick = { onSelectPost(item.post) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Info, contentDescription = "Inspect", tint = LiquidGlassColors.Cyan, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
