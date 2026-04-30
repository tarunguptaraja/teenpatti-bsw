package com.apnagames.teenpatti.domain.model

/**
 * Table limits: maxBet = 64 × boot (blind), potLimit = 512 × boot (8 × maxBet).
 * Ensures consistent stakes across tiers.
 */
data class TableConfig(
    val tierName: String,
    val blindBet: Long,
    val maxBet: Long,
    val potLimit: Long,
    val seenMultiplier: Int = 2,
    val maxBlindCount: Int = 4
) {
    companion object {
        private const val MAX_BET_MULTIPLIER = 64L
        private const val POT_LIMIT_MULTIPLIER = 512L

        fun fromBoot(tierName: String, bootValue: Long): TableConfig = TableConfig(
            tierName = tierName,
            blindBet = bootValue,
            maxBet = bootValue * MAX_BET_MULTIPLIER,
            potLimit = bootValue * POT_LIMIT_MULTIPLIER
        )

        val LOW = fromBoot("Low", 100)
        val MID = fromBoot("Mid", 500)
        val HIGH = fromBoot("High", 2_000)
    }
}
