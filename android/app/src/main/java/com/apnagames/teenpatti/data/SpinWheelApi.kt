package com.apnagames.teenpatti.data

import android.util.Log
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the spin-wheel feature endpoints.
 *
 * Player endpoints (JWT-protected):
 *   GET  /v1/spin/config    — 16 segments + purchase cost + ad limit
 *   GET  /v1/spin/status    — free spin available? ad spins remaining?
 *   POST /v1/spin/spin      — execute spin; server picks winner
 *   POST /v1/spin/purchase  — buy a spin token with chips
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object SpinWheelApi {

    private const val TAG = "SpinWheelApi"
    private val client get() = HttpClientProvider.client
    private val json = "application/json".toMediaTypeOrNull()

    // ── Response data classes ─────────────────────────────────────────────────

    data class Segment(
        val segmentIndex: Int,
        val label: String,
        val prizeType: String,    // "chips" | "multiplier" | "miss"
        val chipsAmount: Long,
        val multiplier: Double,
        val weight: Int,
        val colorHex: String = "#1A4B8C",  // server-controlled segment color
    )

    data class ConfigResult(
        val segments: List<Segment>,
        val purchaseCostChips: Long,
        val maxAdSpinsPerDay: Int,
        val secondarySpinType: String = "ad",  // "ad" | "iap" | "none"
    )

    data class StatusResult(
        val freeSpinAvailable: Boolean,
        val adSpinsRemaining: Int,
        val nextFreeSpinAt: String,
        val canPurchase: Boolean
    )

    data class SpinResult(
        val spinId: Long,
        val segmentIndex: Int,       // 0-15; drives animation target
        val prizeType: String,
        val label: String,
        val chipsAwarded: Long,
        val multiplier: Double,
        val newBalance: Long,
        val idempotentReplay: Boolean
    )

    data class PurchaseResult(
        val tokenId: Long,
        val chipsSpent: Long,
        val newBalance: Long
    )

    // ── GET /v1/spin/config ───────────────────────────────────────────────────

    fun fetchConfig(): ConfigResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/spin/config")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = JSONObject(resp.body?.string().orEmpty())
            val arr = body.optJSONArray("segments")
            val segments = (0 until (arr?.length() ?: 0)).map { i ->
                val e = arr!!.getJSONObject(i)
                Segment(
                    segmentIndex = e.optInt("segmentIndex", i),
                    label        = e.optString("label", ""),
                    prizeType    = e.optString("prizeType", "chips"),
                    chipsAmount  = e.optLong("chipsAmount", 0L),
                    multiplier   = e.optDouble("multiplier", 1.0),
                    weight       = e.optInt("weight", 1),
                    colorHex     = e.optString("colorHex", "#1A4B8C"),
                )
            }
            return ConfigResult(
                segments           = segments,
                purchaseCostChips  = body.optLong("purchaseCostChips", 500_000L),
                maxAdSpinsPerDay   = body.optInt("maxAdSpinsPerDay", 3),
                secondarySpinType  = body.optString("secondarySpinType", "ad")
            )
        }
    }

    // ── GET /v1/spin/status ───────────────────────────────────────────────────

    fun fetchStatus(): StatusResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/spin/status")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = JSONObject(resp.body?.string().orEmpty())
            return StatusResult(
                freeSpinAvailable = body.optBoolean("freeSpinAvailable", false),
                adSpinsRemaining  = body.optInt("adSpinsRemaining", 0),
                nextFreeSpinAt    = body.optString("nextFreeSpinAt", ""),
                canPurchase       = body.optBoolean("canPurchase", true)
            )
        }
    }

    // ── POST /v1/spin/spin ────────────────────────────────────────────────────

    fun spin(spinSource: String, idempotencyKey: String, tokenId: Long? = null): SpinResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val bodyObj = JSONObject().apply {
            put("spinSource", spinSource)
            put("idempotencyKey", idempotencyKey)
            tokenId?.let { put("tokenId", it) }
        }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/spin/spin")
            .post(bodyObj.toString().toRequestBody(json))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                Log.w(TAG, "spin failed ${resp.code}: $errBody")
                error("HTTP ${resp.code}: $errBody")
            }
            val body = JSONObject(resp.body?.string().orEmpty())
            return SpinResult(
                spinId           = body.optLong("spinId", 0L),
                segmentIndex     = body.optInt("segmentIndex", 0),
                prizeType        = body.optString("prizeType", "chips"),
                label            = body.optString("label", ""),
                chipsAwarded     = body.optLong("chipsAwarded", 0L),
                multiplier       = body.optDouble("multiplier", 1.0),
                newBalance       = body.optLong("newBalance", 0L),
                idempotentReplay = body.optBoolean("idempotentReplay", false)
            )
        }
    }

    // ── POST /v1/spin/purchase ────────────────────────────────────────────────

    fun purchaseToken(idempotencyKey: String): PurchaseResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val bodyObj = JSONObject().apply { put("idempotencyKey", idempotencyKey) }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/spin/purchase")
            .post(bodyObj.toString().toRequestBody(json))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                Log.w(TAG, "purchaseToken failed ${resp.code}: $errBody")
                error("HTTP ${resp.code}: $errBody")
            }
            val body = JSONObject(resp.body?.string().orEmpty())
            return PurchaseResult(
                tokenId     = body.optLong("tokenId", 0L),
                chipsSpent  = body.optLong("chipsSpent", 0L),
                newBalance  = body.optLong("newBalance", 0L)
            )
        }
    }
}
