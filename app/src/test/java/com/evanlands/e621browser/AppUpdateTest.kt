package com.evanlands.e621browser

import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.update.AppUpdateManager
import com.evanlands.e621browser.data.update.SemVerComparator
import com.evanlands.e621browser.viewmodel.FullscreenViewerContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(SemVerComparator.isNewer("1.0.2", "1.0.1"))
        assertTrue(SemVerComparator.isNewer("v1.0.2", "1.0.1"))
        assertTrue(SemVerComparator.isNewer("v1.1.0", "1.0.9"))
        assertTrue(SemVerComparator.isNewer("2.0.0", "1.9.9"))
        assertTrue(SemVerComparator.isNewer("1.0.1.1", "1.0.1"))
        assertTrue(SemVerComparator.isNewer("v1.0.2-beta.1", "1.0.1"))

        assertFalse(SemVerComparator.isNewer("v1.0.1", "1.0.1"))
        assertFalse(SemVerComparator.isNewer("1.0.1", "1.0.1"))
        assertFalse(SemVerComparator.isNewer("1.0.0", "1.0.1"))
        assertFalse(SemVerComparator.isNewer("v0.9.9", "1.0.1"))
        assertFalse(SemVerComparator.isNewer("invalid", "1.0.1"))
    }

    @Test
    fun parsesGitHubLatestReleaseAndPicksApkAsset() {
        val rawJson = """
        {
          "tag_name": "v1.0.2",
          "name": "e621 Browser v1.0.2",
          "body": "- Swipeable fullscreen viewer\n- Slide-in info panel\n- GitHub OTA updates",
          "html_url": "https://github.com/InnerKobold/e6214android/releases/tag/v1.0.2",
          "draft": false,
          "prerelease": false,
          "assets": [
            {
              "name": "checksums.txt",
              "browser_download_url": "https://github.com/InnerKobold/e6214android/releases/download/v1.0.2/checksums.txt",
              "size": 128,
              "content_type": "text/plain"
            },
            {
              "name": "E621Browser-v1.0.2-android.apk",
              "browser_download_url": "https://github.com/InnerKobold/e6214android/releases/download/v1.0.2/E621Browser-v1.0.2-android.apk",
              "size": 5500000,
              "content_type": "application/vnd.android.package-archive"
            }
          ]
        }
        """.trimIndent()

        val release = AppUpdateManager.parseReleaseJson(rawJson)
        assertNotNull(release)
        release!!
        assertEquals("1.0.2", release.versionName)
        assertEquals("v1.0.2", release.tagName)
        assertEquals("E621Browser-v1.0.2-android.apk", release.apkFileName)
        assertEquals(
            "https://github.com/InnerKobold/e6214android/releases/download/v1.0.2/E621Browser-v1.0.2-android.apk",
            release.apkDownloadUrl
        )
        assertEquals(5500000L, release.apkSizeBytes)
        assertTrue(release.releaseNotes.contains("Swipeable fullscreen viewer"))
    }

    @Test
    fun ignoresDraftPrereleaseOrMissingApk() {
        val draftJson = """{"tag_name":"v1.0.2","draft":true,"assets":[{"name":"app.apk","browser_download_url":"https://example.com/app.apk"}]}"""
        assertNull(AppUpdateManager.parseReleaseJson(draftJson))

        val noApkJson = """{"tag_name":"v1.0.2","draft":false,"assets":[{"name":"notes.txt","browser_download_url":"https://example.com/notes.txt"}]}"""
        assertNull(AppUpdateManager.parseReleaseJson(noApkJson))
    }

    @Test
    fun fullscreenContextClampsCurrentPostSafely() {
        val posts = listOf(E621Post(id = 10), E621Post(id = 20), E621Post(id = 30))
        val valid = FullscreenViewerContext(posts = posts, currentIndex = 1)
        assertEquals(20, valid.currentPost?.id)

        val high = FullscreenViewerContext(posts = posts, currentIndex = 99)
        assertEquals(30, high.currentPost?.id)

        val low = FullscreenViewerContext(posts = posts, currentIndex = -5)
        assertEquals(10, low.currentPost?.id)

        val empty = FullscreenViewerContext(posts = emptyList(), currentIndex = 0)
        assertNull(empty.currentPost)
    }
}
