package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the daily-reward endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET  /v1/daily-reward/state   — streak state + level-scaled 7-day rewards
 *   POST /v1/daily-reward/claim   — claim today's reward (optional 2× video bonus)
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object DailyRewardApi {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    // ── Result data classes ────────────────────────────────────────────────────

    data class ServerDayReward(
        val day: Int,
        val baseChips: Long,
        val totalChips: Long, // baseChips * level multiplier
        val isChest: Boolean
    )

    data class StateResult(
        val streakDay: Int,
        val canClaimToday: Boolean,
        val alreadyClaimedToday: Boolean,
        val days: List<ServerDayReward>,
        val tierLabel: String,
        val rewardMultiplier: Double,
        val playerLevel: Int,
        val videoDoubleEnabled: Boolean,
        val nextClaimAt: String    // ISO-8601 UTC; empty when not yet claimed today
    )

    data class ClaimResult(
        val day: Int,
        val baseChips: Long,
        val totalChips: Long,
        val tierLabel: String,
        val videoDoubled: Boolean,
        val newStreakDay: Int
    )

    // ── API calls ──────────────────────────────────────────────────────────────

    /**
     * Fetches the player's daily reward state including streak day, whether
     * they can claim today, and the level-scaled reward amounts for all 7 days.
     */
    fun fetchState(): StateResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/daily-reward/state")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val arr = json.optJSONArray("days")
            val days = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val d = arr.getJSONObject(i)
                        add(ServerDayReward(
                            day        = d.optInt("day", i + 1),
                            baseChips  = d.optLong("baseChips", 0L),
                            totalChips = d.optLong("totalChips", 0L),
                            isChest    = d.optBoolean("isChest", false)
                        ))
                    }
                }
            }
            return StateResult(
                streakDay            = json.optInt("streakDay", 1),
                canClaimToday        = json.optBoolean("canClaimToday", false),
                alreadyClaimedToday  = json.optBoolean("alreadyClaimedToday", false),
                days                 = days,
                tierLabel            = json.optString("tierLabel", ""),
                rewardMultiplier     = json.optDouble("rewardMultiplier", 1.0),
                playerLevel          = json.optInt("playerLevel", 1),
                videoDoubleEnabled   = json.optBoolean("videoDoubleEnabled", true),
                nextClaimAt          = json.optString("nextClaimAt", "")
            )
        }
    }

    /**
     * Claims today's daily reward.
     * Pass [videoDoubled] = true after the player successfully watches a rewarded ad.
     * Returns [ClaimResult] on success, or null if already claimed / not authenticated.
     */
    fun claim(videoDoubled: Boolean = false): ClaimResult? {
        val token = AuthTokenStore.jwt ?: return null

        val body = JSONObject().put("videoDoubled", videoDoubled).toString()
            .toRequestBody(JSON_MEDIA)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/daily-reward/claim")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                ClaimResult(
                    day          = json.optInt("day", 1),
                    baseChips    = json.optLong("baseChips", 0L),
                    totalChips   = json.optLong("totalChips", 0L),
                    tierLabel    = json.optString("tierLabel", ""),
                    videoDoubled = json.optBoolean("videoDoubled", false),
                    newStreakDay  = json.optInt("newStreakDay", 1)
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
