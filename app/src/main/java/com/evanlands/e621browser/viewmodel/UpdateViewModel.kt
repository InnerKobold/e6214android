package com.evanlands.e621browser.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.BuildConfig
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.update.AppReleaseInfo
import com.evanlands.e621browser.data.update.AppUpdateManager
import com.evanlands.e621browser.data.update.UpdateCheckResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableRelease: AppReleaseInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkFile: File? = null,
    val needsUnknownSourcesPermission: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val settingsRepo = app.settingsRepository

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private var hasCheckedOnLaunch = false
    private var downloadJob: Job? = null

    fun checkOnLaunchIfEnabled() {
        if (hasCheckedOnLaunch) return
        hasCheckedOnLaunch = true
        if (!settingsRepo.current.autoCheckUpdatesOnLaunch) return
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean) {
        if (_uiState.value.isChecking || _uiState.value.isDownloading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChecking = true,
                    errorMessage = null,
                    statusMessage = if (manual) "Checking GitHub Releases…" else it.statusMessage
                )
            }

            when (val result = AppUpdateManager.checkLatestRelease(BuildConfig.VERSION_NAME)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val release = result.release
                    if (manual && settingsRepo.current.skippedUpdateVersion == release.versionName) {
                        settingsRepo.setSkippedUpdateVersion("")
                    }
                    val isSkipped = !manual &&
                        settingsRepo.current.skippedUpdateVersion == release.versionName
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = release,
                            showUpdateDialog = !isSkipped,
                            statusMessage = "Update v${release.versionName} available!",
                            errorMessage = null
                        )
                    }
                }

                is UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = null,
                            showUpdateDialog = false,
                            statusMessage = "You're up to date (v${BuildConfig.VERSION_NAME})",
                            errorMessage = null
                        )
                    }
                }

                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            statusMessage = if (manual) null else it.statusMessage,
                            errorMessage = if (manual) result.message else null
                        )
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (_uiState.value.availableRelease != null) {
            _uiState.update { it.copy(showUpdateDialog = true, errorMessage = null) }
        }
    }

    fun dismissDialog() {
        if (_uiState.value.isDownloading) return
        _uiState.update { it.copy(showUpdateDialog = false, needsUnknownSourcesPermission = false) }
    }

    fun skipAvailableVersion() {
        val version = _uiState.value.availableRelease?.versionName ?: return
        settingsRepo.setSkippedUpdateVersion(version)
        _uiState.update {
            it.copy(
                showUpdateDialog = false,
                needsUnknownSourcesPermission = false,
                statusMessage = "Skipped v$version (available in Settings)"
            )
        }
    }

    fun downloadAndInstall() {
        val release = _uiState.value.availableRelease ?: return
        val existingApk = _uiState.value.downloadedApkFile
        if (existingApk != null && existingApk.exists() && existingApk.name == release.apkFileName) {
            installDownloadedApk(app)
            return
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = release.apkSizeBytes,
                    errorMessage = null,
                    needsUnknownSourcesPermission = false
                )
            }
            try {
                val apkFile = AppUpdateManager.downloadApk(
                    context = app,
                    release = release
                ) { progress, downloaded, total ->
                    _uiState.update {
                        it.copy(
                            downloadProgress = progress,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadedApkFile = apkFile,
                        statusMessage = "Downloaded ${release.apkFileName}"
                    )
                }
                installDownloadedApk(app)
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        statusMessage = "Update download canceled"
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        errorMessage = t.message ?: "APK download failed"
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun installDownloadedApk(context: Context = app) {
        val apkFile = _uiState.value.downloadedApkFile ?: return
        if (!apkFile.exists()) {
            _uiState.update {
                it.copy(
                    downloadedApkFile = null,
                    errorMessage = "Downloaded APK was cleared; please download again."
                )
            }
            return
        }
        if (!AppUpdateManager.canInstallPackages(context)) {
            _uiState.update { it.copy(needsUnknownSourcesPermission = true, errorMessage = null) }
            return
        }
        runCatching {
            val intent = AppUpdateManager.createInstallApkIntent(context, apkFile)
            context.startActivity(intent)
        }.onSuccess {
            _uiState.update {
                it.copy(
                    needsUnknownSourcesPermission = false,
                    showUpdateDialog = false
                )
            }
        }.onFailure { t ->
            _uiState.update {
                it.copy(errorMessage = "Could not launch installer: ${t.message}")
            }
        }
    }

    fun openInstallUnknownAppsSettings(context: Context = app) {
        runCatching {
            context.startActivity(AppUpdateManager.createUnknownSourcesIntent(context))
        }.onFailure { t ->
            _uiState.update {
                it.copy(errorMessage = "Could not open install settings: ${t.message}")
            }
        }
    }
}
