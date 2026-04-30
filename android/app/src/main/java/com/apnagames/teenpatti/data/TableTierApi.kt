package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.Request
import org.json.JSONObject

/**
 * REST client for the server-authoritative bet-room tier configuration.
 *
 * Endpoint (JWT-protected):
 *   GET /v1/table-tiers  — list of active bet-room tiers
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object TableTierApi {

    private val client get() = HttpClientProvider.client

    // ── Data classes ──────────────────────────────────────────────────────────

    data class ServerTier(
        val tierId: String,
        val displayName: String,
        val bootAmount: Long,
        val minBuyIn: Long,
        val maxBuyIn: Long,
        val minBalanceRequired: Long,
        val sortOrder: Int,
        val isActive: Boolean,
        val variation: String = "classic",
        val badge: String? = null
    )

    // ── API call ──────────────────────────────────────────────────────────────

    /**
     * Returns the list of active bet-room tiers from the server.
     * Throws on network / auth failure.
     */
    fun fetchTiers(): List<ServerTier> {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/table-tiers")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: table-tiers failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr = root.optJSONArray("tiers") ?: return emptyList()

            val tiers = mutableListOf<ServerTier>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                tiers += ServerTier(
                    tierId              = o.optString("tierId"),
                    displayName         = o.optString("displayName"),
                    bootAmount          = o.optLong("bootAmount", 100L),
                    minBuyIn            = o.optLong("minBuyIn", 5000L),
                    maxBuyIn            = o.optLong("maxBuyIn", 50000L),
                    minBalanceRequired  = o.optLong("minBalanceRequired", 0L),
                    sortOrder           = o.optInt("sortOrder", 0),
                    isActive            = o.optBoolean("isActive", true),
                    variation           = o.optString("variation", "classic"),
                    badge               = o.optString("badge").takeIf { it.isNotBlank() }
                )
            }
            return tiers
        }
    }
}
