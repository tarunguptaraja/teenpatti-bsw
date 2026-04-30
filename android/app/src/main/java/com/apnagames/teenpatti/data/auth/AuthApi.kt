package com.apnagames.teenpatti.data.auth

import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.HttpClientProvider
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

/**
 * Low-level auth REST calls. Runs on whatever dispatcher the caller provides
 * (always call from a coroutine / IO thread).
 */
object AuthApi {

    data class AuthResult(
        val token: String,
        val userId: String,
        val playerTag: String = "",
        val banned: Boolean = false,
        val banReason: String = ""
    )

    sealed class AuthError(message: String, cause: Throwable? = null) : Exception(message, cause) {
        class HttpError(val code: Int, val body: String) :
            AuthError("HTTP $code: $body")
        class NetworkError(cause: Throwable) :
            AuthError("Network error: ${cause.message}", cause)
        /** Server returned HTTP 403 with INTEGRITY_FAILED — device/app failed Play Integrity check. */
        class IntegrityFailed :
            AuthError("Device integrity check failed")
    }

    private val client get() = HttpClientProvider.client
    private val JSON = "application/json; charset=utf-8".toMediaType()

    /**
     * Exchanges a Play Games server auth code for a backend JWT.
     * The server verifies the code with Google and returns a token for the linked account.
     * [integrityToken] is an optional Play Integrity token; the server uses it to verify
     * device/app health. Null means unverified (always allowed in log mode, never in block mode).
     */
    suspend fun playGamesLogin(
        serverAuthCode: String,
        referralCode: String? = null,
        integrityToken: String? = null,
    ): AuthResult {
        val bodyJson = JSONObject().put("server_auth_code", serverAuthCode)
        val normalizedReferral = referralCode
            ?.trim()
            ?.removePrefix("#")
            ?.uppercase(Locale.US)
            ?.takeIf { it.isNotBlank() }
        if (normalizedReferral != null) {
            bodyJson.put("referral_code", normalizedReferral)
        }
        if (!integrityToken.isNullOrBlank()) {
            bodyJson.put("integrity_token", integrityToken)
        }
        val body = bodyJson.toString()
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/auth/play-games")
            .post(body.toRequestBody(JSON))
            .build()
        return executeAuthRequest(request, allowDev404Fallback = true)
    }

    /**
     * Logs in as a guest identified by [deviceId].
     * [integrityToken] is an optional Play Integrity token for device/app health verification.
     */
    suspend fun guestLogin(
        deviceId: String,
        referralCode: String? = null,
        integrityToken: String? = null,
    ): AuthResult {
        val bodyJson = JSONObject().put("device_id", deviceId)
        val normalizedReferral = referralCode
            ?.trim()
            ?.removePrefix("#")
            ?.uppercase(Locale.US)
            ?.takeIf { it.isNotBlank() }
        if (normalizedReferral != null) {
            bodyJson.put("referral_code", normalizedReferral)
        }
        if (!integrityToken.isNullOrBlank()) {
            bodyJson.put("integrity_token", integrityToken)
        }
        val body = bodyJson.toString()
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/auth/guest")
            .post(body.toRequestBody(JSON))
            .build()
        return executeAuthRequest(request, allowDev404Fallback = true)
    }

    suspend fun refreshToken(currentJwt: String): AuthResult {
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/auth/refresh")
            .post("{}".toRequestBody(JSON))
            .addHeader("Authorization", "Bearer $currentJwt")
            .build()
        return executeAuthRequest(request, allowDev404Fallback = true)
    }

    private fun executeAuthRequest(request: Request, allowDev404Fallback: Boolean = false): AuthResult {
        return try {
            executeAuthRequestOnce(request)
        } catch (err: AuthError.HttpError) {
            if (allowDev404Fallback && err.code == 404) {
                retryAuthWithDevFallbacks(request)?.let { return it }
            }
            throw err
        }
    }

    private fun executeAuthRequestOnce(request: Request): AuthResult {
        val response = try {
            client.newCall(request).execute()
        } catch (e: Exception) {
            throw AuthError.NetworkError(e)
        }
        response.use {
            val responseBody = it.body?.string() ?: ""
            if (!it.isSuccessful) {
                // Detect Play Integrity block before falling through to generic HttpError.
                if (it.code == 403) {
                    val errorCode = runCatching {
                        JSONObject(responseBody).optJSONObject("error")?.optString("code")
                    }.getOrNull()
                    if (errorCode == "INTEGRITY_FAILED") throw AuthError.IntegrityFailed()
                }
                throw AuthError.HttpError(it.code, responseBody)
            }
            val json = JSONObject(responseBody)
            return AuthResult(
                token     = json.getString("token"),
                userId    = json.getString("user_id"),
                playerTag = json.optString("player_tag", ""),
                banned    = json.optBoolean("banned", false),
                banReason = json.optString("ban_reason", "")
            )
        }
    }

    private fun retryAuthWithDevFallbacks(originalRequest: Request): AuthResult? {
        val currentBase = BackendConfig.httpUrl().toHttpUrlOrNull() ?: return null
        if (!currentBase.isLocalDevBase()) return null
        if (!originalRequest.targets(currentBase)) return null

        for (candidate in BackendConfig.devFallbackHttpUrls()) {
            val candidateBase = candidate.toHttpUrlOrNull() ?: continue
            if (originalRequest.targets(candidateBase)) continue
            val retryRequest = originalRequest.withBase(candidateBase)
            val retry = runCatching { executeAuthRequestOnce(retryRequest) }.getOrNull()
            if (retry != null) {
                BackendConfig.updateHttpUrl(candidateBase.toBaseString())
                return retry
            }
        }
        return null
    }

    private fun Request.targets(base: HttpUrl): Boolean {
        return url.scheme == base.scheme &&
            url.host == base.host &&
            url.port == base.port
    }

    private fun Request.withBase(base: HttpUrl): Request {
        val rewritten = url.newBuilder()
            .scheme(base.scheme)
            .host(base.host)
            .port(base.port)
            .build()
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
