package com.evanlands.e621browser.data.storage

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.evanlands.e621browser.BuildConfig
import com.evanlands.e621browser.data.model.BrowseLayoutMode
import com.evanlands.e621browser.data.model.DataImportMode
import com.evanlands.e621browser.data.model.DataImportSummary
import com.evanlands.e621browser.data.model.E621Host
import com.evanlands.e621browser.data.model.E621JsonParser
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.E621UserDataBackup
import com.evanlands.e621browser.data.model.FilenameFormatPreset
import com.evanlands.e621browser.data.model.FollowedPoolFilenameStyle
import com.evanlands.e621browser.data.model.FollowedPoolSubscription
import com.evanlands.e621browser.data.model.FollowedTagSubscription
import com.evanlands.e621browser.data.model.PostRatingFilter
import com.evanlands.e621browser.data.model.PostSortOrder
import com.evanlands.e621browser.data.model.TagBlacklistMatcher
import com.evanlands.e621browser.viewmodel.GridDensity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.Locale

data class AppSettingsState(
    val username: String = "",
    val apiKey: String = "",
    val host: E621Host = E621Host.E621,
    val postsPerPage: Int = 75,
    val defaultSortOrder: PostSortOrder = PostSortOrder.NEWEST,
    val useSampleForViewing: Boolean = true,
    val muteVideosByDefault: Boolean = true,
    val playVideoOnHover: Boolean = true,
    val muteHoverVideoPreview: Boolean = true,
    val autoplayGifsInThumbnails: Boolean = true,
    val downloadDirectoryUri: String = "",
    val downloadDirectoryDisplayName: String = "Downloads/E621Browser (Default)",
    val filenamePreset: FilenameFormatPreset = FilenameFormatPreset.MD5,
    val customFilenameTemplate: String = "{md5}",
    val createSubfolderForBatch: Boolean = false,
    val skipExistingFiles: Boolean = true,
    val maxConcurrentDownloads: Int = 4,
    val savedSearches: List<String> = listOf("order:rank", "order:favcount rating:s", "animated"),
    val followedTags: List<FollowedTagSubscription> = emptyList(),
    val followedPools: List<FollowedPoolSubscription> = emptyList(),
    val followedPoolFilenameStyle: FollowedPoolFilenameStyle = FollowedPoolFilenameStyle.PAGE_NUMBER_ONLY,
    val showNotifications: Boolean = true,
    val enableBackgroundMonitoring: Boolean = true,
    val backgroundCheckIntervalMinutes: Int = 15,
    val autoCheckUpdatesOnLaunch: Boolean = true,
    val skippedUpdateVersion: String = "",
    val isInspectorOpen: Boolean = true,
    val gridDensity: GridDensity = GridDensity.MEDIUM,
    val layoutMode: BrowseLayoutMode = BrowseLayoutMode.GRID,
    val ratingFilter: PostRatingFilter = PostRatingFilter.ALL,
    val isCompactFiltersExpanded: Boolean = false,
    val blacklistEnabled: Boolean = true,
    val blacklistedTags: List<String> = emptyList(),
    val selectedSettingsTab: Int = 0
) {
    val hasCredentials: Boolean
        get() = username.trim().isNotEmpty() && apiKey.trim().isNotEmpty()

    val userAgent: String
        get() {
            val userPart = username.trim().ifEmpty { "anonymous_android_user" }
            return "E621AndroidBrowser/${BuildConfig.VERSION_NAME} (by $userPart on e621)"
        }

    fun formattedFilename(post: E621Post): String =
        post.formattedFilename(filenamePreset, customFilenameTemplate)

    val sampleFilenamePreview: String
        get() {
            val template = if (filenamePreset == FilenameFormatPreset.CUSTOM) {
                customFilenameTemplate.trim().ifEmpty { "{md5}" }
            } else {
                filenamePreset.templateString
            }

            var base = template
                .replace("{md5}", "9e107d9d372bb6826bd81d3542a419d6")
                .replace("{id}", "4829104")
                .replace("{artist}", "example_artist")
                .replace("{character}", "fox_mccloud")
                .replace("{species}", "canine")
                .replace("{copyright}", "star_fox")
                .replace("{rating}", "s")
                .replace("{score}", "245")
                .replace(".{ext}", "")
                .replace("{ext}", "png")

            base = base.replace(Regex("[/:\\\\?%*|\"<>]"), "_").trim(' ', '.', '_')
            if (base.isEmpty()) base = "9e107d9d372bb6826bd81d3542a419d6"
            return "$base.png"
        }
}

class SettingsRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("e621_app_settings", Context.MODE_PRIVATE)
    private val credentialStore = SecureCredentialStore(context)
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private val _dataImportedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val dataImportedEvents: SharedFlow<Unit> = _dataImportedEvents.asSharedFlow()

    val current: AppSettingsState get() = _state.value

    private fun loadInitialState(): AppSettingsState {
        val savedSearchesRaw = prefs.getString("e621_saved_searches_json", null)
        val savedSearches = if (savedSearchesRaw != null) {
            runCatching { E621JsonParser.json.decodeFromString<List<String>>(savedSearchesRaw) }
                .getOrDefault(listOf("order:rank", "order:favcount rating:s", "animated"))
        } else {
            listOf("order:rank", "order:favcount rating:s", "animated")
        }

        val followedTagsRaw = prefs.getString("e621_followed_tag_subscriptions", null)
        val followedTags = if (followedTagsRaw != null) {
            runCatching { E621JsonParser.json.decodeFromString<List<FollowedTagSubscription>>(followedTagsRaw) }
                .getOrDefault(emptyList())
        } else emptyList()

        val followedPoolsRaw = prefs.getString("e621_followed_pool_subscriptions", null)
        val followedPools = if (followedPoolsRaw != null) {
            runCatching { E621JsonParser.json.decodeFromString<List<FollowedPoolSubscription>>(followedPoolsRaw) }
                .getOrDefault(emptyList())
        } else emptyList()

        val blacklistedTagsRaw = prefs.getString("e621_blacklisted_tags_json", null)
        val blacklistedTags = if (blacklistedTagsRaw != null) {
            runCatching { E621JsonParser.json.decodeFromString<List<String>>(blacklistedTagsRaw) }
                .getOrDefault(emptyList())
        } else emptyList()

        val savedLimit = prefs.getInt("e621_posts_per_page", 75)
        val savedConcurrent = prefs.getInt("e621_max_concurrent_downloads", 4)
        val savedInterval = prefs.getInt("e621_background_check_interval_minutes", 15)
        val dirUri = prefs.getString("e621_download_dir_uri", "") ?: ""

        return AppSettingsState(
            username = prefs.getString("e621_username", "") ?: "",
            apiKey = credentialStore.loadApiKey(),
            host = E621Host.fromRaw(prefs.getString("e621_host", null)),
            postsPerPage = if (savedLimit > 0) savedLimit else 75,
            defaultSortOrder = PostSortOrder.fromRaw(prefs.getString("e621_default_sort_order", null)),
            useSampleForViewing = prefs.getBoolean("e621_use_sample", true),
            muteVideosByDefault = prefs.getBoolean("e621_mute_videos_by_default", true),
            playVideoOnHover = prefs.getBoolean("e621_play_video_on_hover", true),
            muteHoverVideoPreview = prefs.getBoolean("e621_mute_hover_video", true),
            autoplayGifsInThumbnails = prefs.getBoolean("e621_autoplay_gifs_in_thumbnails", true),
            downloadDirectoryUri = dirUri,
            downloadDirectoryDisplayName = prefs.getString("e621_download_dir_name", null)
                ?: resolveTreeUriDisplayName(dirUri),
            filenamePreset = FilenameFormatPreset.fromRaw(prefs.getString("e621_filename_preset", null)),
            customFilenameTemplate = prefs.getString("e621_custom_filename_template", "{md5}") ?: "{md5}",
            createSubfolderForBatch = prefs.getBoolean("e621_batch_subfolder", false),
            skipExistingFiles = prefs.getBoolean("e621_skip_existing", true),
            maxConcurrentDownloads = if (savedConcurrent > 0) savedConcurrent else 4,
            savedSearches = savedSearches,
            followedTags = followedTags,
            followedPools = followedPools,
            followedPoolFilenameStyle = FollowedPoolFilenameStyle.fromRaw(
                prefs.getString("e621_followed_pool_filename_style", null)
            ),
            showNotifications = prefs.getBoolean("e621_show_notifications", true),
            enableBackgroundMonitoring = prefs.getBoolean("e621_enable_background_monitoring", true),
            backgroundCheckIntervalMinutes = if (savedInterval >= 15) savedInterval else 15,
            autoCheckUpdatesOnLaunch = prefs.getBoolean("e621_auto_check_updates", true),
            skippedUpdateVersion = prefs.getString("e621_skipped_update_version", "") ?: "",
            isInspectorOpen = prefs.getBoolean("e621_inspector_open", true),
            gridDensity = GridDensity.fromName(prefs.getString("e621_grid_density", null)),
            layoutMode = BrowseLayoutMode.fromRaw(prefs.getString("e621_layout_mode", null)),
            ratingFilter = PostRatingFilter.fromName(prefs.getString("e621_rating_filter", null)),
            isCompactFiltersExpanded = prefs.getBoolean("e621_compact_filters_expanded", false),
            blacklistEnabled = prefs.getBoolean("e621_blacklist_enabled", true),
            blacklistedTags = blacklistedTags
        )
    }

    private inline fun update(transform: (AppSettingsState) -> AppSettingsState) {
        val next = transform(_state.value)
        _state.value = next
    }

    fun setSelectedSettingsTab(tab: Int) = update { it.copy(selectedSettingsTab = tab) }

    fun setUsername(username: String) {
        prefs.edit().putString("e621_username", username.trim()).apply()
        update { it.copy(username = username) }
    }

    fun setApiKey(apiKey: String) {
        credentialStore.saveApiKey(apiKey.trim())
        update { it.copy(apiKey = apiKey) }
    }

    fun setHost(host: E621Host) {
        prefs.edit().putString("e621_host", host.rawValue).apply()
        update { it.copy(host = host) }
    }

    fun setPostsPerPage(count: Int) {
        prefs.edit().putInt("e621_posts_per_page", count).apply()
        update { it.copy(postsPerPage = count) }
    }

    fun setDefaultSortOrder(order: PostSortOrder) {
        prefs.edit().putString("e621_default_sort_order", order.rawValue).apply()
        update { it.copy(defaultSortOrder = order) }
    }

    fun setUseSampleForViewing(enabled: Boolean) {
        prefs.edit().putBoolean("e621_use_sample", enabled).apply()
        update { it.copy(useSampleForViewing = enabled) }
    }

    fun setMuteVideosByDefault(muted: Boolean) {
        prefs.edit().putBoolean("e621_mute_videos_by_default", muted).apply()
        update { it.copy(muteVideosByDefault = muted) }
    }

    fun setPlayVideoOnHover(enabled: Boolean) {
        prefs.edit().putBoolean("e621_play_video_on_hover", enabled).apply()
        update { it.copy(playVideoOnHover = enabled) }
    }

    fun setMuteHoverVideoPreview(muted: Boolean) {
        prefs.edit().putBoolean("e621_mute_hover_video", muted).apply()
        update { it.copy(muteHoverVideoPreview = muted) }
    }

    fun setAutoplayGifsInThumbnails(enabled: Boolean) {
        prefs.edit().putBoolean("e621_autoplay_gifs_in_thumbnails", enabled).apply()
        update { it.copy(autoplayGifsInThumbnails = enabled) }
    }

    fun setDownloadDirectoryUri(uriString: String) {
        val displayName = resolveTreeUriDisplayName(uriString)
        prefs.edit()
            .putString("e621_download_dir_uri", uriString)
            .putString("e621_download_dir_name", displayName)
            .apply()
        update {
            it.copy(
                downloadDirectoryUri = uriString,
                downloadDirectoryDisplayName = displayName
            )
        }
    }

    fun clearDownloadDirectoryUri() = setDownloadDirectoryUri("")

    fun setFilenamePreset(preset: FilenameFormatPreset) {
        prefs.edit().putString("e621_filename_preset", preset.rawValue).apply()
        update { it.copy(filenamePreset = preset) }
    }

    fun setCustomFilenameTemplate(template: String) {
        prefs.edit().putString("e621_custom_filename_template", template).apply()
        update { it.copy(customFilenameTemplate = template) }
    }

    fun setCreateSubfolderForBatch(enabled: Boolean) {
        prefs.edit().putBoolean("e621_batch_subfolder", enabled).apply()
        update { it.copy(createSubfolderForBatch = enabled) }
    }

    fun setSkipExistingFiles(enabled: Boolean) {
        prefs.edit().putBoolean("e621_skip_existing", enabled).apply()
        update { it.copy(skipExistingFiles = enabled) }
    }

    fun setMaxConcurrentDownloads(count: Int) {
        prefs.edit().putInt("e621_max_concurrent_downloads", count).apply()
        update { it.copy(maxConcurrentDownloads = count) }
    }

    fun setFollowedPoolFilenameStyle(style: FollowedPoolFilenameStyle) {
        prefs.edit().putString("e621_followed_pool_filename_style", style.rawValue).apply()
        update { it.copy(followedPoolFilenameStyle = style) }
    }

    fun setShowNotifications(enabled: Boolean) {
        prefs.edit().putBoolean("e621_show_notifications", enabled).apply()
        update { it.copy(showNotifications = enabled) }
    }

    fun setEnableBackgroundMonitoring(enabled: Boolean) {
        prefs.edit().putBoolean("e621_enable_background_monitoring", enabled).apply()
        update { it.copy(enableBackgroundMonitoring = enabled) }
    }

    fun setBackgroundCheckIntervalMinutes(minutes: Int) {
        val clamped = maxOf(15, minutes)
        prefs.edit().putInt("e621_background_check_interval_minutes", clamped).apply()
        update { it.copy(backgroundCheckIntervalMinutes = clamped) }
    }

    fun setAutoCheckUpdatesOnLaunch(enabled: Boolean) {
        prefs.edit().putBoolean("e621_auto_check_updates", enabled).apply()
        update { it.copy(autoCheckUpdatesOnLaunch = enabled) }
    }

    fun setSkippedUpdateVersion(version: String) {
        prefs.edit().putString("e621_skipped_update_version", version).apply()
        update { it.copy(skippedUpdateVersion = version) }
    }

    fun setInspectorOpen(open: Boolean) {
        prefs.edit().putBoolean("e621_inspector_open", open).apply()
        update { it.copy(isInspectorOpen = open) }
    }

    fun setGridDensity(density: GridDensity) {
        prefs.edit().putString("e621_grid_density", density.name).apply()
        update { it.copy(gridDensity = density) }
    }

    fun setLayoutMode(mode: BrowseLayoutMode) {
        prefs.edit().putString("e621_layout_mode", mode.rawValue).apply()
        update { it.copy(layoutMode = mode) }
    }

    fun setRatingFilter(filter: PostRatingFilter) {
        prefs.edit().putString("e621_rating_filter", filter.name).apply()
        update { it.copy(ratingFilter = filter) }
    }

    fun setCompactFiltersExpanded(expanded: Boolean) {
        prefs.edit().putBoolean("e621_compact_filters_expanded", expanded).apply()
        update { it.copy(isCompactFiltersExpanded = expanded) }
    }

    // MARK: - Tag Blacklist

    fun setBlacklistEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("e621_blacklist_enabled", enabled).apply()
        update { it.copy(blacklistEnabled = enabled) }
    }

    fun isTagBlacklisted(tag: String): Boolean {
        val norm = TagBlacklistMatcher.normalizeRule(tag)
        if (norm.isEmpty()) return false
        return current.blacklistedTags.any { it.equals(norm, ignoreCase = true) }
    }

    fun addBlacklistedTags(rawInput: String): Int {
        val parsed = TagBlacklistMatcher.parseInputRules(rawInput)
        if (parsed.isEmpty()) return 0
        val existingLower = current.blacklistedTags.map { it.lowercase(Locale.US) }.toHashSet()
        val toAdd = parsed.filter { existingLower.add(it.lowercase(Locale.US)) }
        if (toAdd.isEmpty()) return 0
        saveBlacklistedTags(toAdd + current.blacklistedTags)
        return toAdd.size
    }

    fun removeBlacklistedTag(rule: String) {
        val updated = current.blacklistedTags.filterNot { it.equals(rule, ignoreCase = true) }
        saveBlacklistedTags(updated)
    }

    fun toggleBlacklistedTag(tag: String): Boolean {
        val norm = TagBlacklistMatcher.normalizeRule(tag)
        if (norm.isEmpty()) return false
        return if (isTagBlacklisted(norm)) {
            removeBlacklistedTag(norm)
            false
        } else {
            addBlacklistedTags(norm)
            true
        }
    }

    fun clearBlacklistedTags() {
        saveBlacklistedTags(emptyList())
    }

    private fun saveBlacklistedTags(list: List<String>) {
        prefs.edit()
            .putString("e621_blacklisted_tags_json", E621JsonParser.json.encodeToString(list))
            .apply()
        update { it.copy(blacklistedTags = list) }
    }

    // MARK: - Saved Searches

    fun toggleSavedSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val list = current.savedSearches.toMutableList()
        val idx = list.indexOf(trimmed)
        if (idx >= 0) list.removeAt(idx) else list.add(0, trimmed)
        saveSavedSearches(list)
    }

    fun isSavedSearch(query: String): Boolean =
        current.savedSearches.contains(query.trim())

    private fun saveSavedSearches(list: List<String>) {
        prefs.edit()
            .putString("e621_saved_searches_json", E621JsonParser.json.encodeToString(list))
            .apply()
        update { it.copy(savedSearches = list) }
    }

    // MARK: - Followed Tag Subscriptions

    private fun normalizeTagQuery(query: String): String =
        query.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    fun isFollowingTag(query: String): Boolean {
        val norm = normalizeTagQuery(query).lowercase(Locale.US)
        if (norm.isEmpty()) return false
        return current.followedTags.any { normalizeTagQuery(it.query).lowercase(Locale.US) == norm }
    }

    fun followTag(query: String): FollowedTagSubscription? {
        val norm = normalizeTagQuery(query)
        if (norm.isEmpty()) return null
        val existing = current.followedTags.firstOrNull {
            normalizeTagQuery(it.query).equals(norm, ignoreCase = true)
        }
        if (existing != null) return existing
        val sub = FollowedTagSubscription(query = norm)
        val updated = listOf(sub) + current.followedTags
        saveFollowedTags(updated)
        return sub
    }

    fun unfollowTag(query: String) {
        val norm = normalizeTagQuery(query).lowercase(Locale.US)
        saveFollowedTags(
            current.followedTags.filterNot {
                normalizeTagQuery(it.query).lowercase(Locale.US) == norm
            }
        )
    }

    fun removeFollowedSubscription(id: String) {
        saveFollowedTags(current.followedTags.filterNot { it.id == id })
    }

    fun updateFollowedSubscription(updated: FollowedTagSubscription) {
        val list = current.followedTags.toMutableList()
        val idx = list.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            list[idx] = updated
            saveFollowedTags(list)
        }
    }

    private fun saveFollowedTags(list: List<FollowedTagSubscription>) {
        prefs.edit()
            .putString("e621_followed_tag_subscriptions", E621JsonParser.json.encodeToString(list))
            .apply()
        update { it.copy(followedTags = list) }
    }

    // MARK: - Followed Pool Subscriptions

    fun isFollowingPool(poolId: Int): Boolean =
        current.followedPools.any { it.poolId == poolId }

    fun followPool(pool: E621Pool): FollowedPoolSubscription {
        val existing = current.followedPools.firstOrNull { it.poolId == pool.id }
        if (existing != null) return existing
        val sub = FollowedPoolSubscription(
            poolId = pool.id,
            poolName = pool.name,
            category = pool.category,
            baselinePostIds = pool.postIds,
            latestObservedPostIds = pool.postIds,
            lastCheckedAt = Instant.now().toString()
        )
        saveFollowedPools(listOf(sub) + current.followedPools)
        return sub
    }

    fun unfollowPool(poolId: Int) {
        saveFollowedPools(current.followedPools.filterNot { it.poolId == poolId })
    }

    fun updateFollowedPoolSubscription(updated: FollowedPoolSubscription) {
        val list = current.followedPools.toMutableList()
        val idx = list.indexOfFirst { it.poolId == updated.poolId }
        if (idx >= 0) {
            list[idx] = updated
            saveFollowedPools(list)
        }
    }

    fun setAssignedFolder(pathUri: String?, forPoolId: Int) {
        val list = current.followedPools.toMutableList()
        val idx = list.indexOfFirst { it.poolId == forPoolId }
        if (idx >= 0) {
            val cleaned = pathUri?.trim()?.takeIf { it.isNotEmpty() }
            list[idx] = list[idx].copy(assignedFolderPath = cleaned)
            saveFollowedPools(list)
        }
    }

    private fun saveFollowedPools(list: List<FollowedPoolSubscription>) {
        prefs.edit()
            .putString("e621_followed_pool_subscriptions", E621JsonParser.json.encodeToString(list))
            .apply()
        update { it.copy(followedPools = list) }
    }

    // MARK: - Backup Export / Import (macOS JSON Compatible)

    fun exportTagsAndPoolsJson(): String {
        val backup = E621UserDataBackup(
            savedSearches = current.savedSearches,
            followedTags = current.followedTags,
            followedPools = current.followedPools,
            blacklistedTags = current.blacklistedTags
        )
        return prettyJson.encodeToString(backup)
    }

    fun importTagsAndPoolsJson(raw: String, mode: DataImportMode): DataImportSummary {
        val backup = prettyJson.decodeFromString<E621UserDataBackup>(raw)
        when (mode) {
            DataImportMode.REPLACE -> {
                saveSavedSearches(backup.savedSearches)
                saveFollowedTags(backup.followedTags)
                saveFollowedPools(backup.followedPools)
                if (backup.blacklistedTags.isNotEmpty()) {
                    saveBlacklistedTags(TagBlacklistMatcher.parseInputRules(backup.blacklistedTags.joinToString("\n")))
                }
            }
            DataImportMode.MERGE -> {
                val mergedSearches = current.savedSearches.toMutableList()
                for (q in backup.savedSearches) {
                    val trimmed = q.trim()
                    if (trimmed.isNotEmpty() && mergedSearches.none { it.equals(trimmed, ignoreCase = true) }) {
                        mergedSearches.add(trimmed)
                    }
                }
                saveSavedSearches(mergedSearches)

                val mergedTags = current.followedTags.toMutableList()
                for (incoming in backup.followedTags) {
                    val norm = normalizeTagQuery(incoming.query)
                    if (norm.isEmpty()) continue
                    val idx = mergedTags.indexOfFirst {
                        normalizeTagQuery(it.query).equals(norm, ignoreCase = true)
                    }
                    if (idx >= 0) {
                        val existing = mergedTags[idx]
                        mergedTags[idx] = existing.copy(
                            baselinePostId = incoming.baselinePostId?.let {
                                maxOf(existing.baselinePostId ?: 0, it)
                            } ?: existing.baselinePostId,
                            latestObservedPostId = incoming.latestObservedPostId?.let {
                                maxOf(existing.latestObservedPostId ?: 0, it)
                            } ?: existing.latestObservedPostId
                        )
                    } else {
                        mergedTags.add(incoming.copy(query = norm))
                    }
                }
                saveFollowedTags(mergedTags)

                val mergedPools = current.followedPools.toMutableList()
                for (incoming in backup.followedPools) {
                    val idx = mergedPools.indexOfFirst { it.poolId == incoming.poolId }
                    if (idx >= 0) {
                        val existing = mergedPools[idx]
                        val combinedBaseline = (existing.baselinePostIds + incoming.baselinePostIds).distinct()
                        val combinedObserved = (existing.latestObservedPostIds + incoming.latestObservedPostIds).distinct()
                        mergedPools[idx] = existing.copy(
                            baselinePostIds = combinedBaseline,
                            latestObservedPostIds = combinedObserved,
                            assignedFolderPath = existing.assignedFolderPath ?: incoming.assignedFolderPath
                        )
                    } else {
                        mergedPools.add(incoming)
                    }
                }
                saveFollowedPools(mergedPools)

                if (backup.blacklistedTags.isNotEmpty()) {
                    addBlacklistedTags(backup.blacklistedTags.joinToString("\n"))
                }
            }
        }
        _dataImportedEvents.tryEmit(Unit)
        return DataImportSummary(
            savedSearchesCount = backup.savedSearches.size,
            followedTagsCount = backup.followedTags.size,
            followedPoolsCount = backup.followedPools.size
        )
    }

    fun resolveTreeUriDisplayName(uriString: String?): String {
        if (uriString.isNullOrBlank()) return "Downloads/E621Browser (Default)"
        return runCatching {
            val uri = Uri.parse(uriString)
            DocumentFile.fromTreeUri(context, uri)?.name
                ?: uri.lastPathSegment?.substringAfterLast(':')
                ?: uriString
        }.getOrDefault("Custom Folder")
    }
}
