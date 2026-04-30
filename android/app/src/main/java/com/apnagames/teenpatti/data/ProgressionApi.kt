package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the progression endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET  /v1/progression            — player's current level, XP, and progress
 *   POST /v1/progression/event      — record a game event to earn XP
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object ProgressionApi {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    // ── Result data class ──────────────────────────────────────────────────────

    data class ProgressionResult(
        val level: Int,
        val currentLevelXP: Long,
        val totalXP: Long,
        val nextLevelXPRequired: Long?,  // null at max level
        val xpRemainingToNextLevel: Long,
        val progressPercent: Int          // 0–100
    )

    // ── API calls ──────────────────────────────────────────────────────────────

    /**
     * Fetches the authenticated player's current progression state.
     */
    fun fetchProgression(): ProgressionResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/progression")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val nextXp = if (json.isNull("nextLevelXpRequired")) null
                         else json.optLong("nextLevelXpRequired")
            return ProgressionResult(
                level                 = json.optInt("level", 1),
                currentLevelXP        = json.optLong("currentLevelXp", 0L),
                totalXP               = json.optLong("totalXp", 0L),
                nextLevelXPRequired   = nextXp,
                xpRemainingToNextLevel = json.optLong("xpRemainingToNextLevel", 0L),
                progressPercent       = json.optInt("progressPercent", 0)
            )
        }
    }

    /**
     * Records a game event to earn XP. Pass [matchId] to ensure idempotency
     * (same matchId + eventType is never processed twice).
     *
     * Returns the updated [ProgressionResult], or null on failure (non-throwing).
     */
    fun recordEvent(eventType: String, matchId: String): ProgressionResult? {
        val token = AuthTokenStore.jwt ?: return null

        val body = JSONObject()
            .put("eventType", eventType)
            .put("matchId", matchId)
            .toString()
            .toRequestBody(JSON_MEDIA)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/progression/event")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                // Response may or may not include progression data
                if (!json.has("level")) return@use null
                val nextXp = if (json.isNull("nextLevelXpRequired")) null
                             else json.optLong("nextLevelXpRequired")
                ProgressionResult(
                    level                 = json.optInt("level", 1),
                    currentLevelXP        = json.optLong("currentLevelXp", 0L),
                    totalXP               = json.optLong("totalXp", 0L),
                    nextLevelXPRequired   = nextXp,
                    xpRemainingToNextLevel = json.optLong("xpRemainingToNextLevel", 0L),
                    progressPercent       = json.optInt("progressPercent", 0)
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
