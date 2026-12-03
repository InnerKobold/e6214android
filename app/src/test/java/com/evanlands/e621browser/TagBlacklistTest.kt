package com.evanlands.e621browser

import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PostTags
import com.evanlands.e621browser.data.model.TagBlacklistMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagBlacklistTest {

    private fun samplePost(
        id: Int = 101,
        rating: String = "e",
        general: List<String> = emptyList(),
        artist: List<String> = emptyList(),
        species: List<String> = emptyList(),
        character: List<String> = emptyList(),
        meta: List<String> = emptyList()
    ) = E621Post(
        id = id,
        rating = rating,
        tags = PostTags(
            general = general,
            artist = artist,
            species = species,
            character = character,
            meta = meta
        )
    )

    @Test
    fun matchesSingleTagsAcrossCategoriesCaseInsensitively() {
        val post = samplePost(
            general = listOf("anthro", "solo"),
            artist = listOf("Bad_Artist"),
            species = listOf("canine"),
            character = listOf("Fox_McCloud"),
            meta = listOf("ai_generated")
        )

        assertTrue(TagBlacklistMatcher.isPostBlacklisted(post, listOf("bad_artist"), enabled = true))
        assertTrue(TagBlacklistMatcher.isPostBlacklisted(post, listOf("FOX_MCCLOUD"), enabled = true))
        assertTrue(TagBlacklistMatcher.isPostBlacklisted(post, listOf("ai_generated"), enabled = true))
        assertFalse(TagBlacklistMatcher.isPostBlacklisted(post, listOf("feral"), enabled = true))
        assertFalse(TagBlacklistMatcher.isPostBlacklisted(post, listOf("bad_artist"), enabled = false))
    }

    @Test
    fun matchesCompoundNegatedRatingIdAndWildcardRules() {
        val explicitFeral = samplePost(id = 4200, rating = "e", general = listOf("feral", "male"))
        val safeFeral = samplePost(id = 4201, rating = "s", general = listOf("feral", "cute"))
        val aiPost = samplePost(id = 4202, rating = "q", meta = listOf("ai_generated"))

        assertTrue(TagBlacklistMatcher.isPostBlacklisted(explicitFeral, listOf("feral rating:e"), true))
        assertFalse(TagBlacklistMatcher.isPostBlacklisted(safeFeral, listOf("feral rating:e"), true))

        assertTrue(TagBlacklistMatcher.isPostBlacklisted(explicitFeral, listOf("feral -safe"), true))
        assertTrue(TagBlacklistMatcher.isPostBlacklisted(safeFeral, listOf("feral -male"), true))
        assertFalse(TagBlacklistMatcher.isPostBlacklisted(explicitFeral, listOf("feral -male"), true))

        assertTrue(TagBlacklistMatcher.isPostBlacklisted(aiPost, listOf("ai_*"), true))
        assertTrue(TagBlacklistMatcher.isPostBlacklisted(aiPost, listOf("id:4202"), true))
        assertFalse(TagBlacklistMatcher.isPostBlacklisted(safeFeral, listOf("id:4202"), true))
    }

    @Test
    fun parsesCommasNewlinesCommentsAndDeduplicatesRules() {
        val raw = """
            # my blacklist
            feral, bad_artist
            AI_GENERATED
            ai_generated
              male   rating:e  
        """.trimIndent()

        val parsed = TagBlacklistMatcher.parseInputRules(raw)
        assertEquals(
            listOf("feral", "bad_artist", "AI_GENERATED", "male rating:e"),
            parsed
        )
    }
}
