package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the rewarded-ad chip grant endpoint.
 *
 * Endpoint (JWT-protected):
 *   POST /v1/rewards/ad-complete
 *       Body: { "idempotency_key": "<uuid>", "ad_context": "<context>" }
 *       Response: { "reward_chips": Long, "balance_chips": Long, "idempotent_replay": Boolean }
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object AdRewardApi {

    data class AdRewardResult(
        val rewardChips: Long,
        val balanceChips: Long,
        val idempotentReplay: Boolean,
        val baseRewardChips: Long,
        val appliedMultiplier: Double,
        val rushActive: Boolean,
        val rushTierName: String?,
        val rushSlotId: String?
    )

    data class RushStatusResult(
        val enabled: Boolean,
        val active: Boolean,
        val tierName: String?,
        val slotId: String?,
        val timezone: String?,
        val multiplier: Double,
        val nextChangeAt: String?,
        val serverTime: String?,
        val economyEnabled: Boolean
    )

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    /**
     * Notifies the server that the player just completed a rewarded ad and
     * claims [rewardChips] chips.
     *
     * @param idempotencyKey A UUID generated before the ad is shown; prevents
     *                       double-grants on retries.
     * @param adContext      Where the ad was watched ("missions", "lucky_cards", …).
     */
    fun claimAdReward(idempotencyKey: String, adContext: String): AdRewardResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val bodyJson = JSONObject()
            .put("idempotency_key", idempotencyKey)
            .put("ad_context", adContext)
            .toString()
            .toRequestBody(JSON_MEDIA)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/rewards/ad-complete")
            .post(bodyJson)
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()}")
            val json = JSONObject(resp.body?.string().orEmpty())
            return AdRewardResult(
                rewardChips      = json.optLong("reward_chips", json.optLong("reward_coins", 0L)),
                balanceChips     = json.optLong("balance_chips", json.optLong("balance_coins", 0L)),
                idempotentReplay = json.optBoolean("idempotent_replay", false),
                baseRewardChips  = json.optLong("base_reward_chips", json.optLong("reward_chips", 0L)),
                appliedMultiplier = json.optDouble("applied_multiplier", 1.0),
                rushActive       = json.optBoolean("rush_active", false),
                rushTierName     = json.optString("rush_tier_name").takeIf { it.isNotBlank() },
                rushSlotId       = json.optString("rush_slot_id").takeIf { it.isNotBlank() }
            )
        }
    }

    fun getRushStatus(): RushStatusResult? {
        val token = AuthTokenStore.jwt ?: return null
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/rewards/rush-status")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (resp.code == 404 || resp.code == 204) return null
            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${resp.body?.string()}")
            val json = JSONObject(resp.body?.string().orEmpty())
            return RushStatusResult(
                enabled = json.optBoolean("enabled", false),
                active = json.optBoolean("active", false),
                tierName = json.optString("tier_name").takeIf { it.isNotBlank() },
                slotId = json.optString("slot_id").takeIf { it.isNotBlank() },
                timezone = json.optString("timezone").takeIf { it.isNotBlank() },
                multiplier = json.optDouble("multiplier", 1.0),
                nextChangeAt = json.optString("next_change_at").takeIf { it.isNotBlank() },
                serverTime = json.optString("server_time").takeIf { it.isNotBlank() },
                economyEnabled = json.optBoolean("economy_enabled", true)
            )
        }
    }
}
