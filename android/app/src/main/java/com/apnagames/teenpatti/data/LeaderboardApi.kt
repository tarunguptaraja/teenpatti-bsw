package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/**
 * REST client for the leaderboard endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET /v1/leaderboard/current   — top 40 for the current epoch week + your rank
 *   GET /v1/leaderboard/last-week — frozen top 40 from the previous epoch week
 *   GET /v1/leaderboard/prizes    — prize config (rank → chips) from server DB
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object LeaderboardApi {

    private val client get() = HttpClientProvider.client

    // ── Response data classes ─────────────────────────────────────────────────

    /** One rank's prize as returned by GET /v1/leaderboard/prizes. */
    data class PrizeTier(val rank: Int, val prizeChips: Long)

    data class CurrentWeekResult(
        val entries: List<LeaderboardEntry>,
        val yourRank: Int,
        val yourChipsWon: Long,
        val weekEpoch: Long,
        val countdownMillis: Long
    )

    data class LastWeekResult(
        val entries: List<LeaderboardEntry>,
        val weekEpoch: Long
    )

    // ── API calls ─────────────────────────────────────────────────────────────

    /**
     * Fetches the current week's top-40 leaderboard plus the requesting user's rank.
     * Throws if the request fails or the user is not authenticated.
     */
    fun fetchCurrentWeek(): CurrentWeekResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val myUserId = AuthTokenStore.userId.orEmpty()

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/leaderboard/current")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)

            val yourRank = json.optLong("yourRank", 0L).toInt()
            val yourChipsWon = json.optLong("yourChipsWon", 0L)
            val weekEpoch = json.optLong("weekEpoch", 0L)
            val countdownMillis = json.optLong("countdownMillis", 0L)

            val rawArr: JSONArray = json.optJSONArray("entries") ?: JSONArray()
            val entries = (0 until rawArr.length()).map { i ->
                val e = rawArr.getJSONObject(i)
                val entryUserId = e.optString("userId", "")
                LeaderboardEntry(
                    rank = e.getInt("rank"),
                    name = e.getString("displayName"),
                    chipsWon = e.getLong("chipsWon"),
                    isYou = myUserId.isNotEmpty() && entryUserId == myUserId
                )
            }.toMutableList()

            // If the user is outside top-40, append a synthetic "You" row.
            if (yourRank > 40 && yourRank > 0) {
                entries.add(
                    LeaderboardEntry(
                        rank = yourRank,
                        name = "You",
                        chipsWon = yourChipsWon,
                        isYou = true
                    )
                )
            }

            return CurrentWeekResult(
                entries = entries,
                yourRank = yourRank,
                yourChipsWon = yourChipsWon,
                weekEpoch = weekEpoch,
                countdownMillis = countdownMillis
            )
        }
    }

    /**
     * Fetches the frozen top-40 leaderboard from last week.
     * Returns an empty list when no snapshot has been taken yet.
     * Throws if the request fails or the user is not authenticated.
     */
    fun fetchLastWeek(): LastWeekResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/leaderboard/last-week")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)

            val rawArr: JSONArray = json.optJSONArray("entries") ?: JSONArray()
            val entries = (0 until rawArr.length()).map { i ->
                val e = rawArr.getJSONObject(i)
                LeaderboardEntry(
                    rank = e.getInt("rank"),
                    name = e.getString("displayName"),
                    chipsWon = e.getLong("chipsWon")
                )
            }

            return LastWeekResult(
                entries = entries,
                weekEpoch = json.optLong("weekEpoch", 0L)
            )
        }
    }

    /**
     * Fetches the prize config from the server (rank → chips).
     * Returns an empty map when the server is unreachable or returns no prizes.
     * Throws if the user is not authenticated.
     */
    fun fetchPrizes(): Map<Int, Long> {
        val token = AuthTokenStore.jwt ?: return emptyMap()

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/leaderboard/prizes")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyMap()
            val json = JSONObject(resp.body?.string().orEmpty())
            val arr: JSONArray = json.optJSONArray("prizes") ?: return emptyMap()
            return (0 until arr.length()).associate { i ->
                val e = arr.getJSONObject(i)
                e.getInt("rank") to e.getLong("prizeChips")
            }
        }
    }
}
