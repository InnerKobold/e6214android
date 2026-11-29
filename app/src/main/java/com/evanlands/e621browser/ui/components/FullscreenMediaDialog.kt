package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton

@Composable
fun FullscreenMediaDialog(
    post: E621Post,
    settings: AppSettingsState,
    isFavoriting: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: (E621Post) -> Unit,
    onQuickSave: (E621Post) -> Unit
) {
    var useOriginalResolution by remember(post.id, settings.useSampleForViewing) {
        mutableStateOf(!settings.useSampleForViewing)
    }
    val uriHandler = LocalUriHandler.current
    val webUrl = "https://${settings.host.rawValue}/posts/${post.id}"

    Dialog(
        onDismissRequest = onDismiss,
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
            PostMediaViewer(
                post = post,
                useOriginalResolution = useOriginalResolution,
                onToggleOriginalResolution = { useOriginalResolution = !useOriginalResolution },
                muteVideosByDefault = settings.muteVideosByDefault,
                userAgent = settings.userAgent,
                isFullscreen = true,
                onToggleFullscreen = onDismiss,
                onOpenInBrowser = { uriHandler.openUri(webUrl) },
                modifier = Modifier.fillMaxSize()
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 16.dp, vertical = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPillButton(
                    onClick = onDismiss,
                    tint = LiquidGlassColors.Cyan,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                    Text("Close", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                LiquidGlassPillButton(
                    onClick = { onToggleFavorite(post) },
                    enabled = !isFavoriting,
                    isProminent = post.isFavorited,
                    tint = if (post.isFavorited) LiquidGlassColors.Pink else LiquidGlassColors.Cyan,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Text("${post.favCount}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                LiquidGlassPillButton(
                    onClick = { onQuickSave(post) },
                    tint = LiquidGlassColors.AccentBlue,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
