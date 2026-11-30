package com.evanlands.e621browser.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PostRatingFilter
import com.evanlands.e621browser.data.model.PostSortOrder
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

sealed interface BatchDownloadItemStatus {
    data object Queued : BatchDownloadItemStatus
    data object Downloading : BatchDownloadItemStatus
    data class Saved(val location: String) : BatchDownloadItemStatus
    data class SkippedExists(val location: String) : BatchDownloadItemStatus
    data class Failed(val reason: String) : BatchDownloadItemStatus
}

data class BatchDownloadItem(
    val post: E621Post,
    val targetFilename: String,
    val status: BatchDownloadItemStatus = BatchDownloadItemStatus.Queued
)

data class MassDownloaderUiState(
    val tagQuery: String = "",
    val ratingFilter: PostRatingFilter = PostRatingFilter.ALL,
    val sortOrder: PostSortOrder = PostSortOrder.NEWEST,
    val maxPostsLimit: Int = 100,
    val startPage: Int = 1,
    val autocompleteSuggestions: List<AutocompleteTag> = emptyList(),
    val items: List<BatchDownloadItem> = emptyList(),
    val isRunning: Boolean = false,
    val statusHeadline: String = "Ready to download",
    val activeTargetLocation: String? = null,
    val downloadedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val totalBytesDownloaded: Long = 0L
) {
    fun effectiveQuery(host: E621Host): String {
        val parts = mutableListOf<String>()
        val trimmed = tagQuery.trim()
        if (trimmed.isNotEmpty()) parts.add(trimmed)
        if (host == E621Host.E926) {
            if (!trimmed.contains("rating:")) parts.add("rating:s")
        } else {
            val rTag = ratingFilter.tagQuery
            if (rTag != null && !trimmed.contains("rating:")) parts.add(rTag)
        }
        val sTag = sortOrder.tagQuery
        if (sTag != null && !trimmed.contains("order:")) parts.add(sTag)
        return parts.joinToString(" ")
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

class MassDownloaderViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val settingsRepo = app.settingsRepository
    private val api = app.apiClient
    private val storage = app.mediaStorageManager

    private val _uiState = MutableStateFlow(MassDownloaderUiState())
    val uiState: StateFlow<MassDownloaderUiState> = _uiState.asStateFlow()

    private var autocompleteJob: Job? = null
    private var batchJob: Job? = null

    fun setTagQuery(value: String) {
        _uiState.update { it.copy(tagQuery = value) }
        updateAutocomplete(value)
    }

    fun setRatingFilter(filter: PostRatingFilter) {
        _uiState.update { it.copy(ratingFilter = filter) }
    }

    fun setSortOrder(order: PostSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
    }

    fun setMaxPostsLimit(limit: Int) {
        _uiState.update { it.copy(maxPostsLimit = limit) }
    }

    fun setStartPage(page: Int) {
        _uiState.update { it.copy(startPage = page.coerceIn(1, 750)) }
    }

    fun applyFromBrowse(query: String, rating: PostRatingFilter, sort: PostSortOrder) {
        _uiState.update {
            it.copy(
                tagQuery = query,
                ratingFilter = rating,
                sortOrder = if (sort.favoritesOnly) PostSortOrder.NEWEST else sort,
                autocompleteSuggestions = emptyList()
            )
        }
    }

    private fun updateAutocomplete(fullInput: String) {
        autocompleteJob?.cancel()
        val lastToken = fullInput.split(" ").lastOrNull() ?: run {
            _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
            return
        }
        var prefix = lastToken
        if (prefix.startsWith("-") || prefix.startsWith("~")) prefix = prefix.drop(1)
        if (prefix.length < 2 || prefix.contains(":")) {
            _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
            return
        }
        autocompleteJob = viewModelScope.launch {
            delay(250)
            val results = runCatching { api.autocompleteTags(prefix) }.getOrDefault(emptyList())
            _uiState.update { it.copy(autocompleteSuggestions = results.take(8)) }
        }
    }

    fun applyAutocompleteTag(tag: AutocompleteTag) {
        val tokens = _uiState.value.tagQuery.split(" ").toMutableList()
        val next = if (tokens.isEmpty()) {
            tag.name + " "
        } else {
            val last = tokens.removeAt(tokens.lastIndex)
            val prefix = when {
                last.startsWith("-") -> "-"
                last.startsWith("~") -> "~"
                else -> ""
            }
            tokens.add(prefix + tag.name)
            tokens.joinToString(" ") + " "
        }
        _uiState.update { it.copy(tagQuery = next, autocompleteSuggestions = emptyList()) }
    }

    fun startBatchDownload() {
        val state = _uiState.value
        if (state.isRunning) return

        val settings = settingsRepo.current
        val query = state.effectiveQuery(settings.host)
        val isUnlimited = state.maxPostsLimit <= 0
        val targetLimit = if (isUnlimited) Int.MAX_VALUE else state.maxPostsLimit
        val initialPage = maxOf(1, state.startPage)
        val preset = settings.filenamePreset
        val customTemplate = settings.customFilenameTemplate
        val skipExisting = settings.skipExistingFiles
        val concurrency = settings.maxConcurrentDownloads.coerceIn(1, 8)
        val treeUri = settings.downloadDirectoryUri
        val subfolder = if (settings.createSubfolderForBatch) {
            val label = query.ifEmpty { "latest_uploads" }
            label.replace(Regex("[/:\\\\?%*|\"<> ]"), "_").ifEmpty { "batch" }
        } else null

        _uiState.update {
            it.copy(
                autocompleteSuggestions = emptyList(),
                isRunning = true,
                items = emptyList(),
                downloadedCount = 0,
                skippedCount = 0,
                failedCount = 0,
                totalBytesDownloaded = 0L,
                activeTargetLocation = subfolder ?: settings.downloadDirectoryDisplayName,
                statusHeadline = "Fetching matching posts for \"${query.ifEmpty { "latest uploads" }}\"…"
            )
        }

        batchJob = viewModelScope.launch {
            try {
                val allItems = mutableListOf<BatchDownloadItem>()
                val seenIds = HashSet<Int>()
                var page = initialPage
                val semaphore = Semaphore(concurrency)

                while (allItems.size < targetLimit && page <= 750) {
                    val remaining = targetLimit - allItems.size
                    val perPage = if (isUnlimited) 320 else minOf(320, maxOf(remaining, 25))
                    val limitLabel = if (isUnlimited) "No Limit" else "limit $targetLimit"
                    _uiState.update {
                        it.copy(statusHeadline = "Fetching page $page (${allItems.size} queued, $limitLabel)…")
                    }

                    val pagePosts = api.fetchPosts(tags = query, page = page, limit = perPage)
                    if (pagePosts.isEmpty()) break

                    val usable = pagePosts.filter { it.resolvedFileUrl != null }
                    val startIdx = allItems.size
                    var addedInPage = 0
                    for (post in usable) {
                        if (allItems.size >= targetLimit) break
                        if (seenIds.add(post.id)) {
                            allItems.add(
                                BatchDownloadItem(
                                    post = post,
                                    targetFilename = post.formattedFilename(preset, customTemplate)
                                )
                            )
                            addedInPage++
                        }
                    }

                    if (addedInPage > 0) {
                        val endIdx = allItems.size
                        _uiState.update {
                            it.copy(
                                items = allItems.toList(),
                                statusHeadline = "Page $page: Downloading files (${it.downloadedCount + it.skippedCount}/${allItems.size} processed)…"
                            )
                        }

                        coroutineScope {
                            (startIdx until endIdx).map { idx ->
                                async {
                                    semaphore.withPermit {
                                        val item = allItems[idx]
                                        val mediaUrl = item.post.resolvedFileUrl ?: run {
                                            allItems[idx] = item.copy(status = BatchDownloadItemStatus.Failed("Missing URL"))
                                            _uiState.update { it.copy(items = allItems.toList(), failedCount = it.failedCount + 1) }
                                            return@withPermit
                                        }
                                        allItems[idx] = item.copy(status = BatchDownloadItemStatus.Downloading)
                                        _uiState.update { it.copy(items = allItems.toList()) }

                                        try {
                                            val bytes = api.downloadMediaBytes(mediaUrl)
                                            val res = storage.saveBytesToTarget(
                                                bytes = bytes,
                                                filename = item.targetFilename,
                                                treeUriString = treeUri,
                                                subfolderName = subfolder,
                                                skipIfExists = skipExisting
                                            )
                                            when (res) {
                                                is SaveResult.Saved -> {
                                                    allItems[idx] = allItems[idx].copy(
                                                        status = BatchDownloadItemStatus.Saved(res.locationDescription)
                                                    )
                                                    _uiState.update {
                                                        it.copy(
                                                            items = allItems.toList(),
                                                            downloadedCount = it.downloadedCount + 1,
                                                            totalBytesDownloaded = it.totalBytesDownloaded + bytes.size
                                                        )
                                                    }
                                                }
                                                is SaveResult.SkippedExists -> {
                                                    allItems[idx] = allItems[idx].copy(
                                                        status = BatchDownloadItemStatus.SkippedExists(res.locationDescription)
                                                    )
                                                    _uiState.update {
                                                        it.copy(
                                                            items = allItems.toList(),
                                                            skippedCount = it.skippedCount + 1
                                                        )
                                                    }
                                                }
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (t: Throwable) {
                                            allItems[idx] = allItems[idx].copy(
                                                status = BatchDownloadItemStatus.Failed(t.message ?: "Error")
                                            )
                                            _uiState.update {
                                                it.copy(
                                                    items = allItems.toList(),
                                                    failedCount = it.failedCount + 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }.awaitAll()
                        }
                    }

                    if (pagePosts.size < perPage) break
                    page++
                }

                _uiState.update {
                    val headline = if (allItems.isEmpty()) {
                        "No matching downloadable posts found for \"$query\"."
                    } else {
                        "Completed! ${it.downloadedCount} saved (${it.formattedBytesDownloaded}), ${it.skippedCount} skipped, ${it.failedCount} failed."
                    }
                    it.copy(isRunning = false, statusHeadline = headline)
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        statusHeadline = "Stopped — ${it.downloadedCount} saved, ${it.skippedCount} skipped, ${it.failedCount} failed."
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        statusHeadline = "Error fetching posts: ${t.message}"
                    )
                }
            }
        }
    }

    fun cancelBatchDownload() {
        batchJob?.cancel()
        batchJob = null
        _uiState.update {
            it.copy(
                isRunning = false,
                statusHeadline = "Cancelled — ${it.downloadedCount} saved, ${it.skippedCount} skipped."
            )
        }
    }
}
