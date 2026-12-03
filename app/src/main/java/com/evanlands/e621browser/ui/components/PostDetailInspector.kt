package com.evanlands.e621browser.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.SaveAs
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.TagCategory
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.theme.LiquidGlassCanvasBackground
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PostDetailInspector(
    post: E621Post,
    settings: AppSettingsState,
    foldableState: FoldableWindowState,
    loadedPools: Map<Int, E621Pool>,
    isFavoriting: Boolean,
    isDownloading: Boolean,
    showMediaPreview: Boolean,
    isCoverScreenDetail: Boolean,
    onBack: (() -> Unit)? = null,
    onPrevPost: (() -> Unit)? = null,
    onNextPost: (() -> Unit)? = null,
    onRequestPoolInfo: (Int) -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickSave: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onOpenFullscreen: (E621Post) -> Unit,
    onLoadPostById: (Int) -> Unit,
    onSearchTag: (String) -> Unit,
    onAppendTag: (String, Boolean) -> Unit,
    onToggleFollowTag: (String) -> Unit,
    onToggleSavedSearch: (String) -> Unit,
    onToggleBlacklistTag: (String) -> Unit = {},
    onOpenPool: (Int) -> Unit,
    onToggleFollowPoolById: (Int) -> Unit,
    onDownloadPoolById: (Int) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var useOriginalResolution by remember(post.id, settings.useSampleForViewing) {
        mutableStateOf(!settings.useSampleForViewing)
    }
    var selectedTagAction by remember { mutableStateOf<Pair<String, TagCategory>?>(null) }

    LaunchedEffect(post.id, post.pools) {
        for (poolId in post.pools) {
            onRequestPoolInfo(poolId)
        }
    }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val postWebUrl = "https://${settings.host.rawValue}/posts/${post.id}"

    Box(modifier = modifier.fillMaxSize()) {
        LiquidGlassCanvasBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            if (isCoverScreenDetail && onBack != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Post #${post.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (onPrevPost != null) {
                        IconButton(onClick = onPrevPost) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous Post")
                        }
                    }
                    if (onNextPost != null) {
                        IconButton(onClick = onNextPost) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next Post")
                        }
                    }
                }
            }

            if (foldableState.isTabletop && showMediaPreview && foldableState.hingeTopDp > 120.dp) {
                val topHeight = (foldableState.hingeTopDp - if (isCoverScreenDetail) 56.dp else 0.dp).coerceAtLeast(180.dp)
                PostMediaViewer(
                    post = post,
                    useOriginalResolution = useOriginalResolution,
                    onToggleOriginalResolution = { useOriginalResolution = !useOriginalResolution },
                    muteVideosByDefault = settings.muteVideosByDefault,
                    userAgent = settings.userAgent,
                    onToggleFullscreen = { onOpenFullscreen(post) },
                    onOpenInBrowser = { uriHandler.openUri(postWebUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topHeight)
                )
                if (foldableState.hingeHeightDp > 0.dp) {
                    Spacer(Modifier.height(foldableState.hingeHeightDp))
                }
                InspectorMetadataBody(
                    post = post,
                    settings = settings,
                    isCompact = foldableState.isCompact,
                    loadedPools = loadedPools,
                    isFavoriting = isFavoriting,
                    isDownloading = isDownloading,
                    postWebUrl = postWebUrl,
                    onToggleFavorite = onToggleFavorite,
                    onQuickSave = onQuickSave,
                    onSaveAs = onSaveAs,
                    onLoadPostById = onLoadPostById,
                    onSearchTag = onSearchTag,
                    onTagTapped = { tag, cat -> selectedTagAction = tag to cat },
                    onToggleFollowTag = onToggleFollowTag,
                    onOpenPool = onOpenPool,
                    onToggleFollowPoolById = onToggleFollowPoolById,
                    onDownloadPoolById = onDownloadPoolById,
                    onCopyText = { txt, msg ->
                        clipboard.setText(AnnotatedString(txt))
                        onShowToast(msg)
                    },
                    onOpenUrl = { uriHandler.openUri(it) },
                    onShareUrl = { url ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, url)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share e621 Post"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (showMediaPreview) {
                Column(modifier = Modifier.fillMaxSize()) {
                    PostMediaViewer(
                        post = post,
                        useOriginalResolution = useOriginalResolution,
                        onToggleOriginalResolution = { useOriginalResolution = !useOriginalResolution },
                        muteVideosByDefault = settings.muteVideosByDefault,
                        userAgent = settings.userAgent,
                        onToggleFullscreen = { onOpenFullscreen(post) },
                        onOpenInBrowser = { uriHandler.openUri(postWebUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (isCoverScreenDetail) 0.44f else 0.48f)
                    )
                    InspectorMetadataBody(
                        post = post,
                        settings = settings,
                        isCompact = foldableState.isCompact,
                        loadedPools = loadedPools,
                        isFavoriting = isFavoriting,
                        isDownloading = isDownloading,
                        postWebUrl = postWebUrl,
                        onToggleFavorite = onToggleFavorite,
                        onQuickSave = onQuickSave,
                        onSaveAs = onSaveAs,
                        onLoadPostById = onLoadPostById,
                        onSearchTag = onSearchTag,
                        onTagTapped = { tag, cat -> selectedTagAction = tag to cat },
                        onToggleFollowTag = onToggleFollowTag,
                        onOpenPool = onOpenPool,
                        onToggleFollowPoolById = onToggleFollowPoolById,
                        onDownloadPoolById = onDownloadPoolById,
                        onCopyText = { txt, msg ->
                            clipboard.setText(AnnotatedString(txt))
                            onShowToast(msg)
                        },
                        onOpenUrl = { uriHandler.openUri(it) },
                        onShareUrl = { url ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share e621 Post"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (isCoverScreenDetail) 0.56f else 0.52f)
                    )
                }
            } else {
                InspectorMetadataBody(
                    post = post,
                    settings = settings,
                    isCompact = foldableState.isCompact,
                    loadedPools = loadedPools,
                    isFavoriting = isFavoriting,
                    isDownloading = isDownloading,
                    postWebUrl = postWebUrl,
                    onToggleFavorite = onToggleFavorite,
                    onQuickSave = onQuickSave,
                    onSaveAs = onSaveAs,
                    onLoadPostById = onLoadPostById,
                    onSearchTag = onSearchTag,
                    onTagTapped = { tag, cat -> selectedTagAction = tag to cat },
                    onToggleFollowTag = onToggleFollowTag,
                    onOpenPool = onOpenPool,
                    onToggleFollowPoolById = onToggleFollowPoolById,
                    onDownloadPoolById = onDownloadPoolById,
                    onCopyText = { txt, msg ->
                        clipboard.setText(AnnotatedString(txt))
                        onShowToast(msg)
                    },
                    onOpenUrl = { uriHandler.openUri(it) },
                    onShareUrl = { url ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, url)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share e621 Post"))
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    selectedTagAction?.let { (tag, category) ->
        val isFollowing = settings.followedTags.any { it.query.equals(tag, ignoreCase = true) }
        val isSaved = settings.savedSearches.contains(tag)
        val isBlacklisted = settings.blacklistedTags.any { it.equals(tag, ignoreCase = true) }
        ModalBottomSheet(
            onDismissRequest = { selectedTagAction = null },
            containerColor = LiquidGlassColors.PanelElevated,
            contentColor = LiquidGlassColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(category.color, CircleShape)
                    )
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = category.color
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                TagActionItem(Icons.Filled.Search, "Search \"$tag\"", LiquidGlassColors.Cyan) {
                    selectedTagAction = null
                    onSearchTag(tag)
                }
                TagActionItem(Icons.Filled.AddCircleOutline, "Add +$tag to Current Search", LiquidGlassColors.Green) {
                    selectedTagAction = null
                    onAppendTag(tag, false)
                }
                TagActionItem(Icons.Filled.RemoveCircleOutline, "Exclude -$tag from Search", LiquidGlassColors.Orange) {
                    selectedTagAction = null
                    onAppendTag(tag, true)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                TagActionItem(
                    if (isFollowing) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                    if (isFollowing) "Unfollow Tag Upload History" else "Follow Tag Upload History",
                    LiquidGlassColors.Pink
                ) {
                    selectedTagAction = null
                    onToggleFollowTag(tag)
                }
                TagActionItem(
                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    if (isSaved) "Remove from Saved Searches" else "Save Tag to Sidebar",
                    LiquidGlassColors.Orange
                ) {
                    selectedTagAction = null
                    onToggleSavedSearch(tag)
                }
                TagActionItem(
                    Icons.Filled.Block,
                    if (isBlacklisted) "Remove \"$tag\" from Blacklist" else "Add \"$tag\" to Blacklist",
                    LiquidGlassColors.Red
                ) {
                    selectedTagAction = null
                    onToggleBlacklistTag(tag)
                }
                TagActionItem(Icons.Filled.ContentCopy, "Copy Tag Name") {
                    selectedTagAction = null
                    clipboard.setText(AnnotatedString(tag))
                    onShowToast("Copied \"$tag\"")
                }
            }
        }
    }
}

@Composable
private fun TagActionItem(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InspectorMetadataBody(
    post: E621Post,
    settings: AppSettingsState,
    isCompact: Boolean,
    loadedPools: Map<Int, E621Pool>,
    isFavoriting: Boolean,
    isDownloading: Boolean,
    postWebUrl: String,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickSave: (E621Post) -> Unit,
    onSaveAs: (E621Post) -> Unit,
    onLoadPostById: (Int) -> Unit,
    onSearchTag: (String) -> Unit,
    onTagTapped: (String, TagCategory) -> Unit,
    onToggleFollowTag: (String) -> Unit,
    onOpenPool: (Int) -> Unit,
    onToggleFollowPoolById: (Int) -> Unit,
    onDownloadPoolById: (Int) -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Action Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Post #${post.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "by ${post.artistSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiquidGlassColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val cleanArtist = post.tags.artist.firstOrNull {
                            it != "conditional_dnp" && it != "sound_warning"
                        }
                        if (cleanArtist != null) {
                            val followingArtist = settings.followedTags.any {
                                it.query.equals(cleanArtist, ignoreCase = true)
                            }
                            Row(
                                modifier = Modifier
                                    .liquidGlassCapsule(
                                        isActive = followingArtist,
                                        tint = if (followingArtist) LiquidGlassColors.Pink else LiquidGlassColors.Cyan
                                    )
                                    .clickable { onToggleFollowTag(cleanArtist) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (followingArtist) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = if (followingArtist) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (followingArtist) "Following" else "Follow Artist",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (followingArtist) LiquidGlassColors.Pink else LiquidGlassColors.Cyan
                                )
                            }
                        }
                    }
                }

                LiquidGlassPillButton(
                    onClick = { onToggleFavorite(post) },
                    enabled = !isFavoriting,
                    isProminent = true,
                    tint = if (post.isFavorited) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (post.isFavorited) "Favorited" else "Favorite",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPillButton(
                    onClick = { onQuickSave(post) },
                    enabled = !isDownloading,
                    tint = LiquidGlassColors.AccentBlue,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Quick Save", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                LiquidGlassPillButton(
                    onClick = { onSaveAs(post) },
                    enabled = !isDownloading,
                    tint = LiquidGlassColors.TextSecondary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.SaveAs, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Save As…", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(Modifier.weight(1f))

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More actions")
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open Post on ${settings.host.rawValue}") },
                            leadingIcon = { Icon(Icons.Filled.OpenInBrowser, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenUrl(postWebUrl)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Post Link") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onCopyText(postWebUrl, "Copied post URL to clipboard")
                            }
                        )
                        post.resolvedFileUrl?.let { fileUrl ->
                            DropdownMenuItem(
                                text = { Text("Copy Direct Media URL") },
                                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onCopyText(fileUrl, "Copied direct media URL")
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Share Post Link") },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                onShareUrl(postWebUrl)
                            }
                        )
                    }
                }
            }
        }

        // Metadata Grid (2x2 on narrow screen, 4-across on wide screen)
        if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge("Rating", post.ratingDisplay, post.ratingColor, Modifier.weight(1f))
                    StatBadge(
                        "Score",
                        "${post.score.total} (↑${post.score.up} ↓${kotlin.math.abs(post.score.down)})",
                        if (post.score.total >= 0) LiquidGlassColors.Green else LiquidGlassColors.Red,
                        Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge("Favorites", post.favCount.toString(), LiquidGlassColors.Pink, Modifier.weight(1f))
                    StatBadge(
                        "File",
                        "${post.dimensionsText} • ${post.fileExtension.uppercase()} (${post.formattedFileSize})",
                        LiquidGlassColors.Cyan,
                        Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBadge("Rating", post.ratingDisplay, post.ratingColor, Modifier.weight(1f))
                StatBadge(
                    "Score",
                    "${post.score.total} (↑${post.score.up} ↓${kotlin.math.abs(post.score.down)})",
                    if (post.score.total >= 0) LiquidGlassColors.Green else LiquidGlassColors.Red,
                    Modifier.weight(1f)
                )
                StatBadge("Favorites", post.favCount.toString(), LiquidGlassColors.Pink, Modifier.weight(1f))
                StatBadge(
                    "File",
                    "${post.dimensionsText} • ${post.fileExtension.uppercase()} (${post.formattedFileSize})",
                    LiquidGlassColors.Cyan,
                    Modifier.weight(1f)
                )
            }
        }

        // Relationships & Pools
        if (post.relationships.parentId != null || post.relationships.children.isNotEmpty() || post.pools.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 14.dp, tint = LiquidGlassColors.Purple, tintOpacity = 0.05f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                post.relationships.parentId?.let { parentId ->
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Parent Post:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "#$parentId",
                            fontSize = 12.sp,
                            color = LiquidGlassColors.Cyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onLoadPostById(parentId) }
                        )
                        Text(
                            text = "Search Family",
                            fontSize = 11.sp,
                            color = LiquidGlassColors.Orange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .liquidGlassCapsule(tint = LiquidGlassColors.Orange)
                                .clickable { onSearchTag("parent:$parentId") }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (post.relationships.children.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.SubdirectoryArrowRight,
                            contentDescription = null,
                            tint = LiquidGlassColors.AccentBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text("Child Posts:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        post.relationships.children.take(5).forEach { childId ->
                            Text(
                                text = "#$childId",
                                fontSize = 12.sp,
                                color = LiquidGlassColors.Cyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onLoadPostById(childId) }
                            )
                        }
                    }
                }

                for (poolId in post.pools) {
                    val pool = loadedPools[poolId]
                    val isFollowingPool = settings.followedPools.any { it.poolId == poolId }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { onOpenPool(poolId) }
                        ) {
                            Icon(
                                Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = LiquidGlassColors.Purple,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (pool != null) {
                                    "Pool: ${pool.formattedName} (${pool.postCount} pages)"
                                } else {
                                    "Open Pool #$poolId"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LiquidGlassColors.Cyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPillButton(
                                onClick = { onToggleFollowPoolById(poolId) },
                                tint = if (isFollowingPool) LiquidGlassColors.Pink else LiquidGlassColors.Purple,
                                isProminent = isFollowingPool,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFollowingPool) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    if (isFollowingPool) "Following" else "Follow Pool",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            LiquidGlassPillButton(
                                onClick = { onDownloadPoolById(poolId) },
                                tint = LiquidGlassColors.Cyan,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.FormatListNumbered,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text("Download Pool", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Categorized Tags Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassPanel(cornerRadius = 14.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            for ((category, tags) in post.tags.categorizedList) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(category.color, CircleShape)
                        )
                        Text(
                            text = "${category.displayName} (${tags.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LiquidGlassColors.TextSecondary
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (tag in tags) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = category.color,
                                modifier = Modifier
                                    .liquidGlassCapsule(isActive = false, tint = category.color)
                                    .clickable { onTagTapped(tag, category) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Description
        if (post.description.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 14.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Description",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LiquidGlassColors.TextSecondary
                )
                SelectionContainer {
                    Text(
                        text = post.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = LiquidGlassColors.TextPrimary
                    )
                }
            }
        }

        // Sources
        if (post.sources.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 14.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Sources",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LiquidGlassColors.TextSecondary
                )
                for (src in post.sources) {
                    val isUrl = runCatching { Uri.parse(src).scheme != null }.getOrDefault(false)
                    if (isUrl) {
                        Text(
                            text = src,
                            fontSize = 12.sp,
                            color = LiquidGlassColors.Cyan,
                            maxLines = 1,
                            overflow = TextOverflow.MiddleEllipsis,
                            modifier = Modifier.clickable { onOpenUrl(src) }
                        )
                    } else {
                        SelectionContainer {
                            Text(
                                text = src,
                                fontSize = 12.sp,
                                color = LiquidGlassColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .liquidGlassPanel(cornerRadius = 10.dp, tint = color, tintOpacity = 0.06f)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = LiquidGlassColors.TextSecondary
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
