package com.evanlands.e621browser.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil3.compose.SubcomposeAsyncImage
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule

@Composable
fun PostMediaViewer(
    post: E621Post,
    useOriginalResolution: Boolean,
    onToggleOriginalResolution: () -> Unit,
    muteVideosByDefault: Boolean,
    userAgent: String,
    isFullscreen: Boolean = false,
    isActivePage: Boolean = true,
    showFullscreenButton: Boolean = true,
    showControlsOverlay: Boolean = true,
    onZoomChanged: ((Boolean) -> Unit)? = null,
    onSingleTap: (() -> Unit)? = null,
    onToggleFullscreen: (() -> Unit)? = null,
    onOpenInBrowser: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var zoomScale by remember(post.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(post.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(post.id, isActivePage) {
        if (!isActivePage) {
            zoomScale = 1f
            panOffset = Offset.Zero
        }
    }

    LaunchedEffect(zoomScale) {
        onZoomChanged?.invoke(zoomScale > 1.02f)
    }

    val activeImageUrl = if (useOriginalResolution) {
        post.resolvedFileUrl ?: post.resolvedSampleUrl
    } else {
        post.resolvedSampleUrl ?: post.resolvedFileUrl
    }

    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        when {
            post.isVideo -> {
                if (isActivePage) {
                    val videoUrl = if (useOriginalResolution) {
                        post.resolvedFileUrl ?: post.mp4VideoUrl
                    } else {
                        post.mp4VideoUrl ?: post.resolvedFileUrl
                    }
                    if (videoUrl != null) {
                        E621VideoPlayer(
                            videoUrl = videoUrl,
                            userAgent = userAgent,
                            mutedByDefault = muteVideosByDefault,
                            isFullscreen = isFullscreen,
                            showFullscreenButton = showFullscreenButton,
                            showControlsOverlay = showControlsOverlay,
                            onToggleFullscreen = onToggleFullscreen,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Video Unavailable", color = LiquidGlassColors.TextSecondary)
                    }
                } else {
                    val posterUrl = post.resolvedSampleUrl ?: post.resolvedPreviewUrl
                    SubcomposeAsyncImage(
                        model = posterUrl,
                        contentDescription = "Video preview #${post.id}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            post.isAnimatedGif -> {
                val gifUrl = post.resolvedFileUrl ?: post.resolvedPreviewUrl
                SubcomposeAsyncImage(
                    model = gifUrl,
                    contentDescription = "Animated GIF #${post.id}",
                    contentScale = ContentScale.Fit,
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LiquidGlassColors.Cyan)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(enabled = (onSingleTap ?: onToggleFullscreen) != null) {
                            (onSingleTap ?: onToggleFullscreen)?.invoke()
                        }
                )
            }

            post.isFlash -> {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = LiquidGlassColors.TextSecondary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text("Adobe Flash (.swf) Post", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Download the file or open in browser to view with Ruffle on e621.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LiquidGlassColors.TextSecondary
                    )
                    if (onOpenInBrowser != null) {
                        LiquidGlassPillButton(
                            onClick = onOpenInBrowser,
                            isProminent = true,
                            tint = LiquidGlassColors.Cyan
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Open Post #${post.id} on Web", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            else -> {
                val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
                    val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                    zoomScale = nextScale
                    panOffset = if (nextScale > 1.02f) panOffset + offsetChange else Offset.Zero
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(
                            state = transformState,
                            canPan = { zoomScale > 1.02f }
                        )
                        .pointerInput(post.id, onSingleTap, onToggleFullscreen) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.05f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.4f
                                    }
                                },
                                onTap = {
                                    (onSingleTap ?: onToggleFullscreen)?.invoke()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = activeImageUrl,
                        contentDescription = "Post #${post.id}",
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = LiquidGlassColors.Cyan)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            )
                    )
                }

                // Floating Zoom + Sample/Original Capsule
                AnimatedVisibility(
                    visible = showControlsOverlay,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Row(
                        modifier = Modifier
                            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                            .padding(bottom = 12.dp)
                            .liquidGlassCapsule(isActive = false)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                zoomScale = maxOf(1f, zoomScale - 0.5f)
                                if (zoomScale <= 1.01f) panOffset = Offset.Zero
                            },
                            enabled = zoomScale > 1f,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(16.dp))
                        }

                        Text(
                            text = "${(zoomScale * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        IconButton(
                            onClick = { zoomScale = minOf(4f, zoomScale + 0.5f) },
                            enabled = zoomScale < 4f,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(16.dp))
                        }

                        if (zoomScale > 1.05f) {
                            Text(
                                text = "Reset",
                                fontSize = 11.sp,
                                color = LiquidGlassColors.Cyan,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    }
                                    .padding(horizontal = 4.dp)
                            )
                        }

                        Spacer(Modifier.width(4.dp))

                        LiquidGlassPillButton(
                            onClick = onToggleOriginalResolution,
                            isProminent = useOriginalResolution,
                            tint = LiquidGlassColors.Purple,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (useOriginalResolution) Icons.Filled.AutoAwesome else Icons.Filled.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (useOriginalResolution) "Original" else "Sample",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Top-right fullscreen toggle for GIFs or static images when provided
        if (!post.isVideo && !post.isFlash && showFullscreenButton && onToggleFullscreen != null) {
            LiquidGlassPillButton(
                onClick = onToggleFullscreen,
                tint = LiquidGlassColors.Cyan,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun E621VideoPlayer(
    videoUrl: String,
    userAgent: String,
    mutedByDefault: Boolean,
    isFullscreen: Boolean,
    showFullscreenButton: Boolean = true,
    showControlsOverlay: Boolean = true,
    onToggleFullscreen: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isMuted by remember(videoUrl, mutedByDefault) { mutableStateOf(mutedByDefault) }

    val exoPlayer = remember(videoUrl, userAgent) {
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
                volume = if (mutedByDefault) 0f else 1f
                setMediaItem(MediaItem.fromUri(videoUrl))
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = showControlsOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Row(
                modifier = Modifier
                    .padding(top = if (isFullscreen) 78.dp else 10.dp, end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPillButton(
                    onClick = { isMuted = !isMuted },
                    isProminent = !isMuted,
                    tint = LiquidGlassColors.Cyan,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Muted" else "Unmuted",
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isMuted) "Muted" else "Sound On",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showFullscreenButton && onToggleFullscreen != null) {
                    LiquidGlassPillButton(
                        onClick = onToggleFullscreen,
                        tint = LiquidGlassColors.Cyan,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
