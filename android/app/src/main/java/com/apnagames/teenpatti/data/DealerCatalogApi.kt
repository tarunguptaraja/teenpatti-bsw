package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Client for the dealer catalog (switch-dealer and tip-dealer features).
 *
 * Endpoints:
 *   GET  /v1/dealers/catalog           — public, returns active dealers
 *   POST /v1/tables/{id}/dealer-tip    — JWT, deducts chips, broadcasts tip event
 *   POST /v1/tables/{id}/dealer-switch — JWT, deducts switch cost, changes active dealer
 */
object DealerCatalogApi {

    data class TipPreset(
        val label: String,
        val chipCost: Long
    )

    data class DealerItem(
        val dealerId: String,
        val displayName: String,
        val avatarKey: String,
        val switchCostChips: Long,
        val tipPresets: List<TipPreset>,
        val isActive: Boolean,
        val sortOrder: Int
    )

    private val client get() = HttpClientProvider.client

    @Volatile
    private var cachedCatalog: List<DealerItem> = defaultCatalog()

    fun currentCatalog(): List<DealerItem> = cachedCatalog

    fun fetchCatalog(): List<DealerItem> {
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/dealers/catalog")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("dealers")
                val parsed = mutableListOf<DealerItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val presetsArr = o.optJSONArray("tipPresets")
                        val presets = mutableListOf<TipPreset>()
                        if (presetsArr != null) {
                            for (j in 0 until presetsArr.length()) {
                                val p = presetsArr.optJSONObject(j) ?: continue
                                presets += TipPreset(
                                    label = p.optString("label", "").trim(),
                                    chipCost = p.optLong("chipCost", 0L)
                                )
                            }
                        }
                        parsed += DealerItem(
                            dealerId = o.optString("dealerId", "").trim(),
                            displayName = o.optString("displayName", "").trim(),
                            avatarKey = o.optString("avatarKey", "").trim(),
                            switchCostChips = o.optLong("switchCostChips", 0L),
                            tipPresets = presets.filter { it.chipCost > 0 },
                            isActive = o.optBoolean("isActive", true),
                            sortOrder = o.optInt("sortOrder", 0)
                        )
                    }
                }
                parsed
                    .filter { it.dealerId.isNotBlank() && it.displayName.isNotBlank() && it.isActive }
                    .sortedWith(compareBy<DealerItem> { it.sortOrder }.thenBy { it.dealerId })
            }
        }.getOrElse { cachedCatalog }
         .also { if (it.isNotEmpty()) cachedCatalog = it }
    }

    fun sendTip(tableId: String, dealerId: String, chipCost: Long): Result<Unit> {
        val token = AuthTokenStore.jwt?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("not authenticated"))
        val body = JSONObject().apply {
            put("dealer_id", dealerId)
            put("chip_cost", chipCost)
        }.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/tables/$tableId/dealer-tip")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()
        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
        }
    }

    fun switchDealer(tableId: String, dealerId: String): Result<Unit> {
        val token = AuthTokenStore.jwt?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("not authenticated"))
        val body = JSONObject().apply {
            put("dealer_id", dealerId)
        }.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/tables/$tableId/dealer-switch")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()
        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
        }
    }

    private fun defaultCatalog(): List<DealerItem> = listOf(
        DealerItem(
            dealerId = "dealer_green",
            displayName = "Lucky Priya",
            avatarKey = "dealer_green",
            switchCostChips = 0L,
            tipPresets = listOf(TipPreset("10", 10L), TipPreset("50", 50L), TipPreset("100", 100L)),
            isActive = true,
            sortOrder = 1
        ),
        DealerItem(
            dealerId = "dealer_blue",
            displayName = "Royal Meera",
            avatarKey = "dealer_blue",
            switchCostChips = 5_000L,
            tipPresets = listOf(TipPreset("50", 50L), TipPreset("200", 200L), TipPreset("500", 500L)),
            isActive = true,
            sortOrder = 2
        ),
        DealerItem(
            dealerId = "dealer_gold",
            displayName = "VIP Kavya",
            avatarKey = "dealer_gold",
            switchCostChips = 25_000L,
            tipPresets = listOf(TipPreset("200", 200L), TipPreset("1000", 1_000L), TipPreset("5000", 5_000L)),
            isActive = true,
            sortOrder = 3
        )
    )
}
