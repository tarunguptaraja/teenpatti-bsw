package com.apnagames.teenpatti.data

import android.util.Log
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the social / friends endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET    /v1/social/friends           — accepted friends + pending inbound requests
 *   POST   /v1/social/friends/request   — send friend request
 *   POST   /v1/social/friends/accept    — accept a pending request
 *   POST   /v1/social/friends/decline   — decline a pending request
 *   DELETE /v1/social/friends/{userId}  — remove a friend
 *   GET    /v1/social/recent            — last 20 co-players
 *   GET    /v1/social/leaderboard       — friends chip leaderboard
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object SocialApi {

    private const val TAG = "SocialApi"
    private val client get() = HttpClientProvider.client
    private val json = "application/json".toMediaTypeOrNull()

    // ── Response data classes ─────────────────────────────────────────────────

    data class Friend(
        val userId: String,
        val displayName: String,
        val avatarId: String,
        val since: Long     // Unix ms
    )

    data class PendingRequest(
        val userId: String,
        val displayName: String,
        val requestedAt: Long  // Unix ms
    )

    data class FriendsResult(
        val friends: List<Friend>,
        val pendingInbound: List<PendingRequest>
    )

    data class RecentPlayer(
        val userId: String,
        val displayName: String,
        val avatarId: String,
        val playedAt: Long,   // Unix ms
        val isFriend: Boolean
    )

    data class FriendLeaderboardEntry(
        val rank: Int,
        val userId: String,
        val displayName: String,
        val avatarId: String,
        val chips: Long,
        val isMe: Boolean
    )

    data class FriendLeaderboardResult(
        val entries: List<FriendLeaderboardEntry>,
        val yourRank: Int,
        val yourChips: Long
    )

    // ── GET /v1/social/friends ────────────────────────────────────────────────

    fun fetchFriends(): FriendsResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/friends")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = JSONObject(resp.body?.string().orEmpty())

            val friendsArr = body.optJSONArray("friends")
            val friends = (0 until (friendsArr?.length() ?: 0)).map { i ->
                val e = friendsArr!!.getJSONObject(i)
                Friend(
                    userId = e.optString("userId"),
                    displayName = e.optString("displayName"),
                    avatarId = e.optString("avatarId", "0"),
                    since = e.optLong("since", 0L)
                )
            }

            val pendingArr = body.optJSONArray("pendingInbound")
            val pending = (0 until (pendingArr?.length() ?: 0)).map { i ->
                val e = pendingArr!!.getJSONObject(i)
                PendingRequest(
                    userId = e.optString("userId"),
                    displayName = e.optString("displayName"),
                    requestedAt = e.optLong("requestedAt", 0L)
                )
            }

            return FriendsResult(friends = friends, pendingInbound = pending)
        }
    }

    // ── POST /v1/social/friends/request ──────────────────────────────────────

    fun sendFriendRequest(targetUserId: String) {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val bodyJson = JSONObject().apply { put("targetUserId", targetUserId) }.toString()
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/friends/request")
            .post(bodyJson.toRequestBody(json))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                Log.w(TAG, "sendFriendRequest failed ${resp.code}: $errBody")
                error("HTTP ${resp.code}: $errBody")
            }
        }
    }

    // ── POST /v1/social/friends/accept ────────────────────────────────────────

    fun acceptFriendRequest(requesterUserId: String) {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val bodyJson = JSONObject().apply { put("requesterUserId", requesterUserId) }.toString()
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/friends/accept")
            .post(bodyJson.toRequestBody(json))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                Log.w(TAG, "acceptFriendRequest failed ${resp.code}: $errBody")
                error("HTTP ${resp.code}: $errBody")
            }
        }
    }

    // ── POST /v1/social/friends/decline ──────────────────────────────────────

    fun declineFriendRequest(requesterUserId: String) {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val bodyJson = JSONObject().apply { put("requesterUserId", requesterUserId) }.toString()
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/friends/decline")
            .post(bodyJson.toRequestBody(json))
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "declineFriendRequest failed: ${resp.code}")
            }
        }
    }

    // ── DELETE /v1/social/friends/{userId} ───────────────────────────────────

    fun removeFriend(userId: String) {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/friends/${userId}")
            .delete()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "removeFriend failed: ${resp.code}")
            }
        }
    }

    // ── GET /v1/social/recent ─────────────────────────────────────────────────

    fun fetchRecentPlayers(): List<RecentPlayer> {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/recent")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = JSONObject(resp.body?.string().orEmpty())
            val arr = body.optJSONArray("players")
            return (0 until (arr?.length() ?: 0)).map { i ->
                val e = arr!!.getJSONObject(i)
                RecentPlayer(
                    userId = e.optString("userId"),
                    displayName = e.optString("displayName"),
                    avatarId = e.optString("avatarId", "0"),
                    playedAt = e.optLong("playedAt", 0L),
                    isFriend = e.optBoolean("isFriend", false)
                )
            }
        }
    }

    // ── GET /v1/social/leaderboard ────────────────────────────────────────────

    fun fetchFriendLeaderboard(): FriendLeaderboardResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/social/leaderboard")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = JSONObject(resp.body?.string().orEmpty())
            val arr = body.optJSONArray("entries")
            val entries = (0 until (arr?.length() ?: 0)).map { i ->
                val e = arr!!.getJSONObject(i)
                FriendLeaderboardEntry(
                    rank = e.optInt("rank", i + 1),
                    userId = e.optString("userId"),
                    displayName = e.optString("displayName"),
                    avatarId = e.optString("avatarId", "0"),
                    chips = e.optLong("chips", 0L),
                    isMe = e.optBoolean("isMe", false)
                )
            }
            return FriendLeaderboardResult(
                entries = entries,
                yourRank = body.optInt("yourRank", 0),
                yourChips = body.optLong("yourChips", 0L)
            )
        }
    }
}
