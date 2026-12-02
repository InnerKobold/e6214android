package com.evanlands.e621browser.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evanlands.e621browser.E621Application
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.model.BrowseLayoutMode
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PostRatingFilter
import com.evanlands.e621browser.data.model.PostSortOrder
import com.evanlands.e621browser.data.storage.SaveResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppDestination {
    data object Browse : AppDestination
    data object Favorites : AppDestination
    data object FollowedTags : AppDestination
    data object Pools : AppDestination
    data object FollowedPools : AppDestination
    data object PoolDownloader : AppDestination
    data object MassDownloader : AppDestination
    data class SavedSearch(val query: String) : AppDestination
}

enum class GridDensity(val label: String) {
    COMPACT("Dense"),
    MEDIUM("Normal"),
    LARGE("Large");

    companion object {
        fun fromName(raw: String?): GridDensity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

data class FullscreenViewerContext(
    val posts: List<E621Post>,
    val currentIndex: Int = 0,
    val title: String? = null,
    val isPoolContext: Boolean = false,
    val pageNumberOffset: Int = 0,
    val totalCountOverride: Int? = null
) {
    val currentPost: E621Post?
        get() = posts.getOrNull(currentIndex.coerceIn(0, (posts.size - 1).coerceAtLeast(0)))
}

data class BrowserUiState(
    val destination: AppDestination = AppDestination.Browse,
    val searchText: String = "",
    val ratingFilter: PostRatingFilter = PostRatingFilter.ALL,
    val sortOrder: PostSortOrder = PostSortOrder.NEWEST,
    val layoutMode: BrowseLayoutMode = BrowseLayoutMode.GRID,
    val currentPage: Int = 1,
    val gridDensity: GridDensity = GridDensity.MEDIUM,
    val posts: List<E621Post> = emptyList(),
    val selectedPost: E621Post? = null,
    val isInspectorOpen: Boolean = true,
    val isCoverDetailOpen: Boolean = false,
    val quickLookPost: E621Post? = null,
    val fullscreenContext: FullscreenViewerContext? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusToast: String? = null,
    val autocompleteSuggestions: List<AutocompleteTag> = emptyList(),
    val loadedPools: Map<Int, E621Pool> = emptyMap(),
    val favoritingPostIds: Set<Int> = emptySet(),
    val isDownloading: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showUpdatesSheet: Boolean = false,
    val requestedPoolIdToOpen: Int? = null,
    val requestedTagToFollow: String? = null,
    val requestedPoolToFollow: E621Pool? = null,
    val requestedPoolIdToFollow: Int? = null,
    val requestedPoolForDownloader: E621Pool? = null,
    val requestedPoolIdForDownloader: Int? = null
) {
    val fullscreenPost: E621Post?
        get() = fullscreenContext?.currentPost

    val selectedPostIndex: Int?
        get() {
            val current = selectedPost ?: return null
            val idx = posts.indexOfFirst { it.id == current.id }
            return if (idx >= 0) idx else null
        }

    fun effectiveQuery(host: E621Host, username: String): String {
        val parts = mutableListOf<String>()
        if (destination is AppDestination.Favorites) {
            val user = username.trim()
            if (user.isNotEmpty()) parts.add("fav:$user")
        }
        val trimmed = searchText.trim()
        if (trimmed.isNotEmpty()) parts.add(trimmed)

        if (host == E621Host.E926) {
            if (!trimmed.contains("rating:")) parts.add("rating:s")
        } else {
            val ratingTag = ratingFilter.tagQuery
            if (ratingTag != null && !trimmed.contains("rating:")) parts.add(ratingTag)
        }

        val sortTag = sortOrder.tagQuery
        if (sortTag != null && !trimmed.contains("order:")) parts.add(sortTag)

        return parts.joinToString(" ")
    }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as E621Application
    private val settingsRepo = app.settingsRepository
    private val api = app.apiClient
    private val storage = app.mediaStorageManager

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            sortOrder = settingsRepo.current.defaultSortOrder,
            ratingFilter = settingsRepo.current.ratingFilter,
            layoutMode = settingsRepo.current.layoutMode,
            gridDensity = settingsRepo.current.gridDensity,
            isInspectorOpen = settingsRepo.current.isInspectorOpen
        )
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var autocompleteJob: Job? = null
    private var toastJob: Job? = null
    private var hasPerformedInitialLoad = false

    fun ensureInitialLoad() {
        if (hasPerformedInitialLoad) return
        hasPerformedInitialLoad = true
        loadPosts(resetPage = true)
    }

    fun navigateTo(destination: AppDestination) {
        val currentDest = _uiState.value.destination
        if (currentDest == destination) return
        _uiState.update { it.copy(destination = destination, isCoverDetailOpen = false) }
        when (destination) {
            AppDestination.Browse -> {
                _uiState.update {
                    if (it.sortOrder.favoritesOnly) {
                        it.copy(sortOrder = settingsRepo.current.defaultSortOrder)
                    } else {
                        it
                    }
                }
                loadPosts(resetPage = true)
            }
            AppDestination.Favorites -> {
                _uiState.update {
                    it.copy(
                        searchText = "",
                        autocompleteSuggestions = emptyList(),
                        sortOrder = PostSortOrder.RECENTLY_FAVORITED
                    )
                }
                loadPosts(resetPage = true)
            }
            is AppDestination.SavedSearch -> {
                _uiState.update {
                    it.copy(
                        searchText = destination.query,
                        autocompleteSuggestions = emptyList(),
                        sortOrder = if (it.sortOrder.favoritesOnly) settingsRepo.current.defaultSortOrder else it.sortOrder
                    )
                }
                loadPosts(resetPage = true)
            }
            else -> Unit
        }
    }

    fun setSearchText(value: String) {
        _uiState.update { it.copy(searchText = value) }
        updateAutocomplete(value)
    }

    fun setRatingFilter(filter: PostRatingFilter) {
        settingsRepo.setRatingFilter(filter)
        _uiState.update { it.copy(ratingFilter = filter) }
        performSearch()
    }

    fun setSortOrder(order: PostSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
        performSearch()
    }

    fun setLayoutMode(mode: BrowseLayoutMode) {
        settingsRepo.setLayoutMode(mode)
        _uiState.update { it.copy(layoutMode = mode) }
    }

    fun cycleGridDensity() {
        val next = when (_uiState.value.gridDensity) {
            GridDensity.COMPACT -> GridDensity.MEDIUM
            GridDensity.MEDIUM -> GridDensity.LARGE
            GridDensity.LARGE -> GridDensity.COMPACT
        }
        settingsRepo.setGridDensity(next)
        _uiState.update { it.copy(gridDensity = next) }
    }

    fun toggleInspector() {
        val next = !_uiState.value.isInspectorOpen
        settingsRepo.setInspectorOpen(next)
        _uiState.update { it.copy(isInspectorOpen = next) }
    }

    fun setSettingsSheetOpen(open: Boolean, tabIndex: Int? = null) {
        if (tabIndex != null) settingsRepo.setSelectedSettingsTab(tabIndex)
        _uiState.update { it.copy(showSettingsSheet = open) }
    }

    fun setUpdatesSheetOpen(open: Boolean) {
        _uiState.update { it.copy(showUpdatesSheet = open) }
    }

    fun selectPost(
        post: E621Post,
        openCoverDetail: Boolean = false,
        openInspector: Boolean = false
    ) {
        if (openInspector) settingsRepo.setInspectorOpen(true)
        _uiState.update {
            it.copy(
                selectedPost = post,
                isInspectorOpen = if (openInspector) true else it.isInspectorOpen,
                isCoverDetailOpen = openCoverDetail
            )
        }
    }

    fun closeCoverDetail() {
        _uiState.update { it.copy(isCoverDetailOpen = false) }
    }

    fun openQuickLook(post: E621Post?) {
        _uiState.update { it.copy(quickLookPost = post) }
    }

    fun openFullscreen(
        posts: List<E621Post>,
        initialPost: E621Post,
        title: String? = null,
        isPoolContext: Boolean = false,
        pageNumberOffset: Int = 0,
        totalCountOverride: Int? = null
    ) {
        val resolvedPosts = if (posts.any { it.id == initialPost.id }) {
            posts
        } else {
            listOf(initialPost) + posts
        }
        val initialIndex = resolvedPosts.indexOfFirst { it.id == initialPost.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                selectedPost = initialPost,
                fullscreenContext = FullscreenViewerContext(
                    posts = resolvedPosts,
                    currentIndex = initialIndex,
                    title = title,
                    isPoolContext = isPoolContext,
                    pageNumberOffset = pageNumberOffset,
                    totalCountOverride = totalCountOverride
                )
            )
        }
    }

    fun openFullscreen(post: E621Post?) {
        if (post == null) {
            closeFullscreen()
            return
        }
        val existingPosts = _uiState.value.posts
        openFullscreen(posts = existingPosts, initialPost = post)
    }

    fun closeFullscreen() {
        _uiState.update { it.copy(fullscreenContext = null) }
    }

    fun onFullscreenPageChanged(index: Int) {
        _uiState.update { state ->
            val ctx = state.fullscreenContext ?: return@update state
            if (ctx.posts.isEmpty()) return@update state
            val clamped = index.coerceIn(0, ctx.posts.lastIndex)
            val currentPost = ctx.posts[clamped]
            if (ctx.currentIndex == clamped && state.selectedPost?.id == currentPost.id) {
                return@update state
            }
            state.copy(
                selectedPost = currentPost,
                fullscreenContext = ctx.copy(currentIndex = clamped)
            )
        }
    }

    fun stepFullscreen(delta: Int) {
        _uiState.update { state ->
            val ctx = state.fullscreenContext ?: return@update state
            if (ctx.posts.isEmpty()) return@update state
            val nextIdx = (ctx.currentIndex + delta).coerceIn(0, ctx.posts.lastIndex)
            val nextPost = ctx.posts[nextIdx]
            state.copy(
                selectedPost = nextPost,
                fullscreenContext = ctx.copy(currentIndex = nextIdx)
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun performSearch() {
        _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
        loadPosts(resetPage = true)
    }

    fun searchForTag(tag: String) {
        _uiState.update {
            it.copy(
                destination = AppDestination.Browse,
                searchText = tag,
                sortOrder = if (it.sortOrder.favoritesOnly) settingsRepo.current.defaultSortOrder else it.sortOrder,
                autocompleteSuggestions = emptyList(),
                isCoverDetailOpen = false,
                fullscreenContext = null
            )
        }
        loadPosts(resetPage = true)
    }

    fun appendTagToSearch(tag: String, negated: Boolean = false) {
        val token = if (negated) "-$tag" else tag
        val tokens = _uiState.value.searchText.split(" ").filter { it.isNotEmpty() }
        val updated = if (tokens.contains(token)) tokens else tokens + token
        _uiState.update {
            it.copy(
                destination = AppDestination.Browse,
                searchText = updated.joinToString(" "),
                sortOrder = if (it.sortOrder.favoritesOnly) settingsRepo.current.defaultSortOrder else it.sortOrder,
                autocompleteSuggestions = emptyList(),
                isCoverDetailOpen = false,
                fullscreenContext = null
            )
        }
        loadPosts(resetPage = true)
    }

    private fun updateAutocomplete(fullInput: String) {
        autocompleteJob?.cancel()
        val tokens = fullInput.split(" ")
        val lastToken = tokens.lastOrNull() ?: run {
            _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
            return
        }
        var prefix = lastToken
        if (prefix.startsWith("-") || prefix.startsWith("~")) {
            prefix = prefix.drop(1)
        }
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
        val tokens = _uiState.value.searchText.split(" ").toMutableList()
        val nextText = if (tokens.isEmpty()) {
            tag.name + " "
        } else {
            val last = tokens.removeAt(tokens.lastIndex)
            val prefixSymbol = when {
                last.startsWith("-") -> "-"
                last.startsWith("~") -> "~"
                else -> ""
            }
            tokens.add(prefixSymbol + tag.name)
            tokens.joinToString(" ") + " "
        }
        _uiState.update { it.copy(searchText = nextText, autocompleteSuggestions = emptyList()) }
    }

    fun dismissAutocomplete() {
        _uiState.update { it.copy(autocompleteSuggestions = emptyList()) }
    }

    fun loadPosts(resetPage: Boolean = false) {
        fetchJob?.cancel()
        val nextPage = if (resetPage) 1 else _uiState.value.currentPage
        val settings = settingsRepo.current
        if (_uiState.value.destination is AppDestination.Favorites && !settings.hasCredentials) {
            _uiState.update {
                it.copy(
                    currentPage = nextPage,
                    posts = emptyList(),
                    selectedPost = null,
                    isLoading = false,
                    errorMessage = "Enter your e621 Username and API Key in Settings to browse your Favorites."
                )
            }
            return
        }

        _uiState.update { it.copy(currentPage = nextPage, isLoading = true, errorMessage = null) }
        val stateSnapshot = _uiState.value
        val query = stateSnapshot.effectiveQuery(settings.host, settings.username)
        val limit = settings.postsPerPage
        val useFavoritesEndpoint = stateSnapshot.destination is AppDestination.Favorites &&
            stateSnapshot.sortOrder == PostSortOrder.RECENTLY_FAVORITED &&
            stateSnapshot.searchText.trim().isEmpty()

        fetchJob = viewModelScope.launch {
            try {
                val rawFetched = if (useFavoritesEndpoint) {
                    api.fetchFavorites(page = nextPage, limit = limit)
                } else {
                    api.fetchPosts(tags = query, page = nextPage, limit = limit)
                }
                val fetched = if (useFavoritesEndpoint) {
                    rawFetched.filter { post ->
                        if (settings.host == E621Host.E926) {
                            post.rating.equals("s", ignoreCase = true)
                        } else {
                            stateSnapshot.ratingFilter.matches(post.rating)
                        }
                    }
                } else {
                    rawFetched
                }
                _uiState.update { state ->
                    val currentSel = state.selectedPost
                    val nextSelected = if (currentSel != null) {
                        fetched.firstOrNull { it.id == currentSel.id } ?: fetched.firstOrNull()
                    } else {
                        fetched.firstOrNull()
                    }
                    val updatedQuickLook = state.quickLookPost?.let { ql ->
                        fetched.firstOrNull { it.id == ql.id } ?: ql
                    }
                    state.copy(
                        posts = fetched,
                        selectedPost = nextSelected,
                        quickLookPost = updatedQuickLook,
                        isLoading = false
                    )
                }
            } catch (t: Throwable) {
                _uiState.update { it.copy(errorMessage = t.message ?: "Failed to load posts", isLoading = false) }
            }
        }
    }

    fun nextPage() {
        val state = _uiState.value
        if (state.isLoading || state.posts.isEmpty()) return
        _uiState.update { it.copy(currentPage = it.currentPage + 1) }
        loadPosts(resetPage = false)
    }

    fun previousPage() {
        val state = _uiState.value
        if (state.isLoading || state.currentPage <= 1) return
        _uiState.update { it.copy(currentPage = it.currentPage - 1) }
        loadPosts(resetPage = false)
    }

    fun selectNextPost() {
        val fsCtx = _uiState.value.fullscreenContext
        if (fsCtx != null) {
            stepFullscreen(1)
            return
        }
        val posts = _uiState.value.posts
        if (posts.isEmpty()) return
        val current = _uiState.value.selectedPost
        val idx = if (current != null) posts.indexOfFirst { it.id == current.id } else -1
        val next = if (idx >= 0 && idx + 1 < posts.size) posts[idx + 1] else posts.first()
        _uiState.update {
            it.copy(
                selectedPost = next,
                quickLookPost = if (it.quickLookPost != null) next else null
            )
        }
    }

    fun selectPreviousPost() {
        val fsCtx = _uiState.value.fullscreenContext
        if (fsCtx != null) {
            stepFullscreen(-1)
            return
        }
        val posts = _uiState.value.posts
        if (posts.isEmpty()) return
        val current = _uiState.value.selectedPost
        val idx = if (current != null) posts.indexOfFirst { it.id == current.id } else -1
        val prev = if (idx > 0) posts[idx - 1] else posts.last()
        _uiState.update {
            it.copy(
                selectedPost = prev,
                quickLookPost = if (it.quickLookPost != null) prev else null
            )
        }
    }

    // MARK: - Favoriting

    fun toggleFavorite(post: E621Post) {
        if (_uiState.value.favoritingPostIds.contains(post.id)) return
        if (!settingsRepo.current.hasCredentials) {
            showToast("Set your e621 Username & API Key in Settings to favorite posts.")
            setSettingsSheetOpen(true, tabIndex = 0)
            return
        }

        val targetState = !post.isFavorited
        val delta = if (targetState) 1 else -1
        _uiState.update { it.copy(favoritingPostIds = it.favoritingPostIds + post.id) }
        updatePostInState(post.id, targetState, delta)

        viewModelScope.launch {
            try {
                if (targetState) {
                    val updated = api.addFavorite(post.id)
                    if (updated != null) {
                        replacePostInState(updated.copy(isFavorited = true))
                    }
                    showToast("Added post #${post.id} to favorites ♥")
                } else {
                    api.removeFavorite(post.id)
                    showToast("Removed post #${post.id} from favorites")
                }
            } catch (t: Throwable) {
                updatePostInState(post.id, !targetState, -delta)
                _uiState.update { it.copy(errorMessage = t.message) }
            } finally {
                _uiState.update { it.copy(favoritingPostIds = it.favoritingPostIds - post.id) }
            }
        }
    }

    private fun updatePostInState(id: Int, isFavorited: BoolFlag, favDelta: Int) {
        _uiState.update { state ->
            fun patch(p: E621Post): E621Post =
                if (p.id == id) p.copy(isFavorited = isFavorited, favCount = maxOf(0, p.favCount + favDelta)) else p

            state.copy(
                posts = state.posts.map(::patch),
                selectedPost = state.selectedPost?.let(::patch),
                quickLookPost = state.quickLookPost?.let(::patch),
                fullscreenContext = state.fullscreenContext?.let { ctx ->
                    ctx.copy(posts = ctx.posts.map(::patch))
                }
            )
        }
    }

    private fun replacePostInState(updated: E621Post) {
        _uiState.update { state ->
            state.copy(
                posts = state.posts.map { if (it.id == updated.id) updated else it },
                selectedPost = if (state.selectedPost?.id == updated.id) updated else state.selectedPost,
                quickLookPost = if (state.quickLookPost?.id == updated.id) updated else state.quickLookPost,
                fullscreenContext = state.fullscreenContext?.let { ctx ->
                    ctx.copy(posts = ctx.posts.map { if (it.id == updated.id) updated else it })
                }
            )
        }
    }

    // MARK: - Relationships & Pools

    fun loadPostById(id: Int) {
        val state = _uiState.value
        val existingInFullscreen = state.fullscreenContext?.posts?.indexOfFirst { it.id == id } ?: -1
        if (existingInFullscreen >= 0 && state.fullscreenContext != null) {
            onFullscreenPageChanged(existingInFullscreen)
            return
        }
        val existing = state.posts.firstOrNull { it.id == id }
        if (existing != null) {
            val shouldOpenInspector = state.fullscreenContext == null
            if (shouldOpenInspector) settingsRepo.setInspectorOpen(true)
            _uiState.update { current ->
                current.copy(
                    selectedPost = existing,
                    isInspectorOpen = if (shouldOpenInspector) true else current.isInspectorOpen,
                    fullscreenContext = current.fullscreenContext?.let { ctx ->
                        val nextPosts = ctx.posts + existing
                        ctx.copy(posts = nextPosts, currentIndex = nextPosts.lastIndex)
                    }
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val post = api.fetchPost(id)
                _uiState.update { current ->
                    val shouldOpenInspector = current.fullscreenContext == null
                    if (shouldOpenInspector) settingsRepo.setInspectorOpen(true)
                    current.copy(
                        selectedPost = post,
                        isInspectorOpen = if (shouldOpenInspector) true else current.isInspectorOpen,
                        fullscreenContext = current.fullscreenContext?.let { ctx ->
                            val existingIdx = ctx.posts.indexOfFirst { it.id == post.id }
                            if (existingIdx >= 0) {
                                ctx.copy(currentIndex = existingIdx)
                            } else {
                                val nextPosts = ctx.posts + post
                                ctx.copy(posts = nextPosts, currentIndex = nextPosts.lastIndex)
                            }
                        }
                    )
                }
            } catch (t: Throwable) {
                showToast("Failed to load post #$id: ${t.message}")
            }
        }
    }

    fun fetchPoolIfNeeded(poolId: Int) {
        if (_uiState.value.loadedPools.containsKey(poolId)) return
        viewModelScope.launch {
            runCatching { api.fetchPool(poolId) }.onSuccess { pool ->
                _uiState.update { it.copy(loadedPools = it.loadedPools + (poolId to pool)) }
            }
        }
    }

    fun openPoolInBrowser(poolId: Int) {
        _uiState.update {
            it.copy(
                requestedPoolIdToOpen = poolId,
                destination = AppDestination.Pools,
                isCoverDetailOpen = false,
                fullscreenContext = null
            )
        }
    }

    fun clearRequestedPoolIdToOpen() {
        _uiState.update { it.copy(requestedPoolIdToOpen = null) }
    }

    fun openPoolInDownloader(pool: E621Pool) {
        _uiState.update {
            it.copy(
                requestedPoolForDownloader = pool,
                destination = AppDestination.PoolDownloader,
                isCoverDetailOpen = false,
                fullscreenContext = null
            )
        }
    }

    fun openPoolIdInDownloader(poolId: Int) {
        val loaded = _uiState.value.loadedPools[poolId]
        if (loaded != null) {
            openPoolInDownloader(loaded)
        } else {
            _uiState.update {
                it.copy(
                    requestedPoolIdForDownloader = poolId,
                    destination = AppDestination.PoolDownloader,
                    isCoverDetailOpen = false,
                    fullscreenContext = null
                )
            }
        }
    }

    fun clearRequestedPoolForDownloader() {
        _uiState.update { it.copy(requestedPoolForDownloader = null, requestedPoolIdForDownloader = null) }
    }

    fun toggleFollowTag(tagQuery: String) {
        val trimmed = tagQuery.trim()
        if (trimmed.isEmpty()) return
        if (settingsRepo.isFollowingTag(trimmed)) {
            settingsRepo.unfollowTag(trimmed)
            showToast("Unfollowed \"$trimmed\"")
        } else {
            _uiState.update { it.copy(requestedTagToFollow = trimmed) }
            showToast("Following upload history for \"$trimmed\"")
        }
    }

    fun clearRequestedTagToFollow() {
        _uiState.update { it.copy(requestedTagToFollow = null) }
    }

    fun toggleFollowPool(pool: E621Pool) {
        if (settingsRepo.isFollowingPool(pool.id)) {
            settingsRepo.unfollowPool(pool.id)
            showToast("Unfollowed pool \"${pool.formattedName}\"")
        } else {
            _uiState.update { it.copy(requestedPoolToFollow = pool) }
            showToast("Following pool \"${pool.formattedName}\"")
        }
    }

    fun toggleFollowPoolById(poolId: Int) {
        val loaded = _uiState.value.loadedPools[poolId]
        if (loaded != null) {
            toggleFollowPool(loaded)
        } else if (settingsRepo.isFollowingPool(poolId)) {
            settingsRepo.unfollowPool(poolId)
            showToast("Unfollowed pool #$poolId")
        } else {
            _uiState.update { it.copy(requestedPoolIdToFollow = poolId) }
            showToast("Following pool #$poolId")
        }
    }

    fun clearRequestedPoolToFollow() {
        _uiState.update { it.copy(requestedPoolToFollow = null, requestedPoolIdToFollow = null) }
    }

    // MARK: - Downloading

    fun quickSavePost(post: E621Post) {
        val fileUrl = post.resolvedFileUrl ?: run {
            showToast("No downloadable file URL for post #${post.id}")
            return
        }
        val filename = settingsRepo.current.formattedFilename(post)
        val treeUri = settingsRepo.current.downloadDirectoryUri
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true) }
            try {
                val bytes = api.downloadMediaBytes(fileUrl)
                val res = storage.saveBytesToTarget(
                    bytes = bytes,
                    filename = filename,
                    treeUriString = treeUri,
                    subfolderName = null,
                    skipIfExists = false
                )
                when (res) {
                    is SaveResult.Saved -> showToast("Saved $filename to ${res.locationDescription}")
                    is SaveResult.SkippedExists -> showToast("$filename already exists")
                }
            } catch (t: Throwable) {
                showToast("Download failed: ${t.message}")
            } finally {
                _uiState.update { it.copy(isDownloading = false) }
            }
        }
    }

    fun savePostToUri(post: E621Post, destinationUri: Uri) {
        val fileUrl = post.resolvedFileUrl ?: run {
            showToast("No downloadable file URL for post #${post.id}")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true) }
            try {
                val bytes = api.downloadMediaBytes(fileUrl)
                storage.saveBytesToDocumentUri(bytes, destinationUri)
                showToast("Saved ${settingsRepo.current.formattedFilename(post)}")
            } catch (t: Throwable) {
                showToast("Save failed: ${t.message}")
            } finally {
                _uiState.update { it.copy(isDownloading = false) }
            }
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(statusToast = message) }
        toastJob = viewModelScope.launch {
            delay(3000)
            if (_uiState.value.statusToast == message) {
                _uiState.update { it.copy(statusToast = null) }
            }
        }
    }
}

private typealias BoolFlag = Boolean
