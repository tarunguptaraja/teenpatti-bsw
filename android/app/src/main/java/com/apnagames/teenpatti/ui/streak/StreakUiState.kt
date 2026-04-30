package com.apnagames.teenpatti.ui.streak

/** Tier of a streak milestone — drives the visual theme of the reward card. */
enum class MilestoneTier {
    BRONZE, SILVER, GOLD, DIAMOND;

    companion object {
        fun from(raw: String): MilestoneTier = when (raw.lowercase()) {
            "silver"  -> SILVER
            "gold"    -> GOLD
            "diamond" -> DIAMOND
            else      -> BRONZE
        }
    }
}

/** Whether the player can interact with a milestone. */
enum class MilestoneStatus {
    LOCKED,    // not reached yet
    CLAIMABLE, // reached but not yet claimed — show CLAIM button
    CLAIMED;   // already claimed — show checkmark

    companion object {
        fun from(raw: String): MilestoneStatus = when (raw) {
            "claimable" -> CLAIMABLE
            "claimed"   -> CLAIMED
            else        -> LOCKED
        }
    }
}

/** One row in the milestone list. */
data class MilestoneUiItem(
    val dayNo: Int,
    val rewardChips: Long,
    val label: String,
    val tier: MilestoneTier,
    val status: MilestoneStatus
)

/** Transient data shown in the claim-success overlay after a successful claim. */
data class ClaimSuccessData(
    val dayNo: Int,
    val chipsAwarded: Long,
    val tier: MilestoneTier,
    val personaMultiplier: Double = 1.0   // e.g. 1.5 for GOLD → shows "1.5× bonus" badge
)

/** Full UI state for the Streaks screen. */
data class StreakUiState(
    val isLoading: Boolean = true,
    /** Number of consecutive days the player has logged in. */
    val currentStreakDay: Int = 0,
    /** Ordered list of milestone cards (low → high day_no). */
    val milestones: List<MilestoneUiItem> = emptyList(),
    /** Day number of the next unclaimed milestone (0 = none). */
    val nextMilestoneDayNo: Int = 0,
    /** Remaining days until the next milestone (0 = claimable now). */
    val daysUntilNextMilestone: Int = 0,
    /** Whether at least one milestone is ready to be claimed. */
    val hasClaimable: Boolean = false,
    /** Persona reward multiplier active for this player (e.g. 1.5 for GOLD). */
    val personaRewardMultiplier: Double = 1.0,
    /** Non-null while the claim-success overlay is visible. */
    val claimSuccess: ClaimSuccessData? = null,
    /** Non-null on a transient error (auto-cleared after display). */
    val errorMessage: String? = null
)
