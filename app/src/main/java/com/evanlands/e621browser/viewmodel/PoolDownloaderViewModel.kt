package com.evanlands.e621browser.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PoolCategoryFilter
import com.evanlands.e621browser.data.model.PoolSortOrder
import com.evanlands.e621browser.data.model.formatByteCount
import com.evanlands.e621browser.data.storage.SaveResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

enum class PoolPageNamingStyle(val displayName: String, val samplePreview: String) {
    NUMBER_ONLY("001.ext (Page Number Only)", "001.png, 002.png, 003.png"),
    NUMBER_AND_POST_ID("001_postID.ext (Page + Post ID)", "001_4829104.png, 002_4829150.png"),
    NUMBER_AND_MD5("001_md5.ext (Page + MD5)", "001_9e107d9d372bb6826bd81d3542a419d6.png");

    fun formatFilename(pageNumber: Int, totalPages: Int, post: E621Post): String {
        val digits = maxOf(3, maxOf(totalPages, 1).toString().length)
        val padded = pageNumber.toString().padStart(digits, '0')
        val ext = post.fileExtension
        return when (this) {
            NUMBER_ONLY -> "$padded.$ext"
            NUMBER_AND_POST_ID -> "${padded}_${post.id}.$ext"
            NUMBER_AND_MD5 -> {
                val md5 = if (!post.file.md5.isNullOrEmpty()) post.file.md5 else post.id.toString()
                "${padded}_$md5.$ext"
            }
        }
    }
}

data class PoolDownloadItem(
    val pageNumber: Int,
    val totalPages: Int,
    val postId: Int,
    val post: E621Post? = null,
    val targetFilename: String,
    val status: BatchDownloadItemStatus = BatchDownloadItemStatus.Queued
)

data class PoolDownloaderUiState(
    val poolSearchText: String = "",
    val poolSearchResults: List<E621Pool> = emptyList(),
    val isSearchingPools: Boolean = false,
    val selectedPool: E621Pool? = null,
    val namingStyle: PoolPageNamingStyle = PoolPageNamingStyle.NUMBER_ONLY,
    val customFolderNameOverride: String = "",
    val items: List<PoolDownloadItem> = emptyList(),
    val isRunning: Boolean = false,
    val statusHeadline: String = "Select or search a pool above to download its pages in numerical order",
    val activeTargetLocation: String? = null,
    val downloadedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val totalBytesDownloaded: Long = 0L
) {
    val sanitizedPoolFolderName: String
        get() {
            val raw = customFolderNameOverride.trim().ifEmpty {
                selectedPool?.formattedName ?: "Pool Download"
            }
            val cleaned = raw.replace(Regex("[/:\\\\?%*|\"<>]"), "_").trim(' ', '.')
            return cleaned.ifEmpty { "Pool_${selectedPool?.id ?: 0}" }
        }

    val progressFraction: Float
        get() {
            if (items.isEmpty()) return 0f
            val completed = downloadedCount + skippedCount + failedCount
            return (completed.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
        }

    val formattedBytesDownloaded: String
        get() = formatByteCount(totalBytesDownloaded)
}

class PoolDownloaderViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val settingsRepo = app.settingsRepository
    private val api = app.apiClient
    private val storage = app.mediaStorageManager

    private val _uiState = MutableStateFlow(PoolDownloaderUiState())
    val uiState: StateFlow<PoolDownloaderUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var downloadJob: Job? = null

    fun setPoolSearchText(value: String) {
        _uiState.update { it.copy(poolSearchText = value) }
        searchJob?.cancel()
        val trimmed = value.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(poolSearchResults = emptyList(), isSearchingPools = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(280)
            performPoolSearchSuspend()
        }
    }

    fun performPoolSearch() {
        viewModelScope.launch { performPoolSearchSuspend() }
    }

    fun dismissSearchResults() {
        _uiState.update { it.copy(poolSearchResults = emptyList()) }
    }

    private suspend fun performPoolSearchSuspend() {
        val trimmed = _uiState.value.poolSearchText.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(poolSearchResults = emptyList(), isSearchingPools = false) }
            return
        }
        _uiState.update { it.copy(isSearchingPools = true) }
        val numericCandidate = if (trimmed.startsWith("#")) trimmed.drop(1) else trimmed
        val directId = numericCandidate.toIntOrNull()
        if (directId != null && directId > 0) {
            val directPool = runCatching { api.fetchPool(directId) }.getOrNull()
            if (directPool != null) {
                _uiState.update { it.copy(poolSearchResults = listOf(directPool), isSearchingPools = false) }
                return
            }
        }
        val results = runCatching {
            api.fetchPools(
                nameQuery = trimmed,
                category = PoolCategoryFilter.ALL,
                order = PoolSortOrder.UPDATED_AT,
                page = 1,
                limit = 12
            )
        }.getOrDefault(emptyList())
        _uiState.update { it.copy(poolSearchResults = results, isSearchingPools = false) }
    }

    fun setNamingStyle(style: PoolPageNamingStyle) {
        _uiState.update { it.copy(namingStyle = style) }
    }

    fun setCustomFolderNameOverride(name: String) {
        _uiState.update { it.copy(customFolderNameOverride = name) }
    }

    fun selectPool(pool: E621Pool, startImmediately: Boolean = false) {
        if (_uiState.value.isRunning) cancelPoolDownload()
        _uiState.update {
            val nextState = it.copy(
                selectedPool = pool,
                customFolderNameOverride = "",
                poolSearchText = "",
                poolSearchResults = emptyList()
            )
            nextState.copy(
                statusHeadline = "Ready to download \"${pool.formattedName}\" (${pool.postIds.size} pages) into folder \"${nextState.sanitizedPoolFolderName}\""
            )
        }
        if (startImmediately) startPoolDownload()
    }

    fun selectPoolById(poolId: Int, startImmediately: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusHeadline = "Loading pool #$poolId…") }
            try {
                val pool = api.fetchPool(poolId)
                selectPool(pool, startImmediately = startImmediately)
            } catch (t: Throwable) {
                _uiState.update { it.copy(statusHeadline = "Failed to load pool #$poolId: ${t.message}") }
            }
        }
    }

    fun startPoolDownload() {
        val state = _uiState.value
        val initialPool = state.selectedPool ?: return
        if (state.isRunning) return

        val style = state.namingStyle
        val settings = settingsRepo.current
        val skipExisting = settings.skipExistingFiles
        val concurrency = settings.maxConcurrentDownloads.coerceIn(1, 8)
        val treeUri = settings.downloadDirectoryUri
        val folderName = state.sanitizedPoolFolderName

        _uiState.update {
            it.copy(
                poolSearchResults = emptyList(),
                isRunning = true,
                items = emptyList(),
                downloadedCount = 0,
                skippedCount = 0,
                failedCount = 0,
                totalBytesDownloaded = 0L,
                activeTargetLocation = folderName,
                statusHeadline = "Fetching latest page list for \"${initialPool.formattedName}\"…"
            )
        }

        downloadJob = viewModelScope.launch {
            try {
                val pool = runCatching { api.fetchPool(initialPool.id) }.getOrDefault(initialPool)
                val orderedPostIds = pool.postIds
                val totalPages = orderedPostIds.size
                if (totalPages == 0) {
                    _uiState.update {
                        it.copy(
                            selectedPool = pool,
                            statusHeadline = "Pool \"${pool.formattedName}\" has no pages to download.",
                            isRunning = false
                        )
                    }
                    return@launch
                }

                val digits = maxOf(3, totalPages.toString().length)
                val initialItems = orderedPostIds.mapIndexed { idx, postId ->
                    val pageNum = idx + 1
                    PoolDownloadItem(
                        pageNumber = pageNum,
                        totalPages = totalPages,
                        postId = postId,
                        targetFilename = "${pageNum.toString().padStart(digits, '0')}.jpg"
                    )
                }.toMutableList()

                _uiState.update { it.copy(selectedPool = pool, items = initialItems.toList()) }

                val semaphore = Semaphore(concurrency)
                for (chunkStart in 0 until totalPages step 75) {
                    val chunkEnd = minOf(chunkStart + 75, totalPages)
                    val sliceIds = orderedPostIds.subList(chunkStart, chunkEnd)

                    _uiState.update {
                        it.copy(statusHeadline = "Fetching metadata for pages ${chunkStart + 1}–$chunkEnd of $totalPages…")
                    }
                    val fetchedPosts = api.fetchPosts(
                        tags = "id:${sliceIds.joinToString(",")}",
                        page = 1,
                        limit = sliceIds.size
                    ).associateBy { it.id }

                    for (idx in chunkStart until chunkEnd) {
                        val item = initialItems[idx]
                        val post = fetchedPosts[item.postId]
                        if (post != null) {
                            initialItems[idx] = item.copy(
                                post = post,
                                targetFilename = style.formatFilename(item.pageNumber, totalPages, post)
                            )
                        } else {
                            initialItems[idx] = item.copy(
                                status = BatchDownloadItemStatus.Failed("Post #${item.postId} unavailable or deleted")
                            )
                            _uiState.update { it.copy(failedCount = it.failedCount + 1) }
                        }
                    }
                    _uiState.update {
                        it.copy(
                            items = initialItems.toList(),
                            statusHeadline = "Downloading pages ${chunkStart + 1}–$chunkEnd of $totalPages into \"$folderName\"…"
                        )
                    }

                    coroutineScope {
                        (chunkStart until chunkEnd).map { idx ->
                            async {
                                if (initialItems[idx].status is BatchDownloadItemStatus.Failed) return@async
                                semaphore.withPermit {
                                    val item = initialItems[idx]
                                    val mediaUrl = item.post?.resolvedFileUrl ?: run {
                                        initialItems[idx] = item.copy(status = BatchDownloadItemStatus.Failed("Missing file URL"))
                                        _uiState.update { it.copy(items = initialItems.toList(), failedCount = it.failedCount + 1) }
                                        return@withPermit
                                    }
                                    initialItems[idx] = item.copy(status = BatchDownloadItemStatus.Downloading)
                                    _uiState.update { it.copy(items = initialItems.toList()) }

                                    try {
                                        val bytes = api.downloadMediaBytes(mediaUrl)
                                        val res = storage.saveBytesToTarget(
                                            bytes = bytes,
                                            filename = item.targetFilename,
                                            treeUriString = treeUri,
                                            subfolderName = folderName,
                                            skipIfExists = skipExisting
                                        )
                                        when (res) {
                                            is SaveResult.Saved -> {
                                                initialItems[idx] = initialItems[idx].copy(
                                                    status = BatchDownloadItemStatus.Saved(res.locationDescription)
                                                )
                                                _uiState.update {
                                                    it.copy(
                                                        items = initialItems.toList(),
                                                        downloadedCount = it.downloadedCount + 1,
                                                        totalBytesDownloaded = it.totalBytesDownloaded + bytes.size
                                                    )
                                                }
                                            }
                                            is SaveResult.SkippedExists -> {
                                                initialItems[idx] = initialItems[idx].copy(
                                                    status = BatchDownloadItemStatus.SkippedExists(res.locationDescription)
                                                )
                                                _uiState.update {
                                                    it.copy(
                                                        items = initialItems.toList(),
                                                        skippedCount = it.skippedCount + 1
                                                    )
                                                }
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (t: Throwable) {
                                        initialItems[idx] = initialItems[idx].copy(
                                            status = BatchDownloadItemStatus.Failed(t.message ?: "Download error")
                                        )
                                        _uiState.update {
                                            it.copy(
                                                items = initialItems.toList(),
                                                failedCount = it.failedCount + 1
                                            )
                                        }
                                    }
                                }
                            }
                        }.awaitAll()
                    }
                }

                _uiState.update {
                    it.copy(
                        isRunning = false,
                        statusHeadline = "Completed! Saved ${it.downloadedCount} pages (${it.formattedBytesDownloaded}) in numerical order to \"$folderName\" (${it.skippedCount} skipped, ${it.failedCount} failed)."
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        statusHeadline = "Stopped — ${it.downloadedCount} pages saved to \"$folderName\"."
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        statusHeadline = "Error: ${t.message}"
                    )
                }
            }
        }
    }

    fun cancelPoolDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _uiState.update {
            it.copy(
                isRunning = false,
                statusHeadline = "Cancelled — ${it.downloadedCount} pages saved, ${it.skippedCount} skipped."
            )
        }
    }
}
