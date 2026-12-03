package com.evanlands.e621browser.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.util.Locale
import java.util.UUID

// MARK: - API Host & Filters

enum class E621Host(val rawValue: String, val displayName: String) {
    E621("e621.net", "e621.net (All Ratings)"),
    E926("e926.net", "e926.net (Safe Only)");

    val baseUrl: String get() = "https://$rawValue"

    companion object {
        fun fromRaw(raw: String?): E621Host =
            entries.firstOrNull { it.rawValue == raw } ?: E621
    }
}

enum class PostRatingFilter(val displayName: String, val tagQuery: String?) {
    ALL("All", null),
    SAFE("Safe", "rating:s"),
    QUESTIONABLE("Questionable", "rating:q"),
    EXPLICIT("Explicit", "rating:e"),
    SAFE_QUESTIONABLE("Safe + Questionable", "-rating:e");

    fun matches(rating: String): Boolean = when (this) {
        ALL -> true
        SAFE -> rating.equals("s", ignoreCase = true)
        QUESTIONABLE -> rating.equals("q", ignoreCase = true)
        EXPLICIT -> rating.equals("e", ignoreCase = true)
        SAFE_QUESTIONABLE -> !rating.equals("e", ignoreCase = true)
    }

    companion object {
        fun fromName(raw: String?): PostRatingFilter =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALL
    }
}

enum class PostSortOrder(
    val rawValue: String,
    val tagQuery: String?,
    val favoritesOnly: Boolean = false
) {
    RECENTLY_FAVORITED("Recently Favorited", null, favoritesOnly = true),
    NEWEST("Newest", null),
    HOT("Hot", "order:hot"),
    SCORE("Highest Score", "order:score"),
    FAVORITES("Most Favorited", "order:favcount"),
    RANDOM("Random", "order:random"),
    OLDEST("Oldest", "order:id_asc");

    companion object {
        val browseEntries: List<PostSortOrder>
            get() = entries.filter { !it.favoritesOnly }

        fun fromRaw(raw: String?): PostSortOrder =
            browseEntries.firstOrNull { it.rawValue == raw } ?: NEWEST
    }
}

enum class FilenameFormatPreset(
    val rawValue: String,
    val displayName: String,
    val templateString: String
) {
    MD5("md5", "MD5 Hash (Default) — {md5}.{ext}", "{md5}"),
    POST_ID("id", "Post ID — {id}.{ext}", "{id}"),
    ARTIST_AND_ID("artist_id", "Artist + Post ID — {artist}_{id}.{ext}", "{artist}_{id}"),
    ARTIST_AND_MD5("artist_md5", "Artist + MD5 Hash — {artist}_{md5}.{ext}", "{artist}_{md5}"),
    ID_ARTIST_CHARACTER(
        "id_artist_character",
        "Post ID + Artist + Character — {id}_{artist}_{character}.{ext}",
        "{id}_{artist}_{character}"
    ),
    CUSTOM("custom", "Custom Template…", "{md5}");

    companion object {
        fun fromRaw(raw: String?): FilenameFormatPreset =
            entries.firstOrNull { it.rawValue == raw } ?: MD5
    }
}

enum class BrowseLayoutMode(val rawValue: String) {
    GRID("Grid"),
    GALLERY("Gallery");

    companion object {
        fun fromRaw(raw: String?): BrowseLayoutMode =
            entries.firstOrNull {
                it.rawValue.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: GRID
    }
}

enum class PoolSortOrder(val rawValue: String, val displayName: String) {
    UPDATED_AT("updated_at", "Recently Updated"),
    POST_COUNT("post_count", "Most Pages"),
    CREATED_AT("created_at", "Newest Created"),
    NAME("name", "Alphabetical")
}

enum class PoolCategoryFilter(val displayName: String, val apiValue: String?) {
    ALL("All", null),
    SERIES("Series", "series"),
    COLLECTION("Collection", "collection")
}

enum class FollowedFeedFilter(val displayName: String) {
    NEW_ONLY("New Posts"),
    ALL_RECENT("Recent Upload History")
}

enum class FollowedPoolFilenameStyle(
    val rawValue: String,
    val displayName: String,
    val samplePreview: String
) {
    PAGE_NUMBER_ONLY("page_number", "Page Number Only (Default) — 001.ext", "001.png"),
    PAGE_NUMBER_AND_POST_ID(
        "page_number_and_id",
        "Page Number + Post ID — 001_123456.ext",
        "001_4829104.png"
    );

    fun formatFilename(
        pageNumber: Int,
        totalPages: Int,
        postId: Int,
        fileExtension: String
    ): String {
        val digits = maxOf(3, maxOf(totalPages, pageNumber).toString().length)
        val paddedPage = pageNumber.toString().padStart(digits, '0')
        val cleanExt = fileExtension.trim('.', ' ').lowercase(Locale.US)
        val ext = cleanExt.ifEmpty { "jpg" }
        return when (this) {
            PAGE_NUMBER_ONLY -> "$paddedPage.$ext"
            PAGE_NUMBER_AND_POST_ID -> "${paddedPage}_${postId}.$ext"
        }
    }

    companion object {
        fun fromRaw(raw: String?): FollowedPoolFilenameStyle =
            entries.firstOrNull { it.rawValue == raw } ?: PAGE_NUMBER_ONLY
    }
}

enum class DataImportMode(val displayName: String) {
    MERGE("Merge with Existing"),
    REPLACE("Replace Existing")
}

enum class TagCategory(val displayName: String, val color: Color) {
    ARTIST("Artist", Color(0.95f, 0.65f, 0.25f)),
    CONTRIBUTOR("Contributor", Color(0.85f, 0.55f, 0.35f)),
    COPYRIGHT("Copyright", Color(0.78f, 0.42f, 0.95f)),
    CHARACTER("Character", Color(0.25f, 0.82f, 0.45f)),
    SPECIES("Species", Color(0.92f, 0.38f, 0.35f)),
    GENERAL("General", Color(0.35f, 0.68f, 0.95f)),
    LORE("Lore", Color(0.20f, 0.78f, 0.68f)),
    META("Meta", Color(0.65f, 0.71f, 0.82f))
}

// MARK: - Core Post & Pool Models

data class PostFile(
    val width: Int = 0,
    val height: Int = 0,
    val ext: String? = null,
    val size: Int? = null,
    val md5: String? = null,
    val url: String? = null
)

data class PostPreview(
    val width: Int = 0,
    val height: Int = 0,
    val url: String? = null
)

data class PostSample(
    val has: Boolean? = null,
    val width: Int? = null,
    val height: Int? = null,
    val url: String? = null,
    val alternates: SampleAlternates? = null
)

@Serializable
data class SampleAlternates(
    val has: Boolean? = null,
    val original: AlternateMediaItem? = null,
    val samples: Map<String, AlternateMediaItem>? = null,
    val variants: Map<String, AlternateMediaItem>? = null
)

@Serializable
data class AlternateMediaItem(
    val fps: Double? = null,
    val codec: String? = null,
    val size: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val url: String? = null,
    val urls: List<String?>? = null
) {
    val primaryUrlString: String?
        get() {
            if (!url.isNullOrEmpty()) return url
            return urls?.firstOrNull { !it.isNullOrEmpty() }
        }

    val allUrlStrings: List<String>
        get() {
            val result = mutableListOf<String>()
            if (!url.isNullOrEmpty()) result.add(url)
            urls?.forEach { u ->
                if (!u.isNullOrEmpty() && !result.contains(u)) result.add(u)
            }
            return result
        }
}

@Serializable
data class PostScore(
    val up: Int = 0,
    val down: Int = 0,
    val total: Int = 0
)

data class PostTags(
    val general: List<String> = emptyList(),
    val artist: List<String> = emptyList(),
    val contributor: List<String> = emptyList(),
    val copyright: List<String> = emptyList(),
    val character: List<String> = emptyList(),
    val species: List<String> = emptyList(),
    val invalid: List<String> = emptyList(),
    val meta: List<String> = emptyList(),
    val lore: List<String> = emptyList()
) {
    val categorizedList: List<Pair<TagCategory, List<String>>>
        get() = buildList {
            if (artist.isNotEmpty()) add(TagCategory.ARTIST to artist)
            if (contributor.isNotEmpty()) add(TagCategory.CONTRIBUTOR to contributor)
            if (copyright.isNotEmpty()) add(TagCategory.COPYRIGHT to copyright)
            if (character.isNotEmpty()) add(TagCategory.CHARACTER to character)
            if (species.isNotEmpty()) add(TagCategory.SPECIES to species)
            if (general.isNotEmpty()) add(TagCategory.GENERAL to general)
            if (lore.isNotEmpty()) add(TagCategory.LORE to lore)
            if (meta.isNotEmpty()) add(TagCategory.META to meta)
        }

    val allTagSetLowercase: Set<String>
        get() = buildSet {
            general.forEach { add(it.lowercase(Locale.US)) }
            artist.forEach { add(it.lowercase(Locale.US)) }
            contributor.forEach { add(it.lowercase(Locale.US)) }
            copyright.forEach { add(it.lowercase(Locale.US)) }
            character.forEach { add(it.lowercase(Locale.US)) }
            species.forEach { add(it.lowercase(Locale.US)) }
            invalid.forEach { add(it.lowercase(Locale.US)) }
            meta.forEach { add(it.lowercase(Locale.US)) }
            lore.forEach { add(it.lowercase(Locale.US)) }
        }
}

data class PostRelationships(
    val parentId: Int? = null,
    val hasChildren: Boolean = false,
    val hasActiveChildren: Boolean = false,
    val children: List<Int> = emptyList()
)

data class E621Post(
    val id: Int,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val file: PostFile = PostFile(),
    val preview: PostPreview = PostPreview(),
    val sample: PostSample = PostSample(),
    val score: PostScore = PostScore(),
    val tags: PostTags = PostTags(),
    val rating: String = "e",
    val favCount: Int = 0,
    val isFavorited: Boolean = false,
    val relationships: PostRelationships = PostRelationships(),
    val pools: List<Int> = emptyList(),
    val sources: List<String> = emptyList(),
    val description: String = "",
    val duration: Double? = null,
    val uploaderName: String? = null
) {
    val ratingDisplay: String
        get() = when (rating.lowercase(Locale.US)) {
            "s" -> "Safe"
            "q" -> "Questionable"
            "e" -> "Explicit"
            else -> rating.uppercase(Locale.US)
        }

    val ratingShort: String
        get() = rating.uppercase(Locale.US)

    val ratingColor: Color
        get() = when (rating.lowercase(Locale.US)) {
            "s" -> Color(0xFF34C759)
            "q" -> Color(0xFFFF9F0A)
            "e" -> Color(0xFFFF453A)
            else -> Color(0xFF94A3B8)
        }

    val fileExtension: String
        get() = (file.ext ?: "jpg").lowercase(Locale.US)

    val isVideo: Boolean
        get() = fileExtension == "webm" || fileExtension == "mp4"

    val isAnimatedGif: Boolean
        get() = fileExtension == "gif"

    val isFlash: Boolean
        get() = fileExtension == "swf"

    val displayAspectRatio: Float
        get() {
            val (w, h) = when {
                file.width > 0 && file.height > 0 -> file.width to file.height
                (sample.width ?: 0) > 0 && (sample.height ?: 0) > 0 ->
                    (sample.width ?: 1) to (sample.height ?: 1)
                preview.width > 0 && preview.height > 0 -> preview.width to preview.height
                else -> 1 to 1
            }
            return (w.toFloat() / h.toFloat()).coerceIn(0.42f, 2.4f)
        }

    val resolvedFileUrl: String?
        get() {
            if (!file.url.isNullOrEmpty()) return file.url
            val md5 = file.md5
            val ext = file.ext
            if (md5 != null && md5.length >= 4 && !ext.isNullOrEmpty()) {
                val p1 = md5.substring(0, 2)
                val p2 = md5.substring(2, 4)
                return "https://static1.e621.net/data/$p1/$p2/$md5.$ext"
            }
            return null
        }

    val resolvedSampleUrl: String?
        get() {
            if (!sample.url.isNullOrEmpty()) return sample.url
            val md5 = file.md5
            if (md5 != null && md5.length >= 4 && sample.has == true) {
                val p1 = md5.substring(0, 2)
                val p2 = md5.substring(2, 4)
                return "https://static1.e621.net/data/sample/$p1/$p2/$md5.jpg"
            }
            return resolvedFileUrl
        }

    val resolvedPreviewUrl: String?
        get() {
            if (!preview.url.isNullOrEmpty()) return preview.url
            val md5 = file.md5
            if (md5 != null && md5.length >= 4) {
                val p1 = md5.substring(0, 2)
                val p2 = md5.substring(2, 4)
                return "https://static1.e621.net/data/preview/$p1/$p2/$md5.jpg"
            }
            return null
        }

    val mp4VideoUrl: String?
        get() {
            if (fileExtension == "mp4") return resolvedFileUrl
            val alternates = sample.alternates ?: return null
            alternates.variants?.get("mp4")?.primaryUrlString?.let { return it }
            for (key in listOf("720p", "480p", "original")) {
                val match = alternates.samples?.get(key)?.allUrlStrings?.firstOrNull { it.endsWith(".mp4") }
                if (match != null) return match
            }
            return null
        }

    val thumbnailVideoPreviewUrl: String?
        get() {
            val alternates = sample.alternates
            if (alternates != null) {
                for (key in listOf("480p", "720p")) {
                    alternates.samples?.get(key)?.primaryUrlString?.let { return it }
                }
            }
            return mp4VideoUrl ?: resolvedFileUrl
        }

    val artistSummary: String
        get() {
            val artists = tags.artist.filter { it != "conditional_dnp" && it != "sound_warning" }
            if (artists.isNotEmpty()) return artists.joinToString(", ")
            if (tags.contributor.isNotEmpty()) return tags.contributor.joinToString(", ")
            if (!uploaderName.isNullOrEmpty()) return uploaderName
            return "Unknown Artist"
        }

    val formattedFileSize: String
        get() {
            val size = file.size ?: return "Unknown size"
            if (size <= 0) return "Unknown size"
            return formatByteCount(size.toLong())
        }

    val dimensionsText: String
        get() = "${file.width} × ${file.height}"

    fun formattedFilename(preset: FilenameFormatPreset, customTemplate: String): String {
        val md5Token = if (!file.md5.isNullOrEmpty()) file.md5 else "post_$id"
        val cleanArtists = tags.artist.filter { it != "conditional_dnp" && it != "sound_warning" }
        val artistToken = if (cleanArtists.isEmpty()) "unknown_artist" else cleanArtists.take(2).joinToString("_")
        val charToken = if (tags.character.isEmpty()) "character" else tags.character.take(2).joinToString("_")
        val speciesToken = if (tags.species.isEmpty()) "species" else tags.species.take(2).joinToString("_")
        val copyrightToken = if (tags.copyright.isEmpty()) "copyright" else tags.copyright.take(1).joinToString("_")

        val trimmedCustom = customTemplate.trim()
        val template = if (preset == FilenameFormatPreset.CUSTOM) {
            trimmedCustom.ifEmpty { "{md5}" }
        } else {
            preset.templateString
        }

        var base = template
            .replace("{md5}", md5Token)
            .replace("{id}", id.toString())
            .replace("{artist}", artistToken)
            .replace("{character}", charToken)
            .replace("{species}", speciesToken)
            .replace("{copyright}", copyrightToken)
            .replace("{rating}", rating.lowercase(Locale.US))
            .replace("{score}", score.total.toString())
            .replace(".{ext}", "")
            .replace("{ext}", fileExtension)

        base = base.replace(Regex("[/:\\\\?%*|\"<>]"), "_").trim(' ', '.', '_')
        if (base.isEmpty()) base = md5Token
        return "$base.$fileExtension"
    }
}

fun formatByteCount(bytes: Long): String {
    if (bytes < 1000L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var idx = -1
    while (value >= 1000.0 && idx < units.lastIndex) {
        value /= 1000.0
        idx++
    }
    return String.format(Locale.US, "%.1f %s", value, units[idx])
}

// MARK: - Tag Autocomplete & Pools

@Serializable
data class AutocompleteTag(
    val name: String,
    @SerialName("post_count") val postCount: Int = 0,
    val category: Int = 0,
    @SerialName("antecedent_name") val antecedentName: String? = null
) {
    val id: String get() = name
    val categoryColor: Color
        get() = when (category) {
            1 -> TagCategory.ARTIST.color
            3 -> TagCategory.COPYRIGHT.color
            4 -> TagCategory.CHARACTER.color
            5 -> TagCategory.SPECIES.color
            7 -> TagCategory.META.color
            8 -> TagCategory.LORE.color
            else -> TagCategory.GENERAL.color
        }
}

@Serializable
data class E621Pool(
    val id: Int,
    val name: String = "Pool",
    val description: String? = null,
    @SerialName("post_ids") val postIds: List<Int> = emptyList(),
    @SerialName("post_count") val postCount: Int = 0,
    val category: String = "series",
    @SerialName("creator_name") val creatorName: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("is_active") val isActive: Boolean = true
) {
    val formattedName: String
        get() = name.replace('_', ' ')

    val categoryDisplay: String
        get() = category.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }

    val isSeries: Boolean
        get() = category.lowercase(Locale.US) == "series"
}

// MARK: - Followed Tag & Pool Subscriptions + Backup

@Serializable
data class FollowedTagSubscription(
    val id: String = UUID.randomUUID().toString(),
    val query: String = "",
    val addedAt: String = Instant.now().toString(),
    val baselinePostId: Int? = null,
    val latestObservedPostId: Int? = null,
    val clearedPostIds: List<Int> = emptyList(),
    val lastCheckedAt: String? = null,
    val previousSessionCheckedAt: String? = null
)

@Serializable
data class FollowedPoolSubscription(
    val poolId: Int,
    val poolName: String = "",
    val category: String = "series",
    val addedAt: String = Instant.now().toString(),
    val baselinePostIds: List<Int> = emptyList(),
    val latestObservedPostIds: List<Int> = emptyList(),
    val lastCheckedAt: String? = null,
    val assignedFolderPath: String? = null
) {
    val formattedName: String get() = poolName.replace('_', ' ')
    val isSeries: Boolean get() = category.lowercase(Locale.US) == "series"
    val hasAssignedFolder: Boolean get() = !assignedFolderPath.isNullOrBlank()
}

data class DataImportSummary(
    val savedSearchesCount: Int,
    val followedTagsCount: Int,
    val followedPoolsCount: Int
) {
    val statusDescription: String
        get() = "Loaded $followedTagsCount followed tag${if (followedTagsCount == 1) "" else "s"}, " +
            "$followedPoolsCount followed pool${if (followedPoolsCount == 1) "" else "s"}, " +
            "and $savedSearchesCount saved search${if (savedSearchesCount == 1) "" else "es"}."
}

@Serializable
data class E621UserDataBackup(
    @SerialName("app_name") val appName: String = "E621Browser",
    @SerialName("format_version") val formatVersion: Int = 1,
    @SerialName("exported_at") val exportedAt: String = Instant.now().toString(),
    @SerialName("saved_searches") val savedSearches: List<String> = emptyList(),
    @SerialName("followed_tags") val followedTags: List<FollowedTagSubscription> = emptyList(),
    @SerialName("followed_pools") val followedPools: List<FollowedPoolSubscription> = emptyList(),
    @SerialName("blacklisted_tags") val blacklistedTags: List<String> = emptyList()
)

// MARK: - Lenient e621 v2 & v1 JSON Parser

object E621JsonParser {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    fun parsePostsResponse(raw: String): List<E621Post> {
        val root = json.parseToJsonElement(raw)
        val elements: List<JsonElement> = when (root) {
            is JsonArray -> root
            is JsonObject -> root["posts"]?.jsonArray ?: emptyList()
            else -> emptyList()
        }
        return elements.mapNotNull { el ->
            runCatching { parsePostElement(el.jsonObject) }.getOrNull()
        }
    }

    fun parseSinglePostResponse(raw: String): E621Post {
        val root = json.parseToJsonElement(raw).jsonObject
        val postObj = root["post"] as? JsonObject ?: root
        return parsePostElement(postObj)
    }

    fun parsePostElement(obj: JsonObject): E621Post {
        val id = obj.int("id") ?: error("Missing post id")
        val createdAt = obj.str("created_at")
        val updatedAt = obj.str("updated_at")
        val uploaderName = obj.str("uploader_name")

        val v2Files = obj["files"] as? JsonObject
        val v2Stats = obj["stats"] as? JsonObject
        val v2Has = obj["has"] as? JsonObject

        val file: PostFile
        val preview: PostPreview
        val sample: PostSample
        val duration: Double?

        if (v2Files != null) {
            val meta = v2Files["meta"] as? JsonObject
            val original = v2Files["original"] as? JsonObject
            val prev = v2Files["preview"] as? JsonObject
            val samp = v2Files["sample"] as? JsonObject
            val video = v2Files["video"]?.let { runCatching { json.decodeFromJsonElement<SampleAlternates>(it) }.getOrNull() }

            val prevBestUrl = prev?.str("jpg") ?: prev?.str("webp") ?: prev?.str("url")
            val sampBestUrl = samp?.str("jpg") ?: samp?.str("webp") ?: samp?.str("url")

            file = PostFile(
                width = original?.int("width") ?: 0,
                height = original?.int("height") ?: 0,
                ext = meta?.str("ext"),
                size = meta?.int("size"),
                md5 = meta?.str("md5"),
                url = original?.str("url")
            )
            preview = PostPreview(
                width = prev?.int("width") ?: 0,
                height = prev?.int("height") ?: 0,
                url = prevBestUrl
            )
            sample = PostSample(
                has = meta?.bool("has_sample") ?: v2Has?.bool("sample") ?: (sampBestUrl != null),
                width = samp?.int("width"),
                height = samp?.int("height"),
                url = sampBestUrl,
                alternates = video
            )
            duration = meta?.double("duration") ?: obj.double("duration")
        } else {
            val fObj = obj["file"] as? JsonObject
            val pObj = obj["preview"] as? JsonObject
            val sObj = obj["sample"] as? JsonObject
            val alternates = sObj?.get("alternates")?.let {
                runCatching { json.decodeFromJsonElement<SampleAlternates>(it) }.getOrNull()
            }
            file = PostFile(
                width = fObj?.int("width") ?: 0,
                height = fObj?.int("height") ?: 0,
                ext = fObj?.str("ext"),
                size = fObj?.int("size"),
                md5 = fObj?.str("md5"),
                url = fObj?.str("url")
            )
            preview = PostPreview(
                width = pObj?.int("width") ?: 0,
                height = pObj?.int("height") ?: 0,
                url = pObj?.str("url")
            )
            sample = PostSample(
                has = sObj?.bool("has"),
                width = sObj?.int("width"),
                height = sObj?.int("height"),
                url = sObj?.str("url"),
                alternates = alternates
            )
            duration = obj.double("duration")
        }

        val score: PostScore
        val favCount: Int
        val isFavorited: Boolean

        if (v2Stats != null) {
            val sObj = (v2Stats["score"] as? JsonObject) ?: (obj["score"] as? JsonObject)
            score = PostScore(
                up = sObj?.int("up") ?: 0,
                down = sObj?.int("down") ?: 0,
                total = sObj?.int("total") ?: 0
            )
            favCount = v2Stats.int("fav_count") ?: obj.int("fav_count") ?: 0
            isFavorited = v2Stats.bool("is_favorited") ?: obj.bool("is_favorited") ?: false
        } else {
            val sObj = obj["score"] as? JsonObject
            score = PostScore(
                up = sObj?.int("up") ?: 0,
                down = sObj?.int("down") ?: 0,
                total = sObj?.int("total") ?: 0
            )
            favCount = obj.int("fav_count") ?: 0
            isFavorited = obj.bool("is_favorited") ?: false
        }

        val tags = parseTags(obj["tags"])
        val rating = obj.str("rating") ?: "e"

        val relObj = obj["relationships"] as? JsonObject
        val childrenList = relObj?.intList("children") ?: emptyList()
        val relationships = PostRelationships(
            parentId = relObj?.int("parent_id"),
            hasChildren = (relObj?.bool("has_children") == true) ||
                (v2Has?.bool("children") == true) ||
                childrenList.isNotEmpty(),
            hasActiveChildren = (relObj?.bool("has_active_children") == true) ||
                (v2Has?.bool("active_children") == true),
            children = childrenList
        )

        val pools = obj.intList("pools")
        val sources = obj.strList("sources")
        val description = obj.str("description") ?: ""

        return E621Post(
            id = id,
            createdAt = createdAt,
            updatedAt = updatedAt,
            file = file,
            preview = preview,
            sample = sample,
            score = score,
            tags = tags,
            rating = rating,
            favCount = favCount,
            isFavorited = isFavorited,
            relationships = relationships,
            pools = pools,
            sources = sources,
            description = description,
            duration = duration,
            uploaderName = uploaderName
        )
    }

    private fun parseTags(el: JsonElement?): PostTags {
        return when (el) {
            is JsonArray -> PostTags(
                general = el.mapNotNull { (it as? JsonPrimitive)?.content }
            )
            is JsonObject -> PostTags(
                general = el.strList("general"),
                artist = el.strList("artist"),
                contributor = el.strList("contributor"),
                copyright = el.strList("copyright"),
                character = el.strList("character"),
                species = el.strList("species"),
                invalid = el.strList("invalid"),
                meta = el.strList("meta"),
                lore = el.strList("lore")
            )
            else -> PostTags()
        }
    }

    fun parseAutocompleteTags(raw: String): List<AutocompleteTag> {
        return runCatching { json.decodeFromString<List<AutocompleteTag>>(raw) }.getOrDefault(emptyList())
    }

    fun parsePool(raw: String): E621Pool {
        return json.decodeFromString<E621Pool>(raw)
    }

    fun parsePools(raw: String): List<E621Pool> {
        val root = json.parseToJsonElement(raw)
        if (root !is JsonArray) return emptyList()
        return root.mapNotNull { el ->
            runCatching { json.decodeFromJsonElement<E621Pool>(el) }.getOrNull()
        }
    }

    private fun JsonObject.str(key: String): String? {
        val prim = this[key] as? JsonPrimitive ?: return null
        return if (prim.isString) prim.content else null
    }

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject.strList(key: String): List<String> {
        val arr = this[key] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { (it as? JsonPrimitive)?.content }
    }

    private fun JsonObject.intList(key: String): List<Int> {
        val arr = this[key] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
    }
}
