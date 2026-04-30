package com.apnagames.teenpatti.data

import okhttp3.Request
import org.json.JSONObject
import java.util.Locale

/**
 * Client for gift catalog pricing.
 *
 * Endpoint:
 *   GET /v1/gifts/catalog
 *
 * Response:
 * {
 *   "gifts": [
 *     {
 *       "giftId": "poop",
 *       "category": "FUNNY",
 *       "displayName": "Poop",
 *       "chipCost": 85000,
 *       "isActive": true,
 *       "sortOrder": 20,
 *       "animationKey": "poop"
 *     }
 *   ]
 * }
 */
object GiftCatalogApi {

    data class GiftItem(
        val giftId: String,
        val category: String,
        val displayName: String,
        val chipCost: Long,
        val isActive: Boolean,
        val sortOrder: Int,
        val animationKey: String
    )

    private val client get() = HttpClientProvider.client

    @Volatile
    private var cachedCatalog: List<GiftItem> = defaultCatalog()

    fun currentCatalog(): List<GiftItem> = cachedCatalog

    /**
     * Fetches active gift catalog from backend.
     * Falls back to last cached/default values on network failure.
     */
    fun fetchCatalog(): List<GiftItem> {
        val request =
            Request.Builder().url("${BackendConfig.httpUrl().trimEnd('/')}/v1/gifts/catalog").get()
                .build()

        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: gift catalog failed")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("gifts")
                val parsed = mutableListOf<GiftItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        parsed += GiftItem(
                            giftId = o.optString("giftId", "").trim(),
                            category = o.optString("category", "").trim().uppercase(Locale.ROOT),
                            displayName = o.optString("displayName", "").trim(),
                            chipCost = o.optLong("chipCost", 0L),
                            isActive = o.optBoolean("isActive", true),
                            sortOrder = o.optInt("sortOrder", 0),
                            animationKey = o.optString("animationKey", "").trim()
                        )
                    }
                }
                parsed.filter { it.giftId.isNotBlank() && it.displayName.isNotBlank() && it.chipCost > 0L && it.isActive }
                    .sortedWith(compareBy<GiftItem> { it.sortOrder }.thenBy { it.giftId })
            }
        }.getOrElse {
            cachedCatalog
        }.also {
            if (it.isNotEmpty()) {
                cachedCatalog = it
            }
        }
    }

    private fun defaultCatalog(): List<GiftItem> = listOf(
        GiftItem("dog", "FUNNY", "Dog", 500L, true, 10, "boxing_gloves"),
        GiftItem("poop", "FUNNY", "Poop", 500L, true, 20, "poop"),
        GiftItem("bucket_water", "FUNNY", "Bucket Water", 500L, true, 30, "bucket_water"),
        GiftItem("paint_spray", "FUNNY", "Paint Spray", 500L, true, 40, "paint_spray"),
        GiftItem("knife", "COOL", "Knife", 500L, true, 50, "knife"),
        GiftItem("chain_saw", "COOL", "Chain Saw", 500L, true, 60, "chain_saw")
    )
}
