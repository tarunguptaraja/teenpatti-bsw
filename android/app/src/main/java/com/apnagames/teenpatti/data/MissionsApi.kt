package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import com.apnagames.teenpatti.presentation.dailychallenges.DailyTaskState
import com.apnagames.teenpatti.presentation.dailychallenges.TaskCtaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the missions / daily-challenges endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET  /v1/missions/daily                     — today's challenges + progress
 *   POST /v1/missions/event                     — record a game/ad event
 *   POST /v1/missions/{challengeId}/claim       — claim a completed challenge
 *
 * All calls are blocking — invoke from an IO coroutine dispatcher.
 */
object MissionsApi {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client get() = HttpClientProvider.client

    // ── Result data classes ───────────────────────────────────────────────────

    data class DailyMissionsResult(
        val tasks: List<DailyTaskState>,
        val completedCount: Int,
        val totalTasks: Int,
        val chestRewardChips: Long,
        val chestClaimed: Boolean,
        val tierLabel: String,
        val accountDay: Int
    )

    data class ClaimResult(
        val rewardChips: Long,
        val allCompleted: Boolean,
        val chestRewardChips: Long
    )

    // ── API calls ─────────────────────────────────────────────────────────────

    /**
     * Fetches today's challenges for the authenticated player.
     * Also auto-records the login event server-side.
     */
    fun fetchDailyMissions(): DailyMissionsResult {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/missions/daily")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val json = JSONObject(resp.body?.string().orEmpty())
            val arr = json.optJSONArray("challenges")
            val tasks = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val c = arr.getJSONObject(i)
                        val progress  = c.optInt("progress", 0)
                        val target    = c.optInt("target", 1)
                        val claimed   = c.optBoolean("claimed", false)
                        val canCollect = c.optBoolean("canCollect", false)
                        val eventType = c.optString("eventType", "")
                        val ctaType = when {
                            canCollect          -> TaskCtaType.COLLECT
                            eventType == "video_watched" -> TaskCtaType.WATCH
                            else                -> TaskCtaType.PLAY
                        }
                        add(
                            DailyTaskState(
                                id         = c.getString("id"),
                                title      = c.getString("title"),
                                progress   = progress,
                                target     = target,
                                rewardChips = c.optLong("rewardChips", 0L),
                                claimed    = claimed,
                                ctaType    = ctaType
                            )
                        )
                    }
                }
            }
            return DailyMissionsResult(
                tasks             = tasks,
                completedCount    = json.optInt("completedCount", 0),
                totalTasks        = json.optInt("totalChallenges", tasks.size),
                chestRewardChips  = json.optLong("chestRewardChips", 0L),
                chestClaimed      = json.optBoolean("chestClaimed", false),
                tierLabel         = json.optString("tierLabel", ""),
                accountDay        = json.optInt("accountDay", 1)
            )
        }
    }

    /**
     * Records a game or ad event and returns true if any challenge was updated.
     *
     * Supported eventTypes: "game_won", "game_played", "video_watched"
     */
    fun recordEvent(eventType: String): Boolean {
        val token = AuthTokenStore.jwt ?: return false

        val body = JSONObject().put("eventType", eventType).toString()
            .toRequestBody(JSON_MEDIA)

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/missions/event")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val json = JSONObject(resp.body?.string().orEmpty())
                val updated = json.optJSONArray("updated")
                (updated?.length() ?: 0) > 0
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Claims the reward for a completed challenge.
     * Returns [ClaimResult] with the awarded chips and chest status,
     * or null on error (already claimed / not completed).
     */
    fun claimChallenge(challengeId: String): ClaimResult? {
        val token = AuthTokenStore.jwt ?: return null

        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/missions/$challengeId/claim")
            .post("{}".toRequestBody(JSON_MEDIA))
            .addHeader("Authorization", "Bearer $token")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                ClaimResult(
                    rewardChips      = json.optLong("rewardChips", 0L),
                    allCompleted     = json.optBoolean("allCompleted", false),
                    chestRewardChips = json.optLong("chestRewardChips", 0L)
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
