package com.evanlands.e621browser.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.FollowedFeedFilter
import com.evanlands.e621browser.data.model.FollowedPoolSubscription
import com.evanlands.e621browser.data.model.PoolCategoryFilter
import com.evanlands.e621browser.data.model.PoolSortOrder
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

data class FollowedPoolSection(
    val subscription: FollowedPoolSubscription,
    val posts: List<E621Post>
)

data class FollowedPoolsUiState(
    val poolSearchText: String = "",
    val poolSearchResults: List<E621Pool> = emptyList(),
    val isSearchingPools: Boolean = false,
    val selectedPoolId: Int? = null,
    val feedFilter: FollowedFeedFilter = FollowedFeedFilter.NEW_ONLY,
    val isChecking: Boolean = false,
    val checkingStatusText: String? = null,
    val errorMessage: String? = null,
    val latestPoolsById: Map<Int, E621Pool> = emptyMap(),
    val newPostsByPoolId: Map<Int, List<E621Post>> = emptyMap(),
    val recentPostsByPoolId: Map<Int, List<E621Post>> = emptyMap(),
    val savingPoolIds: Set<Int> = emptySet(),
    val savingProgressByPoolId: Map<Int, String> = emptyMap()
) {
    fun newCount(poolId: Int): Int = newPostsByPoolId[poolId]?.size ?: 0

    fun totalNewPagesCount(subscriptions: List<FollowedPoolSubscription>): Int =
        subscriptions.sumOf { newPostsByPoolId[it.poolId]?.size ?: 0 }

    fun isPostNew(postId: Int, poolId: Int): Boolean =
        newPostsByPoolId[poolId]?.any { it.id == postId } == true

    fun pagePosition(
        postId: Int,
        poolId: Int,
        subscriptions: List<FollowedPoolSubscription>
    ): Pair<Int, Int>? {
        latestPoolsById[poolId]?.let { pool ->
            val idx = pool.postIds.indexOf(postId)
            if (idx >= 0) return (idx + 1) to pool.postIds.size
        }
        subscriptions.firstOrNull { it.poolId == poolId }?.let { sub ->
            val ids = sub.latestObservedPostIds.ifEmpty { sub.baselinePostIds }
            val idx = ids.indexOf(postId)
            if (idx >= 0) return (idx + 1) to ids.size
        }
        return null
    }

    fun activePoolSections(subscriptions: List<FollowedPoolSubscription>): List<FollowedPoolSection> {
        val sourceMap = if (feedFilter == FollowedFeedFilter.NEW_ONLY) {
            newPostsByPoolId
        } else {
            recentPostsByPoolId
        }
        val targets = if (selectedPoolId != null) {
            subscriptions.filter { it.poolId == selectedPoolId }
        } else {
            subscriptions
        }
        return targets.mapNotNull { sub ->
            val posts = sourceMap[sub.poolId].orEmpty()
            if (posts.isEmpty()) null else FollowedPoolSection(sub, posts)
        }
    }
}

class FollowedPoolsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val settingsRepo = app.settingsRepository
    private val api = app.apiClient
    private val storage = app.mediaStorageManager

    private val _uiState = MutableStateFlow(FollowedPoolsUiState())
    val uiState: StateFlow<FollowedPoolsUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var hasPerformedLaunchCheck = false

    init {
        viewModelScope.launch {
            settingsRepo.dataImportedEvents.collect {
                checkAllFollowedPools()
            }
        }
    }

    fun setPoolSearchText(input: String) {
        _uiState.update { it.copy(poolSearchText = input) }
        searchJob?.cancel()
        val trimmed = input.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(poolSearchResults = emptyList(), isSearchingPools = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            performPoolNameSearchSuspend()
        }
    }

    fun performPoolNameSearch() {
        viewModelScope.launch { performPoolNameSearchSuspend() }
    }

    fun dismissSearchResults() {
        _uiState.update { it.copy(poolSearchResults = emptyList()) }
    }

    private suspend fun performPoolNameSearchSuspend() {
        val trimmed = _uiState.value.poolSearchText.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(poolSearchResults = emptyList(), isSearchingPools = false) }
            return
        }
        _uiState.update { it.copy(isSearchingPools = true) }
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

    fun selectPool(poolId: Int?) {
        _uiState.update { it.copy(selectedPoolId = poolId) }
    }

    fun setFeedFilter(filter: FollowedFeedFilter) {
        _uiState.update { it.copy(feedFilter = filter) }
    }

    fun performStartupCheckIfNeeded(onToast: (String) -> Unit) {
        if (hasPerformedLaunchCheck) return
        hasPerformedLaunchCheck = true
        if (settingsRepo.current.followedPools.isEmpty()) return
        viewModelScope.launch {
            checkAllFollowedPoolsSuspend()
            val newPages = _uiState.value.totalNewPagesCount(settingsRepo.current.followedPools)
            if (newPages > 0) {
                onToast("$newPages new pool page${if (newPages == 1) "" else "s"} waiting in Followed Pools!")
            }
        }
    }

    fun checkAllFollowedPools() {
        viewModelScope.launch { checkAllFollowedPoolsSuspend() }
    }

    suspend fun checkAllFollowedPoolsSuspend() {
        val currentSubs = settingsRepo.current.followedPools
        if (currentSubs.isEmpty()) {
            _uiState.update { it.copy(isChecking = false, checkingStatusText = null) }
            return
        }
        _uiState.update {
            it.copy(
                isChecking = true,
                errorMessage = null,
                checkingStatusText = "Checking ${currentSubs.size} followed pool${if (currentSubs.size == 1) "" else "s"}…"
            )
        }

        try {
            val fetchedPools = api.fetchPoolsByIds(currentSubs.map { it.poolId })
            val latestPools = _uiState.value.latestPoolsById.toMutableMap()
            for (pool in fetchedPools) latestPools[pool.id] = pool

            val postIdsToFetch = linkedSetOf<Int>()
            val newPostIdsByPool = mutableMapOf<Int, List<Int>>()
            val recentPostIdsByPool = mutableMapOf<Int, List<Int>>()

            for (sub in currentSubs) {
                val pool = latestPools[sub.poolId] ?: continue
                val updatedSub: FollowedPoolSubscription
                if (sub.baselinePostIds.isEmpty()) {
                    updatedSub = sub.copy(
                        poolName = pool.name,
                        category = pool.category,
                        baselinePostIds = pool.postIds,
                        latestObservedPostIds = pool.postIds,
                        lastCheckedAt = Instant.now().toString()
                    )
                    newPostIdsByPool[pool.id] = emptyList()
                } else {
                    val baselineSet = sub.baselinePostIds.toSet()
                    val newlyAddedIds = pool.postIds.filterNot { baselineSet.contains(it) }
                    newPostIdsByPool[pool.id] = newlyAddedIds
                    postIdsToFetch.addAll(newlyAddedIds)
                    updatedSub = sub.copy(
                        poolName = pool.name,
                        category = pool.category,
                        latestObservedPostIds = pool.postIds,
                        lastCheckedAt = Instant.now().toString()
                    )
                }
                val recentIds = pool.postIds.takeLast(10)
                recentPostIdsByPool[pool.id] = recentIds
                postIdsToFetch.addAll(recentIds)
                settingsRepo.updateFollowedPoolSubscription(updatedSub)
            }

            val postsById = mutableMapOf<Int, E621Post>()
            val allIds = postIdsToFetch.toList()
            for (start in allIds.indices step 75) {
                val chunk = allIds.subList(start, minOf(start + 75, allIds.size))
                var query = "id:${chunk.joinToString(",")}"
                if (settingsRepo.current.host == E621Host.E926) query += " rating:s"
                val fetchedPosts = api.fetchPosts(tags = query, page = 1, limit = chunk.size)
                for (p in fetchedPosts) postsById[p.id] = p
            }

            val newPostsMap = _uiState.value.newPostsByPoolId.toMutableMap()
            val recentPostsMap = _uiState.value.recentPostsByPoolId.toMutableMap()
            for (sub in settingsRepo.current.followedPools) {
                newPostsMap[sub.poolId] = newPostIdsByPool[sub.poolId].orEmpty().mapNotNull { postsById[it] }
                recentPostsMap[sub.poolId] = recentPostIdsByPool[sub.poolId].orEmpty().mapNotNull { postsById[it] }
            }

            _uiState.update {
                it.copy(
                    latestPoolsById = latestPools,
                    newPostsByPoolId = newPostsMap,
                    recentPostsByPoolId = recentPostsMap
                )
            }
        } catch (t: Throwable) {
            _uiState.update { it.copy(errorMessage = "Failed checking followed pools: ${t.message}") }
        } finally {
            _uiState.update { it.copy(isChecking = false, checkingStatusText = null) }
        }
    }

    fun checkSinglePool(poolId: Int) {
        viewModelScope.launch { checkSinglePoolSuspend(poolId) }
    }

    private suspend fun checkSinglePoolSuspend(poolId: Int) {
        val sub = settingsRepo.current.followedPools.firstOrNull { it.poolId == poolId } ?: return
        _uiState.update { it.copy(isChecking = true, checkingStatusText = "Checking \"${sub.formattedName}\"…") }
        try {
            val pool = api.fetchPool(poolId)
            val newlyAddedIds: List<Int>
            val updatedSub: FollowedPoolSubscription
            if (sub.baselinePostIds.isEmpty()) {
                newlyAddedIds = emptyList()
                updatedSub = sub.copy(
                    poolName = pool.name,
                    category = pool.category,
                    baselinePostIds = pool.postIds,
                    latestObservedPostIds = pool.postIds,
                    lastCheckedAt = Instant.now().toString()
                )
            } else {
                val baselineSet = sub.baselinePostIds.toSet()
                newlyAddedIds = pool.postIds.filterNot { baselineSet.contains(it) }
                updatedSub = sub.copy(
                    poolName = pool.name,
                    category = pool.category,
                    latestObservedPostIds = pool.postIds,
                    lastCheckedAt = Instant.now().toString()
                )
            }
            settingsRepo.updateFollowedPoolSubscription(updatedSub)

            val recentIds = pool.postIds.takeLast(12)
            val combinedIds = (newlyAddedIds + recentIds).distinct()
            val (newList, recentList) = if (combinedIds.isNotEmpty()) {
                var query = "id:${combinedIds.take(75).joinToString(",")}"
                if (settingsRepo.current.host == E621Host.E926) query += " rating:s"
                val fetched = api.fetchPosts(tags = query, page = 1, limit = 75).associateBy { it.id }
                newlyAddedIds.mapNotNull { fetched[it] } to recentIds.mapNotNull { fetched[it] }
            } else {
                emptyList<E621Post>() to emptyList()
            }

            _uiState.update {
                it.copy(
                    latestPoolsById = it.latestPoolsById + (pool.id to pool),
                    newPostsByPoolId = it.newPostsByPoolId + (pool.id to newList),
                    recentPostsByPoolId = it.recentPostsByPoolId + (pool.id to recentList)
                )
            }
        } catch (t: Throwable) {
            _uiState.update { it.copy(errorMessage = "Failed checking \"${sub.formattedName}\": ${t.message}") }
        } finally {
            _uiState.update { it.copy(isChecking = false, checkingStatusText = null) }
        }
    }

    fun followPool(pool: E621Pool) {
        val sub = settingsRepo.followPool(pool)
        _uiState.update {
            it.copy(
                latestPoolsById = it.latestPoolsById + (pool.id to pool),
                selectedPoolId = sub.poolId,
                poolSearchText = "",
                poolSearchResults = emptyList()
            )
        }
        viewModelScope.launch {
            checkSinglePoolSuspend(pool.id)
            if (_uiState.value.newPostsByPoolId[pool.id].orEmpty().isEmpty()) {
                _uiState.update { it.copy(feedFilter = FollowedFeedFilter.ALL_RECENT) }
            }
        }
    }

    fun followPoolById(poolId: Int) {
        viewModelScope.launch {
            try {
                val pool = api.fetchPool(poolId)
                followPool(pool)
            } catch (t: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not follow pool #$poolId: ${t.message}") }
            }
        }
    }

    fun unfollowPool(poolId: Int) {
        _uiState.update {
            it.copy(
                newPostsByPoolId = it.newPostsByPoolId - poolId,
                recentPostsByPoolId = it.recentPostsByPoolId - poolId,
                selectedPoolId = if (it.selectedPoolId == poolId) null else it.selectedPoolId
            )
        }
        settingsRepo.unfollowPool(poolId)
    }

    fun markPoolAsSeen(poolId: Int? = null) {
        val subs = settingsRepo.current.followedPools
        if (poolId != null) {
            val sub = subs.firstOrNull { it.poolId == poolId } ?: return
            val latestIds = _uiState.value.latestPoolsById[poolId]?.postIds ?: sub.latestObservedPostIds
            val updated = if (latestIds.isNotEmpty()) {
                sub.copy(baselinePostIds = latestIds, latestObservedPostIds = latestIds)
            } else sub
            settingsRepo.updateFollowedPoolSubscription(updated)
            _uiState.update { it.copy(newPostsByPoolId = it.newPostsByPoolId + (poolId to emptyList())) }
        } else {
            val nextMap = _uiState.value.newPostsByPoolId.toMutableMap()
            for (sub in subs) {
                val latestIds = _uiState.value.latestPoolsById[sub.poolId]?.postIds ?: sub.latestObservedPostIds
                val updated = if (latestIds.isNotEmpty()) {
                    sub.copy(baselinePostIds = latestIds, latestObservedPostIds = latestIds)
                } else sub
                settingsRepo.updateFollowedPoolSubscription(updated)
                nextMap[sub.poolId] = emptyList()
            }
            _uiState.update { it.copy(newPostsByPoolId = nextMap) }
        }
    }

    fun clearSinglePoolPost(postId: Int, poolId: Int) {
        val sub = settingsRepo.current.followedPools.firstOrNull { it.poolId == poolId } ?: return
        val nextBaseline = if (sub.baselinePostIds.contains(postId)) sub.baselinePostIds else sub.baselinePostIds + postId
        settingsRepo.updateFollowedPoolSubscription(sub.copy(baselinePostIds = nextBaseline))
        _uiState.update {
            val filtered = it.newPostsByPoolId[poolId].orEmpty().filterNot { p -> p.id == postId }
            it.copy(newPostsByPoolId = it.newPostsByPoolId + (poolId to filtered))
        }
    }

    fun rewindPoolBaselineToShowLastPagesAsNew(poolId: Int, count: Int = 4) {
        val sub = settingsRepo.current.followedPools.firstOrNull { it.poolId == poolId } ?: return
        val fullIds = _uiState.value.latestPoolsById[poolId]?.postIds ?: sub.latestObservedPostIds
        if (fullIds.isEmpty()) return

        val keepCount = maxOf(0, fullIds.size - count)
        val newBaseline = fullIds.take(keepCount)
        settingsRepo.updateFollowedPoolSubscription(
            sub.copy(baselinePostIds = newBaseline, latestObservedPostIds = fullIds)
        )
        val newIdsSet = fullIds.drop(keepCount).toSet()
        val recentPosts = _uiState.value.recentPostsByPoolId[poolId].orEmpty()
        _uiState.update {
            it.copy(
                newPostsByPoolId = it.newPostsByPoolId + (poolId to recentPosts.filter { p -> newIdsSet.contains(p.id) }),
                feedFilter = FollowedFeedFilter.NEW_ONLY
            )
        }
    }

    // MARK: - Quick Save Pool Pages in 000 Format

    fun resolvedPageFilename(
        post: E621Post,
        poolId: Int,
        fallbackIndex: Int = 1
    ): String {
        val info = _uiState.value.pagePosition(post.id, poolId, settingsRepo.current.followedPools)
        val pageNumber = info?.first ?: fallbackIndex
        val totalPages = info?.second ?: maxOf(pageNumber, 1)
        return settingsRepo.current.followedPoolFilenameStyle.formatFilename(
            pageNumber = pageNumber,
            totalPages = totalPages,
            postId = post.id,
            fileExtension = post.fileExtension
        )
    }

    fun quickSavePoolSection(
        subscription: FollowedPoolSubscription,
        posts: List<E621Post>,
        treeUriOverride: String? = null,
        onToast: (String) -> Unit
    ) {
        if (posts.isEmpty() || _uiState.value.savingPoolIds.contains(subscription.poolId)) return
        val effectiveTreeUri = treeUriOverride ?: subscription.assignedFolderPath

        _uiState.update {
            it.copy(
                savingPoolIds = it.savingPoolIds + subscription.poolId,
                savingProgressByPoolId = it.savingProgressByPoolId + (subscription.poolId to "0/${posts.size}")
            )
        }

        val items = posts.mapIndexed { idx, post ->
            post to resolvedPageFilename(post, subscription.poolId, fallbackIndex = idx + 1)
        }
        val subfolderFallback = if (effectiveTreeUri.isNullOrBlank()) {
            subscription.formattedName.replace(Regex("[/:\\\\?%*|\"<>]"), "_")
        } else null

        viewModelScope.launch {
            try {
                val maxConc = settingsRepo.current.maxConcurrentDownloads.coerceIn(1, 8)
                val semaphore = Semaphore(maxConc)
                var completed = 0
                var savedCount = 0
                val lock = Any()

                coroutineScope {
                    items.map { (post, filename) ->
                        async {
                            val ok = semaphore.withPermit {
                                val fileUrl = post.resolvedFileUrl ?: return@withPermit false
                                runCatching {
                                    val bytes = api.downloadMediaBytes(fileUrl)
                                    storage.saveBytesToTarget(
                                        bytes = bytes,
                                        filename = filename,
                                        treeUriString = effectiveTreeUri,
                                        subfolderName = subfolderFallback,
                                        skipIfExists = false
                                    )
                                    true
                                }.getOrDefault(false)
                            }
                            synchronized(lock) {
                                completed += 1
                                if (ok) savedCount += 1
                                _uiState.update {
                                    it.copy(
                                        savingProgressByPoolId = it.savingProgressByPoolId +
                                            (subscription.poolId to "$completed/${items.size}")
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }

                val firstFile = items.firstOrNull()?.second ?: ""
                val destName = if (!effectiveTreeUri.isNullOrBlank()) {
                    settingsRepo.resolveTreeUriDisplayName(effectiveTreeUri)
                } else {
                    "Downloads/E621Browser/${subfolderFallback ?: ""}"
                }
                onToast("Saved $savedCount page${if (savedCount == 1) "" else "s"} ($firstFile…) to $destName")
            } finally {
                _uiState.update {
                    it.copy(
                        savingPoolIds = it.savingPoolIds - subscription.poolId,
                        savingProgressByPoolId = it.savingProgressByPoolId - subscription.poolId
                    )
                }
            }
        }
    }

    fun quickSaveSinglePoolPage(
        post: E621Post,
        subscription: FollowedPoolSubscription,
        treeUriOverride: String? = null,
        onToast: (String) -> Unit
    ) {
        val fileUrl = post.resolvedFileUrl ?: run {
            onToast("No downloadable file URL for post #${post.id}")
            return
        }
        val effectiveTreeUri = treeUriOverride ?: subscription.assignedFolderPath
        val subfolderFallback = if (effectiveTreeUri.isNullOrBlank()) {
            subscription.formattedName.replace(Regex("[/:\\\\?%*|\"<>]"), "_")
        } else null
        val filename = resolvedPageFilename(post, subscription.poolId)

        viewModelScope.launch {
            try {
                val bytes = api.downloadMediaBytes(fileUrl)
                storage.saveBytesToTarget(
                    bytes = bytes,
                    filename = filename,
                    treeUriString = effectiveTreeUri,
                    subfolderName = subfolderFallback,
                    skipIfExists = false
                )
                val destName = if (!effectiveTreeUri.isNullOrBlank()) {
                    settingsRepo.resolveTreeUriDisplayName(effectiveTreeUri)
                } else {
                    "Downloads/E621Browser/${subfolderFallback ?: ""}"
                }
                onToast("Saved $filename to $destName")
            } catch (t: Throwable) {
                onToast("Download failed: ${t.message}")
            }
        }
    }
}
