package com.evanlands.e621browser.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evanlands.e621browser.BuildConfig
import com.evanlands.e621browser.data.update.AppReleaseInfo
import com.evanlands.e621browser.ui.theme.LiquidGlassCanvasBackground
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.UpdateUiState

@Composable
fun AppUpdateDialog(
    release: AppReleaseInfo,
    state: UpdateUiState,
    onDownloadAndInstall: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onSkipVersion: () -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val isDownloaded = state.downloadedApkFile?.exists() == true &&
        state.downloadedApkFile.name == release.apkFileName

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .liquidGlassPanel(cornerRadius = 22.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.06f)
        ) {
            LiquidGlassCanvasBackground()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = LiquidGlassColors.Cyan,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "App Update Available",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "v${BuildConfig.VERSION_NAME} → v${release.versionName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LiquidGlassColors.Cyan
                        )
                    }
                    Row(
                        modifier = Modifier
                            .liquidGlassCapsule(isActive = true, tint = LiquidGlassColors.Purple)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            release.formattedApkSize,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    "${release.apkFileName} (${release.tagName})",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = LiquidGlassColors.TextSecondary
                )

                // Release Notes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 70.dp, max = 210.dp)
                        .liquidGlassPanel(cornerRadius = 14.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "What's New",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = LiquidGlassColors.TextSecondary
                    )
                    Text(
                        release.releaseNotes,
                        fontSize = 12.sp,
                        color = LiquidGlassColors.TextPrimary
                    )
                }

                if (state.isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.downloadProgress },
                            color = LiquidGlassColors.Cyan,
                            trackColor = LiquidGlassColors.PanelElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                        )
                        val downloadedMb = String.format("%.1f", state.downloadedBytes / (1024.0 * 1024.0))
                        val totalMb = if (state.totalBytes > 0L) {
                            String.format("%.1f", state.totalBytes / (1024.0 * 1024.0))
                        } else "?"
                        Text(
                            "Downloading APK: ${(state.downloadProgress * 100).toInt()}% ($downloadedMb / $totalMb MB)",
                            fontSize = 11.sp,
                            color = LiquidGlassColors.TextSecondary
                        )
                    }
                }

                if (state.needsUnknownSourcesPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 12.dp, tint = LiquidGlassColors.Orange, tintOpacity = 0.14f)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = LiquidGlassColors.Orange, modifier = Modifier.size(18.dp))
                            Text(
                                "Allow \"Install unknown apps\" for e621 Browser to install the update APK.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LiquidGlassColors.Orange
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPillButton(
                                onClick = onOpenUnknownSourcesSettings,
                                isProminent = true,
                                tint = LiquidGlassColors.Orange
                            ) {
                                Text("Open Permission Settings", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            LiquidGlassPillButton(
                                onClick = onRetryInstall,
                                tint = LiquidGlassColors.Cyan
                            ) {
                                Text("Install Now", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                state.errorMessage?.let { err ->
                    Text(err, fontSize = 12.sp, color = LiquidGlassColors.Red)
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isDownloading) {
                        LiquidGlassPillButton(
                            onClick = onCancelDownload,
                            tint = LiquidGlassColors.Red
                        ) {
                            Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        LiquidGlassPillButton(
                            onClick = if (isDownloaded) onRetryInstall else onDownloadAndInstall,
                            isProminent = true,
                            tint = LiquidGlassColors.Cyan
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text(
                                if (isDownloaded) "Install Update" else "Download & Install",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (release.htmlUrl.isNotBlank() && !state.isDownloading) {
                        LiquidGlassPillButton(
                            onClick = { uriHandler.openUri(release.htmlUrl) },
                            tint = LiquidGlassColors.Purple,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = "View on GitHub", modifier = Modifier.size(14.dp))
                        }
                    }

                    if (!state.isDownloading) {
                        Text(
                            "Skip",
                            fontSize = 12.sp,
                            color = LiquidGlassColors.TextSecondary,
                            modifier = Modifier
                                .clickable(onClick = onSkipVersion)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        Text(
                            "Later",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LiquidGlassColors.Cyan,
                            modifier = Modifier
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
