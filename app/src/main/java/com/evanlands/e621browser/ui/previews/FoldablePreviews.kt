package com.evanlands.e621browser.ui.previews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PostFile
import com.evanlands.e621browser.data.model.PostScore
import com.evanlands.e621browser.data.model.PostTags
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.components.PostDetailInspector
import com.evanlands.e621browser.ui.foldable.FoldPosture
import com.evanlands.e621browser.ui.foldable.FoldableWindowState
import com.evanlands.e621browser.ui.foldable.WindowWidthClass
import com.evanlands.e621browser.ui.screens.BrowseScreen
import com.evanlands.e621browser.ui.theme.E621BrowserTheme
import com.evanlands.e621browser.ui.theme.LiquidGlassCanvasBackground
import com.evanlands.e621browser.viewmodel.BrowserUiState

private val samplePosts = listOf(
    E621Post(
        id = 4829104,
        file = PostFile(width = 1600, height = 1200, ext = "png", size = 1420000, md5 = "9e107d9d372bb6826bd81d3542a419d6"),
        score = PostScore(up = 250, down = 5, total = 245),
        tags = PostTags(
            artist = listOf("example_artist"),
            character = listOf("fox_mccloud"),
            species = listOf("canine", "fox"),
            general = listOf("solo", "portrait", "smile")
        ),
        rating = "s",
        favCount = 312,
        isFavorited = true,
        description = "Sample post preview for Z Fold 8 layout verification."
    ),
    E621Post(
        id = 4829105,
        file = PostFile(width = 1920, height = 1080, ext = "mp4", size = 3200000, md5 = "a1b2c3d4e5f60102030405060708090a"),
        score = PostScore(up = 120, down = 2, total = 118),
        tags = PostTags(artist = listOf("another_artist"), general = listOf("animated")),
        rating = "s",
        favCount = 95
    )
)

@Preview(name = "Z Fold 8 Cover Screen", widthDp = 360, heightDp = 860, showBackground = true)
@Composable
fun ZFoldCoverPreview() {
    val foldable = FoldableWindowState(
        widthClass = WindowWidthClass.COMPACT,
        posture = FoldPosture.NORMAL_COMPACT,
        windowWidthDp = 360.dp,
        windowHeightDp = 860.dp
    )
    E621BrowserTheme {
        Box(Modifier.fillMaxSize()) {
            LiquidGlassCanvasBackground()
            BrowseScreen(
                uiState = BrowserUiState(posts = samplePosts, selectedPost = samplePosts.first()),
                settings = AppSettingsState(),
                foldableState = foldable,
                isDualPaneActive = false,
                onSearchTextChange = {},
                onPerformSearch = {},
                onApplyAutocomplete = {},
                onSelectRating = {},
                onSelectSort = {},
                onSelectLayoutMode = {},
                onCycleGridDensity = {},
                onToggleFollowTag = {},
                onToggleSavedSearch = {},
                onSendToMassDownloader = {},
                onSelectPost = {},
                onQuickLook = {},
                onToggleFavorite = {},
                onQuickDownload = {},
                onSaveAs = {},
                onNextPage = {},
                onPreviousPage = {},
                onOpenSettings = {},
                onDismissError = {},
                onShowToast = {}
            )
        }
    }
}

@Preview(name = "Z Fold 8 Unfolded Dual-Pane", widthDp = 760, heightDp = 840, showBackground = true)
@Composable
fun ZFoldUnfoldedPreview() {
    val foldable = FoldableWindowState(
        widthClass = WindowWidthClass.MEDIUM,
        posture = FoldPosture.BOOK_MODE,
        windowWidthDp = 760.dp,
        windowHeightDp = 840.dp,
        isDualPaneCapable = true
    )
    E621BrowserTheme {
        Box(Modifier.fillMaxSize()) {
            LiquidGlassCanvasBackground()
            Row(Modifier.fillMaxSize()) {
                BrowseScreen(
                    uiState = BrowserUiState(posts = samplePosts, selectedPost = samplePosts.first()),
                    settings = AppSettingsState(),
                    foldableState = foldable,
                    isDualPaneActive = true,
                    onSearchTextChange = {},
                    onPerformSearch = {},
                    onApplyAutocomplete = {},
                    onSelectRating = {},
                    onSelectSort = {},
                    onSelectLayoutMode = {},
                    onCycleGridDensity = {},
                    onToggleFollowTag = {},
                    onToggleSavedSearch = {},
                    onSendToMassDownloader = {},
                    onSelectPost = {},
                    onQuickLook = {},
                    onToggleFavorite = {},
                    onQuickDownload = {},
                    onSaveAs = {},
                    onNextPage = {},
                    onPreviousPage = {},
                    onOpenSettings = {},
                    onDismissError = {},
                    onShowToast = {},
                    modifier = Modifier.weight(0.54f).fillMaxHeight()
                )
                PostDetailInspector(
                    post = samplePosts.first(),
                    settings = AppSettingsState(),
                    foldableState = foldable,
                    loadedPools = emptyMap(),
                    isFavoriting = false,
                    isDownloading = false,
                    showMediaPreview = true,
                    isCoverScreenDetail = false,
                    onRequestPoolInfo = {},
                    onToggleFavorite = {},
                    onQuickSave = {},
                    onSaveAs = {},
                    onOpenFullscreen = {},
                    onLoadPostById = {},
                    onSearchTag = {},
                    onAppendTag = { _, _ -> },
                    onToggleFollowTag = {},
                    onToggleSavedSearch = {},
                    onOpenPool = {},
                    onToggleFollowPoolById = {},
                    onDownloadPoolById = {},
                    onShowToast = {},
                    modifier = Modifier.weight(0.46f).fillMaxHeight()
                )
            }
        }
    }
}
