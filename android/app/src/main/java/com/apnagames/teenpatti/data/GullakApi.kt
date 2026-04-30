package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the server-authoritative Gullak (piggy bank) endpoints.
 *
 * Endpoints (JWT-protected):
 *   GET  /v1/gullak/status          — player's live gullak tiers (with accumulation)
 *   POST /v1/gullak/break/{tierId}  — claim stored chips for a tier
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object GullakApi {

    private val JSON = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    // ── Data classes ──────────────────────────────────────────────────────────

    data class GullakTierStatus(
        val tierId: String,
        val displayName: String,
        val isUnlocked: Boolean,
        val storedChips: Long,
        val maxStoredChips: Long,
        val accumulationPerMinute: Long,
        val breakPriceRupees: Int,
        val minIapCount: Int,
        val progress: Float     // 0f..1f
    )

    data class StatusResult(
        val tiers: List<GullakTierStatus>,
        val iapCount: Int
    )

    data class BreakResult(
        val tierId: String,
        val claimedChips: Long
    )

    // ── API calls ─────────────────────────────────────────────────────────────

    /**
     * Fetches all active gullak tiers with real-time accumulation applied server-side.
     */
    fun fetchStatus(): StatusResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/gullak/status")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: gullak status failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            val iapCount = root.optInt("iapCount", 0)
            val arr = root.optJSONArray("tiers")
            val tiers = mutableListOf<GullakTierStatus>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    tiers += GullakTierStatus(
                        tierId                = o.optString("tierId"),
                        displayName           = o.optString("displayName"),
                        isUnlocked            = o.optBoolean("isUnlocked", false),
                        storedChips           = o.optLong("storedChips", 0L),
                        maxStoredChips        = o.optLong("maxStoredChips", 1L),
                        accumulationPerMinute = o.optLong("accumulationPerMinute", 0L),
                        breakPriceRupees      = o.optInt("breakPriceRupees", 0),
                        minIapCount           = o.optInt("minIapCount", 0),
                        progress              = o.optDouble("progress", 0.0).toFloat()
                    )
                }
            }
            return StatusResult(tiers = tiers, iapCount = iapCount)
        }
    }

    /**
     * Breaks (claims) the gullak for [tierId], crediting all stored chips to the wallet.
     * Throws on failure (not unlocked, empty, server error).
     */
    fun breakGullak(tierId: String): BreakResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val emptyBody = "{}".toRequestBody(JSON)
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/gullak/break/$tierId")
            .post(emptyBody)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: gullak break failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            return BreakResult(
                tierId       = root.optString("tierId", tierId),
                claimedChips = root.optLong("claimedChips", 0L)
            )
        }
    }
}
