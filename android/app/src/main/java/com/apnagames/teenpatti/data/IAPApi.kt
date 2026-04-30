package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the IAP purchase-verification endpoint.
 *
 * Endpoint (JWT-protected):
 *   POST /v1/shop/purchase
 *
 * Request body:
 * ```json
 * { "productId": "...", "purchaseToken": "...", "orderId": "..." }
 * ```
 * Response (200 OK):
 * ```json
 * { "productId": "...", "currencyCode": "...", "amountGranted": 800000, "serverTime": "..." }
 * ```
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object IAPApi {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    // ── Result data class ─────────────────────────────────────────────────────

    data class PurchaseResult(
        val productId: String,
        val currencyCode: String,   // "chips" or "gems"
        val amountGranted: Long
    )

    // ── API call ──────────────────────────────────────────────────────────────

    /**
     * Sends the purchase receipt to the server, which verifies it with Google Play
     * (or trusts it in dev mode), records the order for idempotency, and credits
     * the player's wallet.
     *
     * Returns [PurchaseResult] on success, throws on network/server error.
     */
    fun verifyAndGrant(
        productId: String,
        purchaseToken: String,
        orderId: String
    ): PurchaseResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val bodyJson = JSONObject().apply {
            put("productId", productId)
            put("purchaseToken", purchaseToken)
            put("orderId", orderId)
        }.toString()

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/shop/purchase")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: purchase grant failed")
            val json = JSONObject(resp.body?.string().orEmpty())
            return PurchaseResult(
                productId     = json.optString("productId", productId),
                currencyCode  = json.optString("currencyCode", "chips"),
                amountGranted = json.optLong("amountGranted", 0L)
            )
        }
    }
}
