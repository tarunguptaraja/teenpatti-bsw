package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.time.Instant

/**
 * REST client for the server-driven offer popup queue.
 *
 * Endpoint (JWT-protected):
 *   GET /v1/offers
 *
 * The server filters and orders offers by player level, purchase history,
 * A/B group, cooldown, and admin configuration — the client receives only
 * offers it should show and renders them in order.
 *
 * Response shape:
 * ```json
 * {
 *   "offers": [
 *     {
 *       "id":           "flash_sale_001",
 *       "imageKey":     "chips_stack_3",    // local drawable key
 *       "title":        "Flash Sale 🔥",
 *       "subtitle":     "Get 7 Cr chips at an incredible price — today only!",
 *       "ctaLabel":     "Buy Now",
 *       "productId":    "chips_7cr",        // null/omit = info-only (no purchase)
 *       "dismissLabel": "Maybe Later",
 *       "badge":        "50% OFF"           // null/omit = no badge
 *     }
 *   ]
 * }
 * ```
 *
 * All calls are blocking — invoke from [kotlinx.coroutines.Dispatchers.IO].
 */
object OfferApi {

    private val client get() = HttpClientProvider.client
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    // ── DTO ───────────────────────────────────────────────────────────────────

    /**
     * A single offer item returned by the server.
     *
     * @param id           Stable unique ID; used for deduplication / dismiss tracking.
     * @param imageKey     Maps to a local drawable (same key space as shop images).
     * @param title        Short bold headline, e.g. "Flash Sale 🔥".
     * @param subtitle     Longer supporting text (newlines supported).
     * @param ctaLabel     Text on the action button, e.g. "Buy Now".
     * @param productId    Shop product ID to associate with the CTA. If null the CTA
     *                     opens the Shop home tab without a specific product pre-selected.
     * @param dismissLabel Text on the dismiss link, default "Maybe Later".
     * @param badge        Optional short badge ribbon label, e.g. "50% OFF".
     */
    data class OfferItem(
        val id:           String,
        val imageKey:     String,
        val title:        String,
        val subtitle:     String,
        val ctaLabel:     String,
        val productId:    String?,
        val dismissLabel: String,
        val badge:        String?,
        val trigger:      String?,
        val priority:     Int,
        val startAt:      String?,
        val endAt:        String?
    )

    data class OfferFetchResult(
        val offers: List<OfferItem>,
        val serverTimeEpochMs: Long?
    )

    // ── API call ──────────────────────────────────────────────────────────────

    /**
     * Fetches the ordered list of offers for the authenticated player.
     *
     * Returns an empty list (rather than throwing) when:
     * - The server returns a 404 (endpoint not yet deployed)
     * - The response body is missing or malformed
     * - The player has no applicable offers at this time
     *
     * Throws on genuine network / auth failures so the caller can decide
     * whether to retry silently.
     */
    fun fetchOffers(trigger: String? = null, level: Int? = null): OfferFetchResult {
        val token = AuthTokenStore.jwt ?: return OfferFetchResult(emptyList(), null)  // not authenticated → no offers
        val base = StringBuilder("${BackendConfig.httpUrl()}/v1/offers")
        val query = mutableListOf<String>()
        trigger?.trim()?.takeIf { it.isNotBlank() }?.let { query += "trigger=${urlEncode(it)}" }
        level?.takeIf { it > 0 }?.let { query += "level=$it" }
        if (query.isNotEmpty()) {
            base.append("?").append(query.joinToString("&"))
        }

        val request = Request.Builder()
            .url(base.toString())
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            // 404 = endpoint not yet live; 204 = no offers — both treated as empty
            if (resp.code == 404 || resp.code == 204) return OfferFetchResult(emptyList(), null)
            if (!resp.isSuccessful) error("HTTP ${resp.code}: offers fetch failed")

            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) return OfferFetchResult(emptyList(), null)

            return parseFetchResult(JSONObject(body))
        }
    }

    fun trackOffer(offerId: String, event: String, trigger: String? = null) {
        val token = AuthTokenStore.jwt ?: return
        val payload = JSONObject()
            .put("offer_id", offerId)
            .put("event", event)
        trigger?.trim()?.takeIf { it.isNotBlank() }?.let { payload.put("trigger", it) }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/offers/track")
            .post(payload.toString().toRequestBody(jsonMedia))
            .addHeader("Authorization", "Bearer $token")
            .build()
        client.newCall(request).execute().use { _ -> }
    }

    // ── Parsing ───────────────────────────────────────────────────────────────

    private fun parseFetchResult(root: JSONObject): OfferFetchResult {
        val serverTimeRaw = root.optString("serverTime")
            .takeIf { it.isNotBlank() }
            ?: root.optString("server_time").takeIf { it.isNotBlank() }
        val serverTimeEpochMs = serverTimeRaw?.let {
            runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
        }
        return OfferFetchResult(
            offers = parseOffers(root),
            serverTimeEpochMs = serverTimeEpochMs
        )
    }

    private fun parseOffers(root: JSONObject): List<OfferItem> {
        val arr = root.optJSONArray("offers") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            OfferItem(
                id           = id,
                imageKey     = optStringAny(o, "imageKey", "image_key"),
                title        = o.optString("title",        "Special Offer"),
                subtitle     = o.optString("subtitle",     ""),
                ctaLabel     = o.optString("ctaLabel",     "Open Shop"),
                productId    = optStringAny(o, "productId", "product_id").takeIf { it.isNotBlank() },
                dismissLabel = o.optString("dismissLabel", "Maybe Later"),
                badge        = o.optString("badge").takeIf { it.isNotBlank() },
                trigger      = o.optString("trigger").takeIf { it.isNotBlank() },
                priority     = o.optInt("priority", 0),
                startAt      = optStringAny(o, "startAt", "start_at").takeIf { it.isNotBlank() },
                endAt        = optStringAny(o, "endAt", "end_at").takeIf { it.isNotBlank() }
            )
        }
    }

    private fun optStringAny(json: JSONObject, vararg keys: String): String {
        keys.forEach { key ->
            val v = json.optString(key)
            if (v.isNotBlank()) return v
        }
        return ""
    }

    private fun urlEncode(value: String): String =
        java.net.URLEncoder.encode(value, Charsets.UTF_8.name())
}
