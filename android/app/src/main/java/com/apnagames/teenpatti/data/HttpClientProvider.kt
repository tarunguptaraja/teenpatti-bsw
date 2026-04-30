package com.apnagames.teenpatti.data

import android.content.Context
import com.apnagames.teenpatti.data.HttpClientProvider.client
import com.apnagames.teenpatti.data.HttpClientProvider.init
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.Authenticator
import okhttp3.Cache
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Application-wide OkHttpClient singleton with a 10 MB disk cache.
 *
 * **Why a shared client?**
 * Each `OkHttpClient()` call allocates a thread pool and connection pool.
 * Sharing one instance across all API objects reuses those resources and
 * lets OkHttp's connection multiplexing work across all endpoints.
 *
 * **Disk cache (10 MB)**
 * OkHttp automatically honours `Cache-Control` and `ETag` headers returned
 * by the server:
 * - `Cache-Control: public, max-age=1800` → served from disk for 30 minutes.
 * - `ETag: "catalog-1234567890"` + `If-None-Match` → server returns 304 and
 *   OkHttp serves the cached body; saves bandwidth on slow connections.
 *
 * **Initialisation**
 * Call [init] once from `MainActivity.onCreate()` before any API object is used.
 * All API singletons reference [client] lazily; they will fall back to a
 * (cache-less) default client if `init` is somehow skipped.
 */
object HttpClientProvider {

    /** 10 MB disk cache — comfortably holds all static config responses. */
    private const val CACHE_SIZE_BYTES = 10L * 1024L * 1024L

    @Volatile
    private var _client: OkHttpClient? = null

    /**
     * The shared client.  Returns a cache-less fallback if [init] was not called.
     */
    val client: OkHttpClient
        get() = _client ?: buildClient(cache = null)

    /**
     * Creates the shared [OkHttpClient] with a disk cache rooted in [context]'s
     * cache directory.  Safe to call multiple times — only runs once.
     *
     * @param context Application or Activity context (application context is used internally).
     */
    fun init(context: Context) {
        if (_client != null) return
        synchronized(this) {
            if (_client != null) return
            val cacheDir = File(context.applicationContext.cacheDir, "okhttp_cache")
            _client = buildClient(cache = Cache(cacheDir, CACHE_SIZE_BYTES))
        }
    }

    private fun buildClient(cache: Cache?): OkHttpClient {
        val builder = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS).authenticator(RefreshTokenAuthenticator)
            .addInterceptor { chain ->
                val original = chain.request()
                val updated = maybeAttachJwt(original)
                proceedWithDevFallback(chain, updated)
            }
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        builder.addInterceptor(logging)
        if (cache != null) {
            builder.cache(cache)
        }
        return builder.build()
    }

    private fun maybeAttachJwt(request: Request): Request {
        val path = request.url.encodedPath
        if (path == "/v1/auth/guest" || path == "/v1/auth/play-games") {
            return request
        }
        val token = AuthTokenStore.jwt
        if (token.isNullOrBlank()) {
            return request
        }
        return request.newBuilder().header("Authorization", "Bearer $token").build()
    }

    private fun proceedWithDevFallback(chain: Interceptor.Chain, request: Request): Response {
        return try {
            chain.proceed(request)
        } catch (firstError: IOException) {
            val configuredBase = BackendConfig.httpUrl().toHttpUrlOrNull() ?: throw firstError
            if (!configuredBase.isLocalDevBase()) throw firstError
            if (!request.targets(configuredBase)) throw firstError

            var lastError: IOException = firstError
            for (candidate in BackendConfig.devFallbackHttpUrls()) {
                val candidateBase = candidate.toHttpUrlOrNull() ?: continue
                if (request.targets(candidateBase)) continue

                val retryRequest = request.withBase(candidateBase)
                try {
                    val response = chain.proceed(retryRequest)
                    BackendConfig.updateHttpUrl(candidateBase.toBaseString())
                    return response
                } catch (retryError: IOException) {
                    lastError = retryError
                }
            }
            throw lastError
        }
    }

    private fun Request.targets(base: HttpUrl): Boolean {
        return url.scheme == base.scheme && url.host == base.host && url.port == base.port
    }

    private fun Request.withBase(base: HttpUrl): Request {
        val rewritten = url.newBuilder().scheme(base.scheme).host(base.host).port(base.port).build()
        return newBuilder().url(rewritten).build()
    }

    private fun HttpUrl.toBaseString(): String {
        val defaultPort = when (scheme) {
            "https" -> 443
            else -> 80
        }
        return if (port == defaultPort) {
            "$scheme://$host"
        } else {
            "$scheme://$host:$port"
        }
    }

    private fun HttpUrl.isLocalDevBase(): Boolean {
        val h = host.lowercase()
        if (scheme != "http") return false
        if (h == "localhost" || h == "127.0.0.1" || h == "10.0.2.2") return true
        if (h.startsWith("192.168.")) return true
        if (h.startsWith("10.")) return true
        if (h.startsWith("172.")) {
            val second = h.split(".").getOrNull(1)?.toIntOrNull() ?: return false
            if (second in 16..31) return true
        }
        return false
    }
}

private object RefreshTokenAuthenticator : Authenticator {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Any()
    private val refreshClient: OkHttpClient =
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS).build()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (path == "/v1/auth/guest" || path == "/v1/auth/play-games" || path == "/v1/auth/refresh") {
            if (path == "/v1/auth/refresh") {
                AuthTokenStore.clear()
            }
            return null
        }
        if (responseCount(response) >= 2) {
            return null
        }

        val requestAuth = response.request.header("Authorization")
        if (requestAuth.isNullOrBlank()) {
            return null
        }

        val currentToken = AuthTokenStore.jwt
        if (currentToken.isNullOrBlank()) {
            return null
        }

        val expectedAuth = "Bearer $currentToken"
        if (requestAuth != expectedAuth) {
            return response.request.newBuilder().header("Authorization", expectedAuth).build()
        }

        val refreshed = synchronized(refreshMutex) {
            val latestToken = AuthTokenStore.jwt
            if (!latestToken.isNullOrBlank() && latestToken != currentToken) {
                latestToken
            } else {
                refreshTokenBlocking(currentToken)
            }
        } ?: run {
            AuthTokenStore.clear()
            return null
        }

        return response.request.newBuilder().header("Authorization", "Bearer $refreshed").build()
    }

    private fun refreshTokenBlocking(token: String): String? {
        val req = Request.Builder().url("${BackendConfig.httpUrl().trimEnd('/')}/v1/auth/refresh")
            .post("{}".toRequestBody(jsonMedia)).header("Authorization", "Bearer $token").build()

        return runCatching {
            refreshClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val refreshed = json.optString("token")
                if (refreshed.isBlank()) return null
                val userID = json.optString("user_id")
                AuthTokenStore.jwt = refreshed
                if (userID.isNotBlank()) {
                    AuthTokenStore.userId = userID
                }
                refreshed
            }
        }.getOrNull()
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
