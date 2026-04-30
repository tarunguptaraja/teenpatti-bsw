package com.apnagames.teenpatti.presentation.wallet

import com.apnagames.teenpatti.utils.formatChips

/**
 * UI state for the player's wallet (server-authoritative balances).
 * Used to drive the WalletPills in HomeHubRoute.
 *
 * [isLoaded] starts false until the first successful server fetch so the UI
 * can show a neutral placeholder instead of "0" while loading.
 */
data class WalletUiState(
    val chips: Long = 0L, val gems: Long = 0L, val boot: Long = 0L, val isLoaded: Boolean = false
) {
    /**
     * True when chips are below the floor required for the cheapest tier (Beginner = 500 chips).
     * Shown as a warning banner in HomeHub so the player knows to top up.
     */
    val isLowChips: Boolean get() = isLoaded && chips < 500L

    /** Formatted chips string for display (e.g. "12.5K", "1M", "850"). */
    val chipsFormatted: String get() = if (isLoaded) chips.formatChips() else "—"

    /** Formatted gems string for display. */
    val gemsFormatted: String get() = if (isLoaded) gems.formatChips() else "—"
}
