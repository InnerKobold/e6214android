package com.evanlands.e621browser.data.model

import com.evanlands.e621browser.data.storage.AppSettingsState
import java.util.Locale

object TagBlacklistMatcher {

    fun normalizeRule(raw: String): String =
        raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    fun parseInputRules(rawInput: String): List<String> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        for (line in rawInput.split('\n', '\r', ',')) {
            val cleaned = normalizeRule(line)
            if (cleaned.isEmpty() || cleaned.startsWith("#")) continue
            val key = cleaned.lowercase(Locale.US)
            if (seen.add(key)) {
                result.add(cleaned)
            }
        }
        return result
    }

    fun isPostBlacklisted(
        post: E621Post,
        rules: List<String>,
        enabled: Boolean = true
    ): Boolean {
        if (!enabled || rules.isEmpty()) return false
        val postTags = post.tags.allTagSetLowercase
        return rules.any { rule -> matchesRule(post, postTags, rule) }
    }

    fun matchesRule(post: E621Post, rule: String): Boolean =
        matchesRule(post, post.tags.allTagSetLowercase, rule)

    private fun matchesRule(
        post: E621Post,
        postTagsLower: Set<String>,
        rule: String
    ): Boolean {
        val tokens = rule.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false

        for (rawToken in tokens) {
            val negated = rawToken.startsWith("-") && rawToken.length > 1
            val token = (if (negated) rawToken.drop(1) else rawToken).lowercase(Locale.US)
            val matched = matchesSingleToken(post, postTagsLower, token)
            if (negated && matched) return false
            if (!negated && !matched) return false
        }
        return true
    }

    private fun matchesSingleToken(
        post: E621Post,
        postTagsLower: Set<String>,
        tokenLower: String
    ): Boolean {
        if (tokenLower.startsWith("rating:")) {
            val target = tokenLower.removePrefix("rating:")
            val postRating = post.rating.lowercase(Locale.US)
            return when (target) {
                "s", "safe" -> postRating == "s"
                "q", "questionable" -> postRating == "q"
                "e", "explicit" -> postRating == "e"
                else -> postRating == target
            }
        }

        if (tokenLower.startsWith("id:")) {
            val targetId = tokenLower.removePrefix("id:").toIntOrNull()
            return targetId != null && post.id == targetId
        }

        if (tokenLower.contains('*')) {
            val pattern = wildcardToRegex(tokenLower)
            return postTagsLower.any { pattern.matches(it) }
        }

        return postTagsLower.contains(tokenLower)
    }

    private fun wildcardToRegex(globLower: String): Regex {
        val sb = StringBuilder("^")
        for (ch in globLower) {
            if (ch == '*') {
                sb.append(".*")
            } else {
                sb.append(Regex.escape(ch.toString()))
            }
        }
        sb.append("$")
        return Regex(sb.toString())
    }
}

fun List<E621Post>.filterOutBlacklisted(settings: AppSettingsState): List<E621Post> {
    if (!settings.blacklistEnabled || settings.blacklistedTags.isEmpty()) return this
    return filterNot { TagBlacklistMatcher.isPostBlacklisted(it, settings.blacklistedTags, enabled = true) }
}
