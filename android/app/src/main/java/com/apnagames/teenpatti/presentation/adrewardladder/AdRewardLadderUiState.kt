package com.apnagames.teenpatti.presentation.adrewardladder

import com.apnagames.teenpatti.data.AdMilestone

enum class MilestoneDisplayState {
    Locked,
    CurrentTarget,
    Claimed
}

data class MilestoneRowState(
    val milestone: AdMilestone,
    val state: MilestoneDisplayState
)

data class AdRewardLadderUiState(
    val adsWatchedToday: Int = 0,
    val dailyCap: Int = 20,
    val milestones: List<MilestoneRowState> = emptyList(),
    val resetCountdownText: String = "",
    val canWatchMore: Boolean = false,
    val baseRewardChips: Long = 20_000L,
    val effectiveRewardChips: Long = 20_000L,
    val totalPossibleDisplay: String = "10 Lakh",
    val rushEnabled: Boolean = false,
    val rushActive: Boolean = false,
    val rushTierName: String? = null,
    val rushSlotId: String? = null,
    val rushMultiplier: Double = 1.0,
    val rushNextChangeText: String = "",
    /** Shown once after watching an ad (reward confirmation banner). Cleared on close or after delay. */
    val lastRewardChips: Long? = null
)
