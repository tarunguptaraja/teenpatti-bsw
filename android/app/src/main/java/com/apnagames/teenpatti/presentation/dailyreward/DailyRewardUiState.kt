package com.apnagames.teenpatti.presentation.dailyreward

import com.apnagames.teenpatti.data.DayReward

data class DayCardState(
    val day: Int,
    val reward: DayReward,
    val state: DayCardStatus
)

enum class DayCardStatus {
    CLAIMED,
    ACTIVE,
    LOCKED
}

/** Phase of the reward confirmation popup. */
enum class RewardPopupPhase {
    /** Base: congratulations, amount, streak, Continue; optionally show 2X upsell. */
    Base,
    /** After video: show doubled amount, bonus badge, Continue. */
    MultiplierSuccess
}

/** Shown when user taps Collect; reward is only credited on Continue / after multiplier. */
data class RewardPopupState(
    val day: Int,
    val amount: Long,
    val phase: RewardPopupPhase,
    val canOfferMultiplier: Boolean
) {
    val doubledAmount: Long get() = amount * 2
}

data class DailyRewardUiState(
    val streakDay: Int = 1,
    val canClaimToday: Boolean = false,
    val alreadyClaimedToday: Boolean = false,
    val dayCards: List<DayCardState> = emptyList(),
    val claimSuccess: Boolean = false,
    val activeDayIndex: Int = 0,
    val rewardPopup: RewardPopupState? = null,
    // Server-provided fields (sensible defaults for offline / unauthenticated mode)
    val tierLabel: String = "",
    val playerLevel: Int = 1,
    val videoDoubleEnabled: Boolean = true
)
