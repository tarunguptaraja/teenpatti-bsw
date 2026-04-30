package com.apnagames.teenpatti.presentation.progression

/**
 * UI state for the player's progression (level + XP).
 * Used to drive the ProfileLevelBadge in HomeHubRoute.
 */
data class ProgressionUiState(
    val level: Int = 1,
    val currentLevelXP: Long = 0L,
    val totalXP: Long = 0L,
    val nextLevelXPRequired: Long? = null, // null at max level
    val xpRemainingToNextLevel: Long = 0L,
    val progressPercent: Int = 0           // 0–100
) {
    /** Fraction (0.0–1.0) for filling the progress bar. */
    val progressFraction: Float get() = progressPercent.coerceIn(0, 100) / 100f

    /** Formatted XP remaining string for display (e.g. "94K", "3.1K", "500"). */
    val xpRemainingFormatted: String get() = formatXP(xpRemainingToNextLevel)

    private fun formatXP(xp: Long): String = when {
        xp >= 1_000_000L -> "${xp / 1_000_000L}M"
        xp >= 10_000L    -> "${xp / 1_000L}K"
        xp >= 1_000L     -> String.format("%.1fK", xp / 1_000.0)
        else             -> xp.toString()
    }
}
