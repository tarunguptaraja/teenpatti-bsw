package com.apnagames.teenpatti.presentation.gullak

import com.apnagames.teenpatti.data.GullakApi

/**
 * UI state for a single Gullak tier, built from [GullakApi.GullakTierStatus].
 */
data class GullakTierState(
    val tierId: String,
    val displayName: String,
    val isUnlocked: Boolean,
    val storedChips: Long,
    val maxStoredChips: Long,
    val accumulationPerMinute: Long,
    val breakPriceRupees: Int,
    val minIapCount: Int,
    val progress: Float     // 0f..1f
) {
    companion object {
        /** Build from the server DTO. */
        fun from(dto: GullakApi.GullakTierStatus) = GullakTierState(
            tierId                = dto.tierId,
            displayName           = dto.displayName,
            isUnlocked            = dto.isUnlocked,
            storedChips           = dto.storedChips,
            maxStoredChips        = dto.maxStoredChips,
            accumulationPerMinute = dto.accumulationPerMinute,
            breakPriceRupees      = dto.breakPriceRupees,
            minIapCount           = dto.minIapCount,
            progress              = dto.progress.coerceIn(0f, 1f)
        )
    }
}

data class GullakUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val tiers: List<GullakTierState> = emptyList(),
    val iapCount: Int = 0,
    /** Non-null while a break-claim is being processed for a specific tier. */
    val breakingTierId: String? = null,
    val lastBreakResult: BreakResult? = null
)

/** Transient success result shown after a successful break claim. */
data class BreakResult(
    val tierId: String,
    val claimedChips: Long
)
