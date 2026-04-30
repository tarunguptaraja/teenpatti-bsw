package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Client for emoji reaction catalog and sending reactions to the table.
 *
 * Catalog endpoint:
 *   GET /v1/reactions/catalog
 *
 * Send endpoint:
 *   POST /v1/tables/{tableId}/react
 *   Body: { "reaction_id": "thumbsup", "player_name": "Anupam" }
 */
object ReactionApi {

    data class ReactionItem(
        val reactionId: String,
        val emoji: String,
        val displayName: String,
        val isActive: Boolean,
        val sortOrder: Int
    )

    private val client get() = HttpClientProvider.client

    @Volatile
    private var cachedCatalog: List<ReactionItem> = defaultCatalog()

    fun currentCatalog(): List<ReactionItem> = cachedCatalog

    /**
     * Fetches active reaction catalog from backend.
     * Falls back to last cached/default values on network failure.
     */
    fun fetchCatalog(): List<ReactionItem> {
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/reactions/catalog")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: reaction catalog failed")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("reactions")
                val parsed = mutableListOf<ReactionItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        parsed += ReactionItem(
                            reactionId = o.optString("reactionId", "").trim(),
                            emoji = o.optString("emoji", "").trim(),
                            displayName = o.optString("displayName", "").trim(),
                            isActive = o.optBoolean("isActive", true),
                            sortOrder = o.optInt("sortOrder", 0)
                        )
                    }
                }
                parsed
                    .filter { it.reactionId.isNotBlank() && it.emoji.isNotBlank() && it.isActive }
                    .sortedWith(compareBy<ReactionItem> { it.sortOrder }.thenBy { it.reactionId })
            }
        }.getOrElse {
            cachedCatalog
        }.also {
            if (it.isNotEmpty()) cachedCatalog = it
        }
    }

    /**
     * Sends a reaction to the table. The server broadcasts REACTION_EVENT to all subscribers.
     */
    fun sendReaction(tableId: String, reactionId: String, playerName: String) {
        val token = AuthTokenStore.jwt?.takeIf { it.isNotBlank() } ?: return
        val body = JSONObject().apply {
            put("reaction_id", reactionId)
            put("player_name", playerName)
        }.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/tables/$tableId/react")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()
        runCatching {
            client.newCall(request).execute().use { /* fire-and-forget */ }
        }
    }

    private fun defaultCatalog(): List<ReactionItem> = listOf(
        ReactionItem("thumbsup", "👍", "Thumbs Up", true, 1),
        ReactionItem("fire",     "🔥", "Fire",      true, 2),
        ReactionItem("laugh",    "😂", "Laugh",     true, 3),
        ReactionItem("shocked",  "😮", "Shocked",   true, 4),
        ReactionItem("cry",      "😢", "Cry",       true, 5),
        ReactionItem("clap",     "👏", "Clap",      true, 6),
        ReactionItem("heart",    "❤️",  "Heart",     true, 7),
        ReactionItem("hundred",  "💯", "Hundred",   true, 8)
    )
}
