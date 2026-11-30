package com.evanlands.e621browser.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.evanlands.e621browser.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = ""
)

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long
) {
    val formattedApkSize: String
        get() {
            if (apkSizeBytes <= 0L) return "Unknown size"
            val mb = apkSizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) {
                String.format("%.1f MB", mb)
            } else {
                "${apkSizeBytes / 1024L} KB"
            }
        }
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object SemVerComparator {
    fun normalize(version: String): String {
        val trimmed = version.trim().removePrefix("v").removePrefix("V")
        return trimmed.substringBefore('-').substringBefore('+').trim()
    }

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericParts(remoteVersion)
        val currentParts = parseNumericParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseNumericParts(version: String): List<Int> {
        val normalized = normalize(version)
        if (normalized.isEmpty()) return emptyList()
        return normalized.split('.').mapNotNull { segment ->
            segment.trim().takeWhile { it.isDigit() }.toIntOrNull()
        }
    }
}

object AppUpdateManager {
    const val GITHUB_OWNER = "InnerKobold"
    const val GITHUB_REPO = "e6214android"
    const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun parseReleaseJson(jsonText: String): AppReleaseInfo? {
        val dto = json.decodeFromString<GitHubReleaseDto>(jsonText)
        if (dto.draft || dto.prerelease) return null
        val apkAsset = dto.assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
        } ?: return null

        val cleanVersion = SemVerComparator.normalize(dto.tagName).ifEmpty {
            dto.tagName.trim().removePrefix("v").removePrefix("V")
        }

        return AppReleaseInfo(
            versionName = cleanVersion,
            tagName = dto.tagName,
            title = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName,
            releaseNotes = dto.body?.takeIf { it.isNotBlank() } ?: "No release notes provided.",
            htmlUrl = dto.htmlUrl,
            apkDownloadUrl = apkAsset.browserDownloadUrl,
            apkFileName = apkAsset.name,
            apkSizeBytes = apkAsset.size
        )
    }

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "E621AndroidBrowser/$currentVersion")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error(
                        if (response.code == 404) {
                            "No published releases found on GitHub."
                        } else {
                            "GitHub returned HTTP ${response.code}"
                        }
                    )
                }
                val release = parseReleaseJson(body)
                    ?: return@withContext UpdateCheckResult.Error("Latest release contains no APK asset.")

                if (SemVerComparator.isNewer(release.versionName, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate(
                        currentVersion = SemVerComparator.normalize(currentVersion),
                        latestVersion = release.versionName
                    )
                }
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Failed to check GitHub Releases")
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old ->
            runCatching { old.delete() }
        }

        val safeName = release.apkFileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "E621Browser-${release.versionName}.apk" }
        val partFile = File(updatesDir, "$safeName.part")
        val targetFile = File(updatesDir, safeName)

        val request = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("User-Agent", "E621AndroidBrowser/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Failed to download APK (HTTP ${response.code})")
            }
            val body = response.body ?: error("Empty download response")
            val totalBytes = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastReportTime = 0L
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportTime >= 100L || downloaded == totalBytes) {
                            lastReportTime = now
                            val progress = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            onProgress(progress, downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }
        targetFile
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun createUnknownSourcesIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun createInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
