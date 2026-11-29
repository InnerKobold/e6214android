package com.evanlands.e621browser.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.FollowedFeedFilter
import com.evanlands.e621browser.data.model.FollowedTagSubscription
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
import java.time.Instant

data class FollowedTagSection(
    val subscription: FollowedTagSubscription,
    val posts: List<E621Post>
)

data class FollowedTagsUiState(
    val newTagInput: String = "",
    val selectedSubscriptionId: String? = null,
    val feedFilter: FollowedFeedFilter = FollowedFeedFilter.NEW_ONLY,
    val isChecking: Boolean = false,
    val checkingStatusText: String? = null,
    val errorMessage: String? = null,
    val newPostsBySubscriptionId: Map<String, List<E621Post>> = emptyMap(),
    val recentPostsBySubscriptionId: Map<String, List<E621Post>> = emptyMap(),
    val savingSubscriptionIds: Set<String> = emptySet(),
    val savingProgressBySubscriptionId: Map<String, String> = emptyMap(),
    val isSavingAllDisplayed: Boolean = false,
    val savingAllProgressText: String? = null,
    val autocompleteSuggestions: List<AutocompleteTag> = emptyList()
) {
    fun newCount(subscriptionId: String): Int =
        newPostsBySubscriptionId[subscriptionId]?.size ?: 0

    fun totalNewPostsCount(subscriptions: List<FollowedTagSubscription>): Int {
        val uniqueIds = HashSet<Int>()
        for (sub in subscriptions) {
            newPostsBySubscriptionId[sub.id]?.forEach { uniqueIds.add(it.id) }
        }
        return uniqueIds.size
    }

    fun isPostNew(postId: Int, subscriptionId: String? = null, subscriptions: List<FollowedTagSubscription>): Boolean {
        if (subscriptionId != null) {
            return newPostsBySubscriptionId[subscriptionId]?.any { it.id == postId } == true
        }
        return subscriptions.any { sub ->
            newPostsBySubscriptionId[sub.id]?.any { it.id == postId } == true
        }
    }

    fun activeTagSections(subscriptions: List<FollowedTagSubscription>): List<FollowedTagSection> {
        val sourceMap = if (feedFilter == FollowedFeedFilter.NEW_ONLY) {
            newPostsBySubscriptionId
        } else {
            recentPostsBySubscriptionId
        }
        val targets = if (selectedSubscriptionId != null) {
            subscriptions.filter { it.id == selectedSubscriptionId }
        } else {
            subscriptions
        }
        return targets.mapNotNull { sub ->
            val posts = sourceMap[sub.id].orEmpty()
            if (posts.isEmpty()) null else FollowedTagSection(sub, posts)
        }
    }

    fun displayedPosts(subscriptions: List<FollowedTagSubscription>): List<E621Post> {
        val sourceMap = if (feedFilter == FollowedFeedFilter.NEW_ONLY) {
            newPostsBySubscriptionId
        } else {
            recentPostsBySubscriptionId
        }
        if (selectedSubscriptionId != null) {
            return sourceMap[selectedSubscriptionId].orEmpty()
        }
        val seen = HashSet<Int>()
        val combined = mutableListOf<E621Post>()
        for (sub in subscriptions) {
            for (post in sourceMap[sub.id].orEmpty()) {
                if (seen.add(post.id)) combined.add(post)
            }
        }
        return combined.sortedByDescending { it.id }
    }
}

class FollowedTagsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val settingsRepo = app.settingsRepository
    private val api = app.apiClient
    private val storage = app.mediaStorageManager

    private val _uiState = MutableStateFlow(FollowedTagsUiState())
    val uiState: StateFlow<FollowedTagsUiState> = _uiState.asStateFlow()

    private var autocompleteJob: Job? = null
    private var hasPerformedLaunchCheck = false

    init {
        viewModelScope.launch {
            settingsRepo.dataImportedEvents.collect {
                checkAllFollowedTags()
            }
        }
    }

    fun setNewTagInput(value: String) {
        _uiState.update { it.copy(newTagInput = value) }
        updateAutocomplete(value)
    }

    fun selectSubscription(id: String?) {
        _uiState.update { it.copy(selectedSubscriptionId = id) }
    }

    fun setFeedFilter(filter: FollowedFeedFilter) {
        _uiState.update { it.copy(feedFilter = filter) }
    }

    fun performStartupCheckIfNeeded(onToast: (String) -> Unit) {
        if (hasPerformedLaunchCheck) return
        hasPerformedLaunchCheck = true
        if (settingsRepo.current.followedTags.isEmpty()) return
        viewModelScope.launch {
            checkAllFollowedTagsSuspend()
            val newCount = _uiState.value.totalNewPostsCount(settingsRepo.current.followedTags)
            if (newCount > 0) {
                onToast("$newCount new post${if (newCount == 1) "" else "s"} waiting in Followed Tags!")
            }
        }
    }

    fun checkAllFollowedTags() {
        viewModelScope.launch {
            checkAllFollowedTagsSuspend()
        }
    }

    suspend fun checkAllFollowedTagsSuspend() {
        val currentSubs = settingsRepo.current.followedTags
        if (currentSubs.isEmpty()) {
            _uiState.update { it.copy(isChecking = false, checkingStatusText = null) }
            return
        }

        _uiState.update { it.copy(isChecking = true, errorMessage = null) }
        for ((index, sub) in currentSubs.withIndex()) {
            _uiState.update {
                it.copy(checkingStatusText = "Checking \"${sub.query}\" (${index + 1}/${currentSubs.size})…")
            }
            checkSingleSubscriptionSuspend(sub)
        }
        _uiState.update { it.copy(isChecking = false, checkingStatusText = null) }
    }

    fun checkSingleSubscription(sub: FollowedTagSubscription) {
        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true, checkingStatusText = "Checking \"${sub.query}\"…") }
            checkSingleSubscriptionSuspend(sub)
            _uiState.update { it.copy(isChecking = false, checkingStatusText = null) }
        }
    }

    private suspend fun checkSingleSubscriptionSuspend(subscription: FollowedTagSubscription) {
        var effectiveQuery = subscription.query
        if (settingsRepo.current.host == E621Host.E926 && !effectiveQuery.contains("rating:")) {
            effectiveQuery += " rating:s"
        }

        try {
            val fetched = api.fetchPosts(tags = effectiveQuery, page = 1, limit = 45)
            val sortedNewestFirst = fetched.sortedByDescending { it.id }
            val newestId = sortedNewestFirst.firstOrNull()?.id

            val baseline = subscription.baselinePostId
            val updatedSub: FollowedTagSubscription
            val newUploads: List<E621Post>

            if (baseline != null) {
                val clearedSet = subscription.clearedPostIds.toSet()
                newUploads = sortedNewestFirst.filter { it.id > baseline && !clearedSet.contains(it.id) }
                updatedSub = subscription.copy(
                    lastCheckedAt = Instant.now().toString(),
                    latestObservedPostId = newestId?.let {
                        maxOf(subscription.latestObservedPostId ?: baseline, it)
                    } ?: subscription.latestObservedPostId
                )
            } else {
                newUploads = emptyList()
                updatedSub = subscription.copy(
                    baselinePostId = newestId,
                    latestObservedPostId = newestId,
                    clearedPostIds = emptyList(),
                    lastCheckedAt = Instant.now().toString()
                )
            }

            _uiState.update { state ->
                state.copy(
                    recentPostsBySubscriptionId = state.recentPostsBySubscriptionId + (subscription.id to sortedNewestFirst),
                    newPostsBySubscriptionId = state.newPostsBySubscriptionId + (subscription.id to newUploads)
                )
            }
            settingsRepo.updateFollowedSubscription(updatedSub)
        } catch (t: Throwable) {
            _uiState.update { it.copy(errorMessage = "Failed checking \"${subscription.query}\": ${t.message}") }
        }
    }

    fun followInputTag() {
        val trimmed = _uiState.value.newTagInput.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(newTagInput = "", autocompleteSuggestions = emptyList()) }
        followTagQuery(trimmed)
    }

    fun followTagQuery(query: String) {
        val sub = settingsRepo.followTag(query) ?: return
        _uiState.update { it.copy(selectedSubscriptionId = sub.id) }
        viewModelScope.launch {
            _uiState.update { it.copy(isChecking = true, checkingStatusText = "Loading upload history for \"${sub.query}\"…") }
            checkSingleSubscriptionSuspend(sub)
            _uiState.update { state ->
                val noNew = state.newPostsBySubscriptionId[sub.id].orEmpty().isEmpty()
                state.copy(
                    isChecking = false,
                    checkingStatusText = null,
                    feedFilter = if (noNew) FollowedFeedFilter.ALL_RECENT else state.feedFilter
                )
            }
        }
    }

    fun unfollowSubscription(sub: FollowedTagSubscription) {
        _uiState.update { state ->
            state.copy(
                newPostsBySubscriptionId = state.newPostsBySubscriptionId - sub.id,
                recentPostsBySubscriptionId = state.recentPostsBySubscriptionId - sub.id,
                selectedSubscriptionId = if (state.selectedSubscriptionId == sub.id) null else state.selectedSubscriptionId
            )
        }
        settingsRepo.removeFollowedSubscription(sub.id)
    }

    fun markAsSeen(subscriptionId: String? = null) {
        val current = settingsRepo.current.followedTags
        if (subscriptionId != null) {
            val sub = current.firstOrNull { it.id == subscriptionId } ?: return
            val latest = sub.latestObservedPostId
                ?: _uiState.value.recentPostsBySubscriptionId[subscriptionId]?.firstOrNull()?.id
            val nextBaseline = if (latest != null) maxOf(sub.baselinePostId ?: 0, latest) else sub.baselinePostId
            settingsRepo.updateFollowedSubscription(
                sub.copy(
                    baselinePostId = nextBaseline,
                    latestObservedPostId = nextBaseline ?: sub.latestObservedPostId,
                    clearedPostIds = emptyList()
                )
            )
            _uiState.update {
                it.copy(newPostsBySubscriptionId = it.newPostsBySubscriptionId + (subscriptionId to emptyList()))
            }
        } else {
            val clearedMap = _uiState.value.newPostsBySubscriptionId.toMutableMap()
            for (sub in current) {
                val latest = sub.latestObservedPostId
                    ?: _uiState.value.recentPostsBySubscriptionId[sub.id]?.firstOrNull()?.id
                val nextBaseline = if (latest != null) maxOf(sub.baselinePostId ?: 0, latest) else sub.baselinePostId
                settingsRepo.updateFollowedSubscription(
                    sub.copy(
                        baselinePostId = nextBaseline,
                        latestObservedPostId = nextBaseline ?: sub.latestObservedPostId,
                        clearedPostIds = emptyList()
                    )
                )
                clearedMap[sub.id] = emptyList()
            }
            _uiState.update { it.copy(newPostsBySubscriptionId = clearedMap) }
        }
    }

    fun clearSinglePost(postId: Int, subscriptionId: String? = null) {
        val targets = if (subscriptionId != null) {
            settingsRepo.current.followedTags.filter { it.id == subscriptionId }
        } else {
            settingsRepo.current.followedTags
        }
        val nextMap = _uiState.value.newPostsBySubscriptionId.toMutableMap()
        for (sub in targets) {
            val list = nextMap[sub.id].orEmpty()
            if (list.any { it.id == postId }) {
                nextMap[sub.id] = list.filterNot { it.id == postId }
                val cleared = if (sub.clearedPostIds.contains(postId)) sub.clearedPostIds else sub.clearedPostIds + postId
                settingsRepo.updateFollowedSubscription(sub.copy(clearedPostIds = cleared))
            }
        }
        _uiState.update { it.copy(newPostsBySubscriptionId = nextMap) }
    }

    fun rewindBaselineToShowRecentAsNew(subscriptionId: String, count: Int = 5) {
        val sub = settingsRepo.current.followedTags.firstOrNull { it.id == subscriptionId } ?: return
        val recent = _uiState.value.recentPostsBySubscriptionId[subscriptionId].orEmpty()
        if (recent.isEmpty()) return

        val targetIdx = minOf(count, recent.lastIndex)
        val newBaselineId = if (count < recent.size) recent[targetIdx].id else (recent.last().id - 1)
        val updated = sub.copy(
            baselinePostId = newBaselineId,
            latestObservedPostId = recent.firstOrNull()?.id,
            clearedPostIds = emptyList()
        )
        settingsRepo.updateFollowedSubscription(updated)
        val filtered = recent.filter { it.id > newBaselineId }
        _uiState.update {
            it.copy(
                newPostsBySubscriptionId = it.newPostsBySubscriptionId + (subscriptionId to filtered),
                feedFilter = FollowedFeedFilter.NEW_ONLY
            )
        }
    }

    // MARK: - Batch Quick Save to Selected SAF Folder (or Default Downloads)

    fun quickSaveSection(
        subscription: FollowedTagSubscription,
        posts: List<E621Post>,
        treeUriString: String?,
        onToast: (String) -> Unit
    ) {
        if (posts.isEmpty() || _uiState.value.savingSubscriptionIds.contains(subscription.id)) return
        _uiState.update {
            it.copy(
                savingSubscriptionIds = it.savingSubscriptionIds + subscription.id,
                savingProgressBySubscriptionId = it.savingProgressBySubscriptionId + (subscription.id to "0/${posts.size}")
            )
        }

        viewModelScope.launch {
            try {
                val folderLabel = if (treeUriString.isNullOrBlank()) {
                    subscription.query.replace(Regex("[/:\\\\?%*|\"<> ]"), "_").ifEmpty { "FollowedTags" }
                } else null
                val savedCount = batchDownloadPosts(posts, treeUriString, folderLabel) { done, total ->
                    _uiState.update {
                        it.copy(
                            savingProgressBySubscriptionId = it.savingProgressBySubscriptionId + (subscription.id to "$done/$total")
                        )
                    }
                }
                val destName = if (!treeUriString.isNullOrBlank()) {
                    settingsRepo.resolveTreeUriDisplayName(treeUriString)
                } else "Downloads/E621Browser"
                onToast("Saved $savedCount of ${posts.size} post${if (posts.size == 1) "" else "s"} for \"${subscription.query}\" to $destName")
            } finally {
                _uiState.update {
                    it.copy(
                        savingSubscriptionIds = it.savingSubscriptionIds - subscription.id,
                        savingProgressBySubscriptionId = it.savingProgressBySubscriptionId - subscription.id
                    )
                }
            }
        }
    }

    fun quickSaveAllDisplayed(
        treeUriString: String?,
        onToast: (String) -> Unit
    ) {
        val posts = _uiState.value.displayedPosts(settingsRepo.current.followedTags)
        if (posts.isEmpty() || _uiState.value.isSavingAllDisplayed) return
        _uiState.update { it.copy(isSavingAllDisplayed = true, savingAllProgressText = "0/${posts.size}") }

        viewModelScope.launch {
            try {
                val savedCount = batchDownloadPosts(
                    posts,
                    treeUriString,
                    subfolderName = if (treeUriString.isNullOrBlank()) "FollowedTags" else null
                ) { done, total ->
                    _uiState.update { it.copy(savingAllProgressText = "$done/$total") }
                }
                val destName = if (!treeUriString.isNullOrBlank()) {
                    settingsRepo.resolveTreeUriDisplayName(treeUriString)
                } else "Downloads/E621Browser"
                onToast("Saved $savedCount of ${posts.size} post${if (posts.size == 1) "" else "s"} to $destName")
            } finally {
                _uiState.update { it.copy(isSavingAllDisplayed = false, savingAllProgressText = null) }
            }
        }
    }

    private suspend fun batchDownloadPosts(
        posts: List<E621Post>,
        treeUriString: String?,
        subfolderName: String?,
        onProgress: (Int, Int) -> Unit
    ): Int = coroutineScope {
        val settings = settingsRepo.current
        val maxConc = settings.maxConcurrentDownloads.coerceIn(1, 8)
        val semaphore = Semaphore(maxConc)
        var completed = 0
        var savedSuccess = 0
        val countLock = Any()

        posts.map { post ->
            async {
                val ok = semaphore.withPermit {
                    val fileUrl = post.resolvedFileUrl ?: return@withPermit false
                    val filename = settings.formattedFilename(post)
                    runCatching {
                        val bytes = api.downloadMediaBytes(fileUrl)
                        storage.saveBytesToTarget(
                            bytes = bytes,
                            filename = filename,
                            treeUriString = treeUriString,
                            subfolderName = subfolderName,
                            skipIfExists = false
                        )
                        true
                    }.getOrDefault(false)
                }
                synchronized(countLock) {
                    completed += 1
                    if (ok) savedSuccess += 1
                    onProgress(completed, posts.size)
                }
            }
        }.awaitAll()

        savedSuccess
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
            _uiState.update { it.copy(autocompleteSuggestions = results.take(7)) }
        }
    }

    fun applyAutocompleteTag(tag: AutocompleteTag) {
        val tokens = _uiState.value.newTagInput.split(" ").toMutableList()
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
        _uiState.update { it.copy(newTagInput = next, autocompleteSuggestions = emptyList()) }
    }
}
