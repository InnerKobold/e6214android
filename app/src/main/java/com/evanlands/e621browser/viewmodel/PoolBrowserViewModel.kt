package com.evanlands.e621browser.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PoolCategoryFilter
import com.evanlands.e621browser.data.model.PoolSortOrder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.ceil

data class PoolBrowserUiState(
    val searchText: String = "",
    val categoryFilter: PoolCategoryFilter = PoolCategoryFilter.ALL,
    val sortOrder: PoolSortOrder = PoolSortOrder.UPDATED_AT,
    val currentPage: Int = 1,
    val pools: List<E621Pool> = emptyList(),
    val coverPostsByPoolId: Map<Int, E621Post> = emptyMap(),
    val isLoadingPools: Boolean = false,
    val errorMessage: String? = null,
    val activePool: E621Pool? = null,
    val activePoolPosts: List<E621Post> = emptyList(),
    val activePoolPage: Int = 1,
    val isLoadingPoolPosts: Boolean = false
) {
    val totalActivePoolPages: Int
        get() {
            val pool = activePool ?: return 1
            return maxOf(1, ceil(pool.postIds.size / 75.0).toInt())
        }
}

class PoolBrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val api = app.apiClient

    private val _uiState = MutableStateFlow(PoolBrowserUiState())
    val uiState: StateFlow<PoolBrowserUiState> = _uiState.asStateFlow()

    private var hasLoadedInitially = false
    private var fetchPoolsJob: Job? = null
    private var fetchPoolPostsJob: Job? = null

    fun ensureInitialLoad() {
        if (hasLoadedInitially) return
        hasLoadedInitially = true
        loadPools(resetPage = true)
    }

    fun setSearchText(value: String) {
        _uiState.update { it.copy(searchText = value) }
    }

    fun setCategoryFilter(filter: PoolCategoryFilter) {
        _uiState.update { it.copy(categoryFilter = filter) }
        performSearch()
    }

    fun setSortOrder(order: PoolSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
        performSearch()
    }

    fun performSearch() {
        _uiState.update { it.copy(activePool = null) }
        loadPools(resetPage = true)
    }

    fun loadPools(resetPage: Boolean = false) {
        fetchPoolsJob?.cancel()
        val page = if (resetPage) 1 else _uiState.value.currentPage
        val state = _uiState.value
        _uiState.update { it.copy(currentPage = page, isLoadingPools = true, errorMessage = null) }

        fetchPoolsJob = viewModelScope.launch {
            try {
                val fetchedPools = api.fetchPools(
                    nameQuery = state.searchText,
                    category = state.categoryFilter,
                    order = state.sortOrder,
                    page = page,
                    limit = 36
                )
                _uiState.update { it.copy(pools = fetchedPools, isLoadingPools = false) }
                loadCoverThumbnails(fetchedPools)
            } catch (t: Throwable) {
                _uiState.update { it.copy(errorMessage = t.message, isLoadingPools = false) }
            }
        }
    }

    private suspend fun loadCoverThumbnails(poolList: List<E621Pool>) {
        val currentCovers = _uiState.value.coverPostsByPoolId
        val postIdToPoolIds = mutableMapOf<Int, MutableList<Int>>()
        for (pool in poolList) {
            if (!currentCovers.containsKey(pool.id)) {
                val firstId = pool.postIds.firstOrNull() ?: continue
                postIdToPoolIds.getOrPut(firstId) { mutableListOf() }.add(pool.id)
            }
        }
        val neededIds = postIdToPoolIds.keys.toList()
        if (neededIds.isEmpty()) return

        runCatching {
            val fetched = api.fetchPosts(
                tags = "id:${neededIds.joinToString(",")}",
                page = 1,
                limit = neededIds.size
            )
            val updated = _uiState.value.coverPostsByPoolId.toMutableMap()
            for (post in fetched) {
                postIdToPoolIds[post.id]?.forEach { poolId -> updated[poolId] = post }
            }
            _uiState.update { it.copy(coverPostsByPoolId = updated) }
        }
    }

    fun nextPage() {
        val state = _uiState.value
        if (state.isLoadingPools || state.pools.isEmpty()) return
        _uiState.update { it.copy(currentPage = it.currentPage + 1) }
        loadPools(resetPage = false)
    }

    fun previousPage() {
        val state = _uiState.value
        if (state.isLoadingPools || state.currentPage <= 1) return
        _uiState.update { it.copy(currentPage = it.currentPage - 1) }
        loadPools(resetPage = false)
    }

    // MARK: - Pool Reader

    fun openPool(pool: E621Pool) {
        _uiState.update { it.copy(activePool = pool, activePoolPage = 1, activePoolPosts = emptyList()) }
        loadActivePoolPosts()
    }

    fun openPoolById(poolId: Int) {
        val existing = _uiState.value.pools.firstOrNull { it.id == poolId }
        if (existing != null) {
            openPool(existing)
            return
        }
        _uiState.update { it.copy(isLoadingPoolPosts = true) }
        viewModelScope.launch {
            try {
                val pool = api.fetchPool(poolId)
                openPool(pool)
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Failed to load pool #$poolId: ${t.message}",
                        isLoadingPoolPosts = false
                    )
                }
            }
        }
    }

    fun closeActivePool() {
        fetchPoolPostsJob?.cancel()
        _uiState.update { it.copy(activePool = null, activePoolPosts = emptyList()) }
    }

    fun loadActivePoolPosts() {
        val pool = _uiState.value.activePool ?: return
        fetchPoolPostsJob?.cancel()
        val allIds = pool.postIds
        if (allIds.isEmpty()) {
            _uiState.update { it.copy(activePoolPosts = emptyList(), isLoadingPoolPosts = false) }
            return
        }
        val page = _uiState.value.activePoolPage
        val startIndex = maxOf(0, (page - 1) * 75)
        if (startIndex >= allIds.size) return
        val endIndex = minOf(allIds.size, startIndex + 75)
        val pagePostIds = allIds.subList(startIndex, endIndex)

        _uiState.update { it.copy(isLoadingPoolPosts = true, errorMessage = null) }
        fetchPoolPostsJob = viewModelScope.launch {
            try {
                val fetched = api.fetchPosts(
                    tags = "id:${pagePostIds.joinToString(",")}",
                    page = 1,
                    limit = pagePostIds.size
                )
                val orderMap = pagePostIds.withIndex().associate { it.value to it.index }
                val sorted = fetched.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
                _uiState.update { it.copy(activePoolPosts = sorted, isLoadingPoolPosts = false) }
            } catch (t: Throwable) {
                _uiState.update { it.copy(errorMessage = t.message, isLoadingPoolPosts = false) }
            }
        }
    }

    fun nextActivePoolPage() {
        val state = _uiState.value
        if (state.isLoadingPoolPosts || state.activePoolPage >= state.totalActivePoolPages) return
        _uiState.update { it.copy(activePoolPage = it.activePoolPage + 1) }
        loadActivePoolPosts()
    }

    fun previousActivePoolPage() {
        val state = _uiState.value
        if (state.isLoadingPoolPosts || state.activePoolPage <= 1) return
        _uiState.update { it.copy(activePoolPage = it.activePoolPage - 1) }
        loadActivePoolPosts()
    }
}
