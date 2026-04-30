package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Client for quick message catalog and sending predefined messages to the table.
 *
 * Catalog endpoint:
 *   GET /v1/quick-messages/catalog
 *
 * Send endpoint:
 *   POST /v1/tables/{tableId}/quick-msg
 *   Body: { "message_id": 1, "player_name": "Anupam" }
 */
object QuickMessageApi {

    data class QuickMessage(
        val messageId: Long,
        val messageText: String,
        val isActive: Boolean,
        val sortOrder: Int
    )

    private val client get() = HttpClientProvider.client

    @Volatile
    private var cachedCatalog: List<QuickMessage> = defaultCatalog()

    fun currentCatalog(): List<QuickMessage> = cachedCatalog

    /**
     * Fetches active quick message catalog from backend.
     * Falls back to last cached/default values on network failure.
     */
    fun fetchCatalog(): List<QuickMessage> {
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/quick-messages/catalog")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: quick message catalog failed")
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("messages")
                val parsed = mutableListOf<QuickMessage>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        parsed += QuickMessage(
                            messageId = o.optLong("messageId", 0L),
                            messageText = o.optString("messageText", "").trim(),
                            isActive = o.optBoolean("isActive", true),
                            sortOrder = o.optInt("sortOrder", 0)
                        )
                    }
                }
                parsed
                    .filter { it.messageId > 0 && it.messageText.isNotBlank() && it.isActive }
                    .sortedWith(compareBy<QuickMessage> { it.sortOrder }.thenBy { it.messageId })
            }
        }.getOrElse {
            cachedCatalog
        }.also {
            if (it.isNotEmpty()) cachedCatalog = it
        }
    }

    /**
     * Sends a quick message to the table. The server broadcasts QUICK_MSG_EVENT to all subscribers.
     */
    fun sendMessage(tableId: String, messageId: Long, playerName: String) {
        val token = AuthTokenStore.jwt?.takeIf { it.isNotBlank() } ?: return
        val body = JSONObject().apply {
            put("message_id", messageId)
            put("player_name", playerName)
        }.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl().trimEnd('/')}/v1/tables/$tableId/quick-msg")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()
        runCatching {
            client.newCall(request).execute().use { /* fire-and-forget */ }
        }
    }

    private fun defaultCatalog(): List<QuickMessage> = listOf(
        QuickMessage(1, "Good game!",   true, 1),
        QuickMessage(2, "Nice move!",   true, 2),
        QuickMessage(3, "Lucky you!",   true, 3),
        QuickMessage(4, "Well played!", true, 4),
        QuickMessage(5, "Bring it on!", true, 5),
        QuickMessage(6, "No mercy!",    true, 6),
        QuickMessage(7, "Let's go!",    true, 7),
        QuickMessage(8, "Thanks!",      true, 8)
    )
}
