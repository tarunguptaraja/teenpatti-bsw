package com.apnagames.teenpatti.data

import android.util.Log
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject

/**
 * REST client for the in-app message center (inbox).
 *
 * Endpoints (all JWT-protected):
 *   GET  /v1/inbox?limit=N        — list messages with read status
 *   POST /v1/inbox/{id}/read      — mark one message read
 *   POST /v1/inbox/read-all       — mark all messages read
 *   GET  /v1/inbox/unread-count   — unread badge count
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object InboxApi {

    private const val TAG = "InboxApi"
    private val client get() = HttpClientProvider.client

    // ── Data classes ─────────────────────────────────────────────────────────

    data class InboxMessage(
        val id: Long,
        val type: String,          // promo | tournament_result | leaderboard_closed | admin | referral
        val title: String,
        val body: String,
        val ctaLabel: String?,
        val ctaRoute: String?,
        val isRead: Boolean,
        val createdAt: String      // ISO-8601
    )

    // ── API calls ─────────────────────────────────────────────────────────────

    /** Fetches the player's inbox messages (broadcast + personal). */
    fun fetchMessages(limit: Int = 30): List<InboxMessage> {
        val jwt = AuthTokenStore.jwt ?: error("Not authenticated")
        val req = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/inbox?limit=$limit")
            .addHeader("Authorization", "Bearer $jwt")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "fetchMessages failed: HTTP ${resp.code}")
                return emptyList()
            }
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr = root.optJSONArray("messages") ?: return emptyList()
            val result = mutableListOf<InboxMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                result += InboxMessage(
                    id        = o.optLong("id"),
                    type      = o.optString("type", "admin"),
                    title     = o.optString("title"),
                    body      = o.optString("body"),
                    ctaLabel  = o.optString("ctaLabel").takeIf { it.isNotBlank() },
                    ctaRoute  = o.optString("ctaRoute").takeIf { it.isNotBlank() },
                    isRead    = o.optBoolean("isRead", false),
                    createdAt = o.optString("createdAt")
                )
            }
            return result
        }
    }

    /** Marks a single message as read. Returns true on success. */
    fun markRead(id: Long): Boolean {
        val jwt = AuthTokenStore.jwt ?: return false
        return try {
            val req = Request.Builder()
                .url("${BackendConfig.httpUrl()}/v1/inbox/$id/read")
                .addHeader("Authorization", "Bearer $jwt")
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            Log.w(TAG, "markRead failed: ${e.message}")
            false
        }
    }

    /** Marks all unread messages as read. Returns true on success. */
    fun markAllRead(): Boolean {
        val jwt = AuthTokenStore.jwt ?: return false
        return try {
            val req = Request.Builder()
                .url("${BackendConfig.httpUrl()}/v1/inbox/read-all")
                .addHeader("Authorization", "Bearer $jwt")
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            Log.w(TAG, "markAllRead failed: ${e.message}")
            false
        }
    }

    /** Returns the number of unread messages for the badge. Returns 0 on error. */
    fun fetchUnreadCount(): Int {
        val jwt = AuthTokenStore.jwt ?: return 0
        return try {
            val req = Request.Builder()
                .url("${BackendConfig.httpUrl()}/v1/inbox/unread-count")
                .addHeader("Authorization", "Bearer $jwt")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return 0
                val root = JSONObject(resp.body?.string().orEmpty())
                root.optInt("count", 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchUnreadCount failed: ${e.message}")
            0
        }
    }
}
