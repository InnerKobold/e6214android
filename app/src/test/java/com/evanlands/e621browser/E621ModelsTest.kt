package com.evanlands.e621browser

import com.evanlands.e621browser.data.model.BrowseLayoutMode
import com.evanlands.e621browser.data.model.E621JsonParser
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.E621UserDataBackup
import com.evanlands.e621browser.data.model.FilenameFormatPreset
import com.evanlands.e621browser.data.model.FollowedPoolFilenameStyle
import com.evanlands.e621browser.data.model.FollowedPoolSubscription
import com.evanlands.e621browser.data.model.FollowedTagSubscription
import com.evanlands.e621browser.data.model.PostFile
import com.evanlands.e621browser.data.model.PostPreview
import com.evanlands.e621browser.data.model.PostRatingFilter
import com.evanlands.e621browser.data.model.PostSample
import com.evanlands.e621browser.data.model.PostSortOrder
import com.evanlands.e621browser.viewmodel.GridDensity
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class E621ModelsTest {

    @Test
    fun parsesV2TopLevelArrayPostsAndLossyElements() {
        val raw = """
        [
          {
            "id": 1001,
            "rating": "s",
            "files": {
              "meta": {"md5": "9e107d9d372bb6826bd81d3542a419d6", "ext": "png", "size": 2048, "has_sample": true},
              "original": {"width": 1200, "height": 900, "url": null},
              "preview": {"width": 150, "height": 112, "jpg": "https://static1.e621.net/data/preview/9e/10/9e107d9d372bb6826bd81d3542a419d6.jpg"},
              "sample": {"width": 850, "height": 637, "webp": "https://static1.e621.net/data/sample/9e/10/9e107d9d372bb6826bd81d3542a419d6.webp"}
            },
            "stats": {
              "score": {"up": 15, "down": -1, "total": 14},
              "fav_count": 32,
              "is_favorited": true
            },
            "tags": {
              "artist": ["example_artist"],
              "contributor": ["helper_user"],
              "character": ["fox_mccloud"],
              "species": ["canine"],
              "general": ["solo", "smile"]
            },
            "relationships": {"parent_id": 999, "children": [1002]},
            "has": {"children": true, "sample": true}
          },
          {"invalid_object_without_id": true}
        ]
        """.trimIndent()

        val posts = E621JsonParser.parsePostsResponse(raw)
        assertEquals(1, posts.size)
        val post = posts.first()
        assertEquals(1001, post.id)
        assertEquals("Safe", post.ratingDisplay)
        assertEquals(14, post.score.total)
        assertEquals(32, post.favCount)
        assertTrue(post.isFavorited)
        assertEquals("example_artist", post.artistSummary)
        assertEquals(
            "https://static1.e621.net/data/9e/10/9e107d9d372bb6826bd81d3542a419d6.png",
            post.resolvedFileUrl
        )
        assertEquals(
            "https://static1.e621.net/data/sample/9e/10/9e107d9d372bb6826bd81d3542a419d6.webp",
            post.resolvedSampleUrl
        )
        assertEquals(999, post.relationships.parentId)
        assertTrue(post.relationships.hasChildren)
    }

    @Test
    fun parsesV1WrappedPostsAndFlatModeBasicTags() {
        val raw = """
        {
          "posts": [
            {
              "id": 2002,
              "rating": "q",
              "file": {"width": 800, "height": 600, "ext": "webm", "size": 4096, "md5": "abcd1234"},
              "preview": {"width": 150, "height": 112, "url": null},
              "sample": {
                "has": true,
                "alternates": {
                  "variants": {
                    "mp4": {"url": "https://static1.e621.net/data/ab/cd/abcd1234.mp4"}
                  }
                }
              },
              "score": {"up": 5, "down": 0, "total": 5},
              "fav_count": 10,
              "is_favorited": false,
              "tags": ["wolf", "animated"]
            }
          ]
        }
        """.trimIndent()

        val posts = E621JsonParser.parsePostsResponse(raw)
        assertEquals(1, posts.size)
        val post = posts.first()
        assertTrue(post.isVideo)
        assertFalse(post.isAnimatedGif)
        assertEquals("https://static1.e621.net/data/ab/cd/abcd1234.mp4", post.mp4VideoUrl)
        assertEquals(listOf("wolf", "animated"), post.tags.general)
    }

    @Test
    fun formatsFilenamesAndPoolPagesCorrectly() {
        val raw = """
        {
          "id": 4829104,
          "rating": "s",
          "file": {"width": 1000, "height": 1000, "ext": "png", "md5": "9e107d9d372bb6826bd81d3542a419d6"},
          "score": {"total": 245},
          "tags": {"artist": ["example_artist"], "character": ["fox_mccloud"], "species": ["canine"]}
        }
        """.trimIndent()
        val post = E621JsonParser.parseSinglePostResponse(raw)

        assertEquals(
            "9e107d9d372bb6826bd81d3542a419d6.png",
            post.formattedFilename(FilenameFormatPreset.MD5, "{md5}")
        )
        assertEquals(
            "example_artist_4829104.png",
            post.formattedFilename(FilenameFormatPreset.ARTIST_AND_ID, "")
        )
        assertEquals(
            "4829104_example_artist_fox_mccloud.png",
            post.formattedFilename(FilenameFormatPreset.ID_ARTIST_CHARACTER, "")
        )
        assertEquals(
            "001.png",
            FollowedPoolFilenameStyle.PAGE_NUMBER_ONLY.formatFilename(1, 25, 4829104, "png")
        )
        assertEquals(
            "0007_4829104.jpg",
            FollowedPoolFilenameStyle.PAGE_NUMBER_AND_POST_ID.formatFilename(7, 1200, 4829104, "JPG")
        )
    }

    @Test
    fun backupJsonMatchesMacSchema() {
        val backup = E621UserDataBackup(
            savedSearches = listOf("order:rank", "wolf"),
            followedTags = listOf(
                FollowedTagSubscription(id = "11111111-1111-1111-1111-111111111111", query = "wolf", baselinePostId = 5000)
            ),
            followedPools = listOf(
                FollowedPoolSubscription(poolId = 42, poolName = "test_pool", baselinePostIds = listOf(1, 2, 3))
            )
        )
        val encoded = E621JsonParser.json.encodeToString(backup)
        assertTrue(encoded.contains("\"saved_searches\""))
        assertTrue(encoded.contains("\"followed_tags\""))
        assertTrue(encoded.contains("\"followed_pools\""))

        val decoded = E621JsonParser.json.decodeFromString<E621UserDataBackup>(encoded)
        assertEquals(2, decoded.savedSearches.size)
        assertEquals("wolf", decoded.followedTags.first().query)
        assertEquals(42, decoded.followedPools.first().poolId)
    }

    @Test
    fun computesDisplayAspectRatioWithFallbacksAndClamping() {
        val portrait = E621Post(id = 1, file = PostFile(width = 800, height = 1600))
        assertEquals(0.5f, portrait.displayAspectRatio, 0.001f)

        val landscape = E621Post(id = 2, file = PostFile(width = 1920, height = 1080))
        assertEquals(1.7777f, landscape.displayAspectRatio, 0.001f)

        val sampleFallback = E621Post(id = 3, sample = PostSample(width = 600, height = 800))
        assertEquals(0.75f, sampleFallback.displayAspectRatio, 0.001f)

        val previewFallback = E621Post(id = 4, preview = PostPreview(width = 150, height = 100))
        assertEquals(1.5f, previewFallback.displayAspectRatio, 0.001f)

        val missingDims = E621Post(id = 5)
        assertEquals(1f, missingDims.displayAspectRatio, 0.001f)

        val ultraTall = E621Post(id = 6, file = PostFile(width = 200, height = 2000))
        assertEquals(0.42f, ultraTall.displayAspectRatio, 0.001f)

        val ultraWide = E621Post(id = 7, file = PostFile(width = 4000, height = 500))
        assertEquals(2.4f, ultraWide.displayAspectRatio, 0.001f)
    }

    @Test
    fun supportsFavoritesSortOrderAndClientSideRatingFiltering() {
        assertTrue(PostSortOrder.RECENTLY_FAVORITED.favoritesOnly)
        assertFalse(PostSortOrder.browseEntries.contains(PostSortOrder.RECENTLY_FAVORITED))
        assertEquals(PostSortOrder.NEWEST, PostSortOrder.fromRaw("Recently Favorited"))
        assertEquals(PostSortOrder.SCORE, PostSortOrder.fromRaw("Highest Score"))

        assertTrue(PostRatingFilter.ALL.matches("e"))
        assertTrue(PostRatingFilter.SAFE.matches("s"))
        assertFalse(PostRatingFilter.SAFE.matches("q"))
        assertTrue(PostRatingFilter.QUESTIONABLE.matches("q"))
        assertTrue(PostRatingFilter.EXPLICIT.matches("e"))
        assertTrue(PostRatingFilter.SAFE_QUESTIONABLE.matches("s"))
        assertTrue(PostRatingFilter.SAFE_QUESTIONABLE.matches("q"))
        assertFalse(PostRatingFilter.SAFE_QUESTIONABLE.matches("e"))
    }

    @Test
    fun parsesPersistedDisplaySettingEnumsSafely() {
        assertEquals(GridDensity.COMPACT, GridDensity.fromName("COMPACT"))
        assertEquals(GridDensity.LARGE, GridDensity.fromName("large"))
        assertEquals(GridDensity.MEDIUM, GridDensity.fromName("unknown"))
        assertEquals(GridDensity.MEDIUM, GridDensity.fromName(null))

        assertEquals(BrowseLayoutMode.GALLERY, BrowseLayoutMode.fromRaw("Gallery"))
        assertEquals(BrowseLayoutMode.GALLERY, BrowseLayoutMode.fromRaw("GALLERY"))
        assertEquals(BrowseLayoutMode.GRID, BrowseLayoutMode.fromRaw(null))

        assertEquals(PostRatingFilter.SAFE_QUESTIONABLE, PostRatingFilter.fromName("SAFE_QUESTIONABLE"))
        assertEquals(PostRatingFilter.SAFE, PostRatingFilter.fromName("safe"))
        assertEquals(PostRatingFilter.ALL, PostRatingFilter.fromName("invalid"))
    }
}
