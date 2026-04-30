package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthTokenStore
import okhttp3.Request
import org.json.JSONObject

object ReferralApi {

    data class TimelineSlot(
        val slotNumber: Int,
        val filled: Boolean,
        val friendTag: String,
        val friendUserId: String,
        val rewardChips: Long,
        val joinedAt: String
    )

    data class ReferralStatus(
        val myReferralCode: String,
        val isEnabled: Boolean,
        val stageSize: Int,
        val rewardPerFriendChips: Long,
        val totalReferrals: Int,
        val currentStage: Int,
        val currentStageStart: Int,
        val currentStageEnd: Int,
        val currentStageProgress: Int,
        val nextMilestoneAt: Int,
        val timeline: List<TimelineSlot>,
        val serverTime: String
    )

    private val client get() = HttpClientProvider.client

    fun fetchStatus(): ReferralStatus {
        val token = requireNotNull(AuthTokenStore.jwt) { "Not authenticated" }
        val request = Request.Builder()
            .url("${BackendConfig.httpUrl()}/v1/referral/status")
            .get()
            .addHeader("Authorization", "Bearer $token")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}: referral status failed")
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr = root.optJSONArray("timeline")
            val timeline = mutableListOf<TimelineSlot>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    timeline += TimelineSlot(
                        slotNumber = o.optInt("slotNumber", i + 1),
                        filled = o.optBoolean("filled", false),
                        friendTag = o.optString("friendTag", ""),
                        friendUserId = o.optString("friendUserId", ""),
                        rewardChips = o.optLong("rewardChips", 0L),
                        joinedAt = o.optString("joinedAt", "")
                    )
                }
            }

            return ReferralStatus(
                myReferralCode = root.optString("myReferralCode", ""),
                isEnabled = root.optBoolean("isEnabled", true),
                stageSize = root.optInt("stageSize", 5),
                rewardPerFriendChips = root.optLong("rewardPerFriendChips", 0L),
                totalReferrals = root.optInt("totalReferrals", 0),
                currentStage = root.optInt("currentStage", 1),
                currentStageStart = root.optInt("currentStageStart", 1),
                currentStageEnd = root.optInt("currentStageEnd", 5),
                currentStageProgress = root.optInt("currentStageProgress", 0),
                nextMilestoneAt = root.optInt("nextMilestoneAt", 5),
                timeline = timeline,
                serverTime = root.optString("serverTime", "")
            )
        }
    }
}
