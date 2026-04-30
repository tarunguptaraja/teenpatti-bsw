package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * REST client for the streak endpoints.
 *
 * Endpoints (all JWT-protected):
 *   GET  /v1/streak/state        — current consecutive-login streak + milestone progress
 *   POST /v1/streak/claim        — claim a milestone reward (body: { "day_no": <int> })
 *
 * All calls are blocking — always invoke from an IO coroutine dispatcher.
 */
object StreakApi {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val client get() = HttpClientProvider.client

    // ── Result data classes ────────────────────────────────────────────────────

    /**
     * Represents a single streak milestone (e.g., Day 7, Day 30).
     * [status] is one of "locked", "claimable", "claimed".
     * [tier] is one of "bronze", "silver", "gold", "diamond".
     */
    data class MilestoneState(
        val dayNo: Int,
        val rewardChips: Long,
        val label: String,
        val tier: String,
        val status: String
    )

    data class StateResult(
        /** Number of consecutive days logged in. */
        val currentStreakDay: Int,
        /** All configured milestone rewards with per-player status. */
        val milestones: List<MilestoneState>,
        /** The next unclaimed milestone day, or 0 if none remaining. */
        val nextMilestoneDayNo: Int,
        /** How many more days until the next milestone (0 = claimable now). */
        val daysUntilNextMilestone: Int,
        /** True when at least one milestone is ready to be claimed. */
        val hasClaimable: Boolean
    )

    data class ClaimResult(
        val dayNo: Int,
        val chipsAwarded: Long,
        val newStreakDay: Int
    )

    // ── API calls ──────────────────────────────────────────────────────────────

    /**
     * Fetches the player's streak state and milestone list.
     * Returns null when unauthenticated or on any network/server error.
     */
    fun fetchState(): StateResult? {
        val token = AuthTokenStore.jwt ?: return null
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/streak/state")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("milestones")
                val milestones = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val m = arr.getJSONObject(i)
                            add(MilestoneState(
                                dayNo       = m.optInt("day_no"),
                                rewardChips = m.optLong("reward_chips"),
                                label       = m.optString("label", ""),
                                tier        = m.optString("tier", "bronze"),
                                status      = m.optString("status", "locked")
                            ))
                        }
                    }
                }
                StateResult(
                    currentStreakDay        = json.optInt("current_streak_day", 0),
                    milestones              = milestones,
                    nextMilestoneDayNo      = json.optInt("next_milestone_day_no", 0),
                    daysUntilNextMilestone  = json.optInt("days_until_next_milestone", 0),
                    hasClaimable            = json.optBoolean("has_claimable", false)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Claims the milestone reward for the specified [dayNo].
     * Returns [ClaimResult] on success, null on error or if already claimed.
     */
    fun claimMilestone(dayNo: Int): ClaimResult? {
        val token = AuthTokenStore.jwt ?: return null
        val body = JSONObject().put("day_no", dayNo).toString().toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/streak/claim")
            .post(body)
            .addHeader("Authorization", "Bearer $token")
            .build()

        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                ClaimResult(
                    dayNo        = json.optInt("day_no"),
                    chipsAwarded = json.optLong("chips_awarded"),
                    newStreakDay = json.optInt("new_streak_day")
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
