package com.evanlands.e621browser.data.network

import android.util.Base64
import com.evanlands.e621browser.data.model.AutocompleteTag
import com.evanlands.e621browser.data.model.E621JsonParser
import com.evanlands.e621browser.data.model.E621Pool
import com.evanlands.e621browser.data.model.E621Post
import com.evanlands.e621browser.data.model.PoolCategoryFilter
import com.evanlands.e621browser.data.model.PoolSortOrder
import com.evanlands.e621browser.data.storage.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Dispatcher
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class E621ApiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class MissingCredentials :
        E621ApiException("Please enter your e621 Username and API Key in Settings to manage favorites.")

    class InvalidUrl :
        E621ApiException("Could not construct a valid e621 API URL.")

    class HttpError(val statusCode: Int, serverMessage: String) :
        E621ApiException(formatHttpMessage(statusCode, serverMessage))

    class DecodingError(cause: Throwable) :
        E621ApiException("Failed to parse response from e621: ${cause.localizedDescriptionSafe()}", cause)

    class NetworkError(cause: Throwable) :
        E621ApiException("Network error: ${cause.localizedDescriptionSafe()}", cause)

    companion object {
        private fun formatHttpMessage(code: Int, message: String): String = when (code) {
            401 -> "Authentication failed (HTTP 401). Check your e621 Username and API Key in Settings."
            403 -> "Access denied (HTTP 403). Ensure your User-Agent and API credentials are valid."
            422 -> "Unprocessable request (HTTP 422): $message"
            else -> "e621 API returned HTTP $code: $message"
        }

        private fun Throwable.localizedDescriptionSafe(): String =
            localizedMessage ?: message ?: javaClass.simpleName
    }
}

class E621ApiClient(private val settingsRepository: SettingsRepository) {
    private val rateMutex = Mutex()
    private var lastRequestTimeMs: Long = 0L
    private val minimumIntervalMs: Long = 500L

    val apiClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .dispatcher(Dispatcher().apply {
            maxRequests = 8
            maxRequestsPerHost = 4
        })
        .build()

    val mediaClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .dispatcher(Dispatcher().apply {
            maxRequests = 24
            maxRequestsPerHost = 12
        })
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", settingsRepository.current.userAgent)
                .build()
            chain.proceed(req)
        }
        .build()

    private suspend fun throttleIfNeeded() {
        rateMutex.withLock {
            val now = System.currentTimeMillis()
            val nextAllowed = lastRequestTimeMs + minimumIntervalMs
            if (lastRequestTimeMs > 0L && now < nextAllowed) {
                val wait = nextAllowed - now
                lastRequestTimeMs = nextAllowed
                delay(wait)
            } else {
                lastRequestTimeMs = now
            }
        }
    }

    private fun buildRequest(
        path: String,
        queryParams: List<Pair<String, String>> = emptyList(),
        method: String = "GET",
        requireAuth: Boolean = false,
        formBody: Map<String, String>? = null
    ): Request {
        val settings = settingsRepository.current
        if (requireAuth && !settings.hasCredentials) {
            throw E621ApiException.MissingCredentials()
        }

        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val baseUrl = "https://${settings.host.rawValue}$cleanPath"
        val urlBuilder = baseUrl.toHttpUrlOrNull()?.newBuilder()
            ?: throw E621ApiException.InvalidUrl()
        for ((k, v) in queryParams) {
            urlBuilder.addQueryParameter(k, v)
        }

        val builder = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", settings.userAgent)
            .header("Accept", "application/json")

        if (settings.hasCredentials) {
            val authRaw = "${settings.username.trim()}:${settings.apiKey.trim()}"
            val encoded = Base64.encodeToString(authRaw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            builder.header("Authorization", "Basic $encoded")
        }

        when {
            formBody != null -> {
                val form = FormBody.Builder()
                for ((k, v) in formBody) form.add(k, v)
                builder.method(method, form.build())
            }
            method == "DELETE" -> builder.delete()
            else -> builder.method(method, null)
        }

        return builder.build()
    }

    private suspend fun executeString(request: Request): String {
        throttleIfNeeded()
        return withContext(Dispatchers.IO) {
            val response = try {
                apiClient.newCall(request).execute()
            } catch (e: IOException) {
                throw E621ApiException.NetworkError(e)
            }

            response.use { resp ->
                val bodyStr = resp.body?.string() ?: ""
                if (!resp.isSuccessful) {
                    var serverMsg = resp.message.ifEmpty { "HTTP ${resp.code}" }
                    runCatching {
                        val jsonObj = E621JsonParser.json.parseToJsonElement(bodyStr) as? JsonObject
                        val reason = (jsonObj?.get("reason") as? JsonPrimitive)?.contentOrNull
                        val message = (jsonObj?.get("message") as? JsonPrimitive)?.contentOrNull
                        serverMsg = reason ?: message ?: serverMsg
                    }
                    throw E621ApiException.HttpError(resp.code, serverMsg)
                }
                bodyStr
            }
        }
    }

    // MARK: - Endpoints

    suspend fun fetchPosts(tags: String, page: Int = 1, limit: Int = 75): List<E621Post> {
        val params = mutableListOf(
            "limit" to limit.coerceIn(1, 320).toString(),
            "page" to maxOf(page, 1).toString(),
            "mode" to "extended"
        )
        val trimmed = tags.trim()
        if (trimmed.isNotEmpty()) {
            params.add("tags" to trimmed)
        }
        val req = buildRequest("/posts.json", params)
        val raw = executeString(req)
        return try {
            E621JsonParser.parsePostsResponse(raw)
        } catch (t: Throwable) {
            throw E621ApiException.DecodingError(t)
        }
    }

    suspend fun fetchFavorites(page: Int = 1, limit: Int = 75): List<E621Post> {
        val params = listOf(
            "limit" to limit.coerceIn(1, 320).toString(),
            "page" to maxOf(page, 1).toString()
        )
        val req = buildRequest("/favorites.json", params, requireAuth = true)
        val raw = executeString(req)
        return try {
            E621JsonParser.parsePostsResponse(raw).map { it.copy(isFavorited = true) }
        } catch (t: Throwable) {
            throw E621ApiException.DecodingError(t)
        }
    }

    suspend fun fetchPost(id: Int): E621Post {
        val req = buildRequest("/posts/$id.json", listOf("mode" to "extended"))
        val raw = executeString(req)
        return try {
            E621JsonParser.parseSinglePostResponse(raw)
        } catch (t: Throwable) {
            throw E621ApiException.DecodingError(t)
        }
    }

    suspend fun addFavorite(postId: Int): E621Post? {
        val req = buildRequest(
            path = "/favorites.json",
            method = "POST",
            requireAuth = true,
            formBody = mapOf("post_id" to postId.toString())
        )
        return try {
            val raw = executeString(req)
            runCatching { E621JsonParser.parseSinglePostResponse(raw) }.getOrNull()
        } catch (e: E621ApiException.HttpError) {
            if (e.statusCode == 422 && e.message?.contains("already favorited", ignoreCase = true) == true) {
                null
            } else {
                throw e
            }
        }
    }

    suspend fun removeFavorite(postId: Int) {
        val req = buildRequest(
            path = "/favorites/$postId.json",
            method = "DELETE",
            requireAuth = true
        )
        executeString(req)
    }

    suspend fun autocompleteTags(prefix: String): List<AutocompleteTag> {
        val clean = prefix.trim()
        if (clean.length < 2) return emptyList()
        val req = buildRequest(
            path = "/tags/autocomplete.json",
            queryParams = listOf(
                "search[name_matches]" to clean,
                "expiry" to "7"
            )
        )
        val raw = executeString(req)
        return E621JsonParser.parseAutocompleteTags(raw)
    }

    suspend fun fetchPool(id: Int): E621Pool {
        val req = buildRequest("/pools/$id.json")
        val raw = executeString(req)
        return try {
            E621JsonParser.parsePool(raw)
        } catch (t: Throwable) {
            throw E621ApiException.DecodingError(t)
        }
    }

    suspend fun fetchPoolsByIds(ids: List<Int>): List<E621Pool> {
        if (ids.isEmpty()) return emptyList()
        val req = buildRequest(
            path = "/pools.json",
            queryParams = listOf(
                "search[id]" to ids.joinToString(","),
                "limit" to ids.size.coerceIn(1, 100).toString()
            )
        )
        val raw = executeString(req)
        return try {
            E621JsonParser.parsePools(raw)
        } catch (t: Throwable) {
            throw E621ApiException.DecodingError(t)
        }
    }

    suspend fun fetchPools(
        nameQuery: String = "",
        category: PoolCategoryFilter = PoolCategoryFilter.ALL,
        order: PoolSortOrder = PoolSortOrder.UPDATED_AT,
        page: Int = 1,
        limit: Int = 40
    ): List<E621Pool> {
        val params = mutableListOf(
            "limit" to limit.coerceIn(1, 100).toString(),
            "page" to maxOf(page, 1).toString(),
            "search[order]" to order.rawValue
        )
        val trimmed = nameQuery.trim()
        if (trimmed.isNotEmpty()) {
            params.add("search[name_matches]" to trimmed)
        }
        category.apiValue?.let { params.add("search[category]" to it) }

        val req = buildRequest("/pools.json", params)
        val raw = executeString(req)
        return try {
            E621JsonParser.parsePools(raw)
        } catch (t: Throwable) {
            throw E621ApiException.DecodingError(t)
        }
    }

    suspend fun verifyCredentials(): Int {
        if (!settingsRepository.current.hasCredentials) {
            throw E621ApiException.MissingCredentials()
        }
        val req = buildRequest(
            path = "/favorites.json",
            queryParams = listOf("limit" to "1", "mode" to "extended"),
            requireAuth = true
        )
        val raw = executeString(req)
        return runCatching { E621JsonParser.parsePostsResponse(raw).size }.getOrDefault(1)
    }

    suspend fun downloadMediaBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", settingsRepository.current.userAgent)
            .build()
        val response = try {
            mediaClient.newCall(req).execute()
        } catch (e: IOException) {
            throw E621ApiException.NetworkError(e)
        }
        response.use { resp ->
            if (!resp.isSuccessful) {
                throw E621ApiException.HttpError(resp.code, "Failed to download media")
            }
            resp.body?.bytes() ?: ByteArray(0)
        }
    }
}
