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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.evanlands.e621browser.BuildConfig
import com.evanlands.e621browser.data.model.DataImportMode
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.FilenameFormatPreset
import com.evanlands.e621browser.data.model.FollowedPoolFilenameStyle
import com.evanlands.e621browser.data.model.PostSortOrder
import com.evanlands.e621browser.data.network.E621ApiClient
import com.evanlands.e621browser.data.storage.AppSettingsState
import com.evanlands.e621browser.data.storage.SettingsRepository
import com.evanlands.e621browser.ui.theme.LiquidGlassCanvasBackground
import com.evanlands.e621browser.ui.theme.LiquidGlassColors
import com.evanlands.e621browser.ui.theme.LiquidGlassPillButton
import com.evanlands.e621browser.ui.theme.liquidGlassCapsule
import com.evanlands.e621browser.ui.theme.liquidGlassPanel
import com.evanlands.e621browser.viewmodel.UpdateUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    settings: AppSettingsState,
    settingsRepo: SettingsRepository,
    apiClient: E621ApiClient,
    updateState: UpdateUiState = UpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onOpenAvailableUpdate: () -> Unit = {},
    onOpenBlacklist: () -> Unit = {},
    onPickDownloadFolder: () -> Unit,
    onPickPoolFolder: (Int) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (DataImportMode) -> Unit,
    backupStatus: Pair<Boolean, String>?,
    onSyncMonitorSchedule: () -> Unit,
    onDismiss: () -> Unit
) {
    val tabs = listOf("Account", "Downloader", "Pool Folders", "Backup")
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var isTestingAuth by remember { mutableStateOf(false) }
    var authMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var importMode by remember { mutableStateOf(DataImportMode.MERGE) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .fillMaxSize(0.92f)
                    .liquidGlassPanel(cornerRadius = 20.dp, tint = LiquidGlassColors.Cyan, tintOpacity = 0.04f)
            ) {
                LiquidGlassCanvasBackground()

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        LiquidGlassPillButton(onClick = onDismiss, isProminent = true, tint = LiquidGlassColors.Cyan) {
                            Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    TabRow(
                        selectedTabIndex = settings.selectedSettingsTab.coerceIn(0, 3),
                        containerColor = Color.Transparent,
                        contentColor = LiquidGlassColors.Cyan
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = settings.selectedSettingsTab == index,
                                onClick = { settingsRepo.setSelectedSettingsTab(index) },
                                text = { Text(title, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (settings.selectedSettingsTab) {
                            0 -> AccountAndBrowsingTab(
                                settings = settings,
                                settingsRepo = settingsRepo,
                                isTestingAuth = isTestingAuth,
                                authMessage = authMessage,
                                updateState = updateState,
                                onTestAuth = {
                                    isTestingAuth = true
                                    authMessage = null
                                    scope.launch {
                                        try {
                                            apiClient.verifyCredentials()
                                            authMessage = true to "Authenticated as ${settings.username}!"
                                        } catch (t: Throwable) {
                                            authMessage = false to (t.message ?: "Authentication failed")
                                        } finally {
                                            isTestingAuth = false
                                        }
                                    }
                                },
                                onOpenAccountPage = { uriHandler.openUri("https://e621.net/users/home") },
                                onSyncMonitor = onSyncMonitorSchedule,
                                onCheckForUpdates = onCheckForUpdates,
                                onOpenAvailableUpdate = onOpenAvailableUpdate,
                                onOpenBlacklist = onOpenBlacklist
                            )

                            1 -> DownloaderSettingsTab(
                                settings = settings,
                                settingsRepo = settingsRepo,
                                onPickDownloadFolder = onPickDownloadFolder
                            )

                            2 -> PoolFoldersSettingsTab(
                                settings = settings,
                                settingsRepo = settingsRepo,
                                onPickPoolFolder = onPickPoolFolder
                            )

                            else -> DataBackupSettingsTab(
                                settings = settings,
                                importMode = importMode,
                                onSetImportMode = { importMode = it },
                                onExport = onExportJson,
                                onImport = { onImportJson(importMode) },
                                backupStatus = backupStatus
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountAndBrowsingTab(
    settings: AppSettingsState,
    settingsRepo: SettingsRepository,
    isTestingAuth: Boolean,
    authMessage: Pair<Boolean, String>?,
    updateState: UpdateUiState,
    onTestAuth: () -> Unit,
    onOpenAccountPage: () -> Unit,
    onSyncMonitor: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenAvailableUpdate: () -> Unit,
    onOpenBlacklist: () -> Unit
) {
    var showHostMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showPerPageMenu by remember { mutableStateOf(false) }
    var showIntervalMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("e621 Account & API Authentication", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = settings.username,
            onValueChange = { settingsRepo.setUsername(it) },
            label = { Text("e621 Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = settings.apiKey,
            onValueChange = { settingsRepo.setApiKey(it) },
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassPillButton(
                onClick = onTestAuth,
                enabled = settings.hasCredentials && !isTestingAuth,
                isProminent = true,
                tint = LiquidGlassColors.Cyan
            ) {
                if (isTestingAuth) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Text("Verify", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Get API Key on e621.net ↗",
                fontSize = 12.sp,
                color = LiquidGlassColors.Cyan,
                modifier = Modifier.clickable(onClick = onOpenAccountPage)
            )
        }
        authMessage?.let { (ok, msg) ->
            Text(msg, fontSize = 12.sp, color = if (ok) LiquidGlassColors.Green else LiquidGlassColors.Red)
        }
        Text("User-Agent: ${settings.userAgent}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = LiquidGlassColors.TextSecondary)
        Text("Stored securely with Android Keystore AES-GCM encryption.", fontSize = 11.sp, color = LiquidGlassColors.TextSecondary)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Host & Browsing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

        Box {
            SettingsPickerRow("API Host", settings.host.displayName) { showHostMenu = true }
            DropdownMenu(expanded = showHostMenu, onDismissRequest = { showHostMenu = false }) {
                for (host in E621Host.entries) {
                    DropdownMenuItem(text = { Text(host.displayName) }, onClick = { showHostMenu = false; settingsRepo.setHost(host) })
                }
            }
        }

        Box {
            SettingsPickerRow("Default Sort on Launch", settings.defaultSortOrder.rawValue) { showSortMenu = true }
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                for (order in PostSortOrder.browseEntries) {
                    DropdownMenuItem(text = { Text(order.rawValue) }, onClick = { showSortMenu = false; settingsRepo.setDefaultSortOrder(order) })
                }
            }
        }

        Box {
            SettingsPickerRow("Posts Per Page", "${settings.postsPerPage} posts") { showPerPageMenu = true }
            DropdownMenu(expanded = showPerPageMenu, onDismissRequest = { showPerPageMenu = false }) {
                for (count in listOf(40, 75, 120, 200)) {
                    DropdownMenuItem(text = { Text("$count posts") }, onClick = { showPerPageMenu = false; settingsRepo.setPostsPerPage(count) })
                }
            }
        }

        SettingsSwitchRow("Default to Sample Resolution in Viewer", settings.useSampleForViewing) {
            settingsRepo.setUseSampleForViewing(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Tag Blacklist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        SettingsSwitchRow("Hide posts matching blacklisted tags", settings.blacklistEnabled) {
            settingsRepo.setBlacklistEnabled(it)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${settings.blacklistedTags.size} rule${if (settings.blacklistedTags.size == 1) "" else "s"} configured",
                fontSize = 12.sp,
                color = LiquidGlassColors.TextSecondary,
                modifier = Modifier.weight(1f)
            )
            LiquidGlassPillButton(onClick = onOpenBlacklist, isProminent = true, tint = LiquidGlassColors.Red) {
                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                Text("Manage Blacklist…", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Video & Media Playback", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        SettingsSwitchRow("Mute videos by default", settings.muteVideosByDefault) {
            settingsRepo.setMuteVideosByDefault(it)
        }
        SettingsSwitchRow("Autoplay animated GIFs in thumbnails", settings.autoplayGifsInThumbnails) {
            settingsRepo.setAutoplayGifsInThumbnails(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Notifications & Background Monitoring", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        SettingsSwitchRow("Show notifications for new uploads & pages", settings.showNotifications) {
            settingsRepo.setShowNotifications(it)
        }
        SettingsSwitchRow("Monitor followed tags & pools in background", settings.enableBackgroundMonitoring) {
            settingsRepo.setEnableBackgroundMonitoring(it)
            onSyncMonitor()
        }
        if (settings.enableBackgroundMonitoring) {
            Box {
                SettingsPickerRow("Background Check Interval", "Every ${settings.backgroundCheckIntervalMinutes} minutes") {
                    showIntervalMenu = true
                }
                DropdownMenu(expanded = showIntervalMenu, onDismissRequest = { showIntervalMenu = false }) {
                    for (mins in listOf(15, 30, 60)) {
                        DropdownMenuItem(
                            text = { Text(if (mins == 15) "Every 15 minutes (Battery Saver)" else "Every $mins minutes") },
                            onClick = {
                                showIntervalMenu = false
                                settingsRepo.setBackgroundCheckIntervalMinutes(mins)
                                onSyncMonitor()
                            }
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("App Updates (GitHub Releases)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            "Current version: v${BuildConfig.VERSION_NAME} • InnerKobold/e6214android",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = LiquidGlassColors.TextSecondary
        )
        SettingsSwitchRow("Check for updates on app launch", settings.autoCheckUpdatesOnLaunch) {
            settingsRepo.setAutoCheckUpdatesOnLaunch(it)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPillButton(
                onClick = onCheckForUpdates,
                enabled = !updateState.isChecking && !updateState.isDownloading,
                isProminent = true,
                tint = LiquidGlassColors.Cyan
            ) {
                if (updateState.isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Text(
                    if (updateState.isChecking) "Checking…" else "Check for Updates",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            updateState.availableRelease?.let { release ->
                LiquidGlassPillButton(
                    onClick = onOpenAvailableUpdate,
                    isProminent = true,
                    tint = LiquidGlassColors.Green
                ) {
                    Text("Install v${release.versionName}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        updateState.statusMessage?.let { msg ->
            Text(msg, fontSize = 12.sp, color = LiquidGlassColors.Cyan)
        }
        updateState.errorMessage?.let { err ->
            Text(err, fontSize = 12.sp, color = LiquidGlassColors.Red)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloaderSettingsTab(
    settings: AppSettingsState,
    settingsRepo: SettingsRepository,
    onPickDownloadFolder: () -> Unit
) {
    var showPresetMenu by remember { mutableStateOf(false) }
    var showConcurrencyMenu by remember { mutableStateOf(false) }
    val availableTokens = listOf("{md5}", "{id}", "{artist}", "{character}", "{species}", "{copyright}", "{rating}", "{score}")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Download Location", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(settings.downloadDirectoryDisplayName, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGlassPillButton(onClick = onPickDownloadFolder, isProminent = true, tint = LiquidGlassColors.Cyan) {
                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                Text("Choose Folder…", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            if (settings.downloadDirectoryUri.isNotEmpty()) {
                LiquidGlassPillButton(onClick = { settingsRepo.clearDownloadDirectoryUri() }, tint = LiquidGlassColors.Orange) {
                    Text("Use Default Downloads", fontSize = 12.sp)
                }
            }
        }
        SettingsSwitchRow("Create subfolder per Mass Downloader search", settings.createSubfolderForBatch) {
            settingsRepo.setCreateSubfolderForBatch(it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Filename Format", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Box {
            SettingsPickerRow("Filename Style", settings.filenamePreset.displayName) { showPresetMenu = true }
            DropdownMenu(expanded = showPresetMenu, onDismissRequest = { showPresetMenu = false }) {
                for (preset in FilenameFormatPreset.entries) {
                    DropdownMenuItem(text = { Text(preset.displayName) }, onClick = { showPresetMenu = false; settingsRepo.setFilenamePreset(preset) })
                }
            }
        }

        if (settings.filenamePreset == FilenameFormatPreset.CUSTOM) {
            OutlinedTextField(
                value = settings.customFilenameTemplate,
                onValueChange = { settingsRepo.setCustomFilenameTemplate(it) },
                label = { Text("Custom Template") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (token in availableTokens) {
                    Text(
                        text = token,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .liquidGlassCapsule()
                            .clickable {
                                val next = if (settings.customFilenameTemplate.isEmpty()) token else "${settings.customFilenameTemplate}_$token"
                                settingsRepo.setCustomFilenameTemplate(next)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Text(
            "Example: ${settings.sampleFilenamePreview}",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = LiquidGlassColors.Cyan,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Mass Downloader Behavior", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        SettingsSwitchRow("Skip files that already exist", settings.skipExistingFiles) {
            settingsRepo.setSkipExistingFiles(it)
        }
        Box {
            SettingsPickerRow("Simultaneous Downloads", "${settings.maxConcurrentDownloads} files at a time") { showConcurrencyMenu = true }
            DropdownMenu(expanded = showConcurrencyMenu, onDismissRequest = { showConcurrencyMenu = false }) {
                for (c in listOf(2, 4, 6, 8)) {
                    DropdownMenuItem(text = { Text("$c files at a time") }, onClick = { showConcurrencyMenu = false; settingsRepo.setMaxConcurrentDownloads(c) })
                }
            }
        }
    }
}

@Composable
private fun PoolFoldersSettingsTab(
    settings: AppSettingsState,
    settingsRepo: SettingsRepository,
    onPickPoolFolder: (Int) -> Unit
) {
    var showStyleMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Followed Pool Quick-Save Filename Format", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Box {
            SettingsPickerRow("Filename Options", settings.followedPoolFilenameStyle.displayName) { showStyleMenu = true }
            DropdownMenu(expanded = showStyleMenu, onDismissRequest = { showStyleMenu = false }) {
                for (style in FollowedPoolFilenameStyle.entries) {
                    DropdownMenuItem(text = { Text(style.displayName) }, onClick = { showStyleMenu = false; settingsRepo.setFollowedPoolFilenameStyle(style) })
                }
            }
        }
        Text(
            "Example: ${settings.followedPoolFilenameStyle.samplePreview}",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = LiquidGlassColors.Cyan
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Followed Pool Folder Assignments (${settings.followedPools.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (settings.followedPools.isEmpty()) {
            Text(
                "Follow any pool in the Pool Browser or Followed Pools tab to assign a designated folder.",
                style = MaterialTheme.typography.bodySmall,
                color = LiquidGlassColors.TextSecondary
            )
        } else {
            for (sub in settings.followedPools) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassPanel(cornerRadius = 10.dp)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sub.formattedName} (#${sub.poolId})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (sub.hasAssignedFolder) {
                                settingsRepo.resolveTreeUriDisplayName(sub.assignedFolderPath)
                            } else "No folder assigned",
                            fontSize = 11.sp,
                            color = if (sub.hasAssignedFolder) LiquidGlassColors.Cyan else LiquidGlassColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LiquidGlassPillButton(
                        onClick = { onPickPoolFolder(sub.poolId) },
                        tint = LiquidGlassColors.Purple,
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(if (sub.hasAssignedFolder) "Reselect" else "Select", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (sub.hasAssignedFolder) {
                        IconButton(onClick = { settingsRepo.setAssignedFolder(null, sub.poolId) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = LiquidGlassColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataBackupSettingsTab(
    settings: AppSettingsState,
    importMode: DataImportMode,
    onSetImportMode: (DataImportMode) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    backupStatus: Pair<Boolean, String>?
) {
    var showImportModeMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Current Saved Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth()) {
            Text("Followed Tags & Artists", modifier = Modifier.weight(1f), color = LiquidGlassColors.TextSecondary, fontSize = 13.sp)
            Text("${settings.followedTags.count()}", fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth()) {
            Text("Followed Pools", modifier = Modifier.weight(1f), color = LiquidGlassColors.TextSecondary, fontSize = 13.sp)
            Text("${settings.followedPools.count()}", fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth()) {
            Text("Pinned Tag Searches", modifier = Modifier.weight(1f), color = LiquidGlassColors.TextSecondary, fontSize = 13.sp)
            Text("${settings.savedSearches.count()}", fontWeight = FontWeight.Bold)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Export & Import (Compatible with macOS e621 Browser)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        LiquidGlassPillButton(onClick = onExport, isProminent = true, tint = LiquidGlassColors.Cyan) {
            Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            Text("Export Tags & Pools (.json)…", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Box {
            SettingsPickerRow("When Importing", importMode.displayName) { showImportModeMenu = true }
            DropdownMenu(expanded = showImportModeMenu, onDismissRequest = { showImportModeMenu = false }) {
                for (m in DataImportMode.entries) {
                    DropdownMenuItem(text = { Text(m.displayName) }, onClick = { showImportModeMenu = false; onSetImportMode(m) })
                }
            }
        }

        LiquidGlassPillButton(onClick = onImport, isProminent = true, tint = LiquidGlassColors.Purple) {
            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Text("Import from Backup (.json)…", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        backupStatus?.let { (ok, msg) ->
            Text(msg, fontSize = 12.sp, color = if (ok) LiquidGlassColors.Green else LiquidGlassColors.Red)
        }
    }
}

@Composable
private fun SettingsPickerRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            fontSize = 12.sp,
            color = LiquidGlassColors.Cyan,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
