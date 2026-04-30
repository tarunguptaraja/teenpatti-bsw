package com.apnagames.teenpatti.presentation.referral

data class ReferralTimelineSlotUi(
    val slotNumber: Int,
    val filled: Boolean,
    /** Player tag of the referred friend, e.g. "#A3F291BC". Empty when slot is unfilled. */
    val friendTag: String = "",
    /** ISO-8601 date string when the friend joined. Empty when slot is unfilled. */
    val joinedAt: String = "",
    val friendUserId: String = "",
    val avatarId: Int = 0
)

data class ReferralUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isEnabled: Boolean = true,
    val code: String = "",
    val rewardPerFriendChips: Long = 0L,
    val stageSize: Int = 5,
    val currentStage: Int = 1,
    val currentStageProgress: Int = 0,
    val currentStageStart: Int = 1,
    val currentStageEnd: Int = 5,
    val timeline: List<ReferralTimelineSlotUi> = emptyList()
)
