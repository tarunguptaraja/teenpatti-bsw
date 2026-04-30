package com.apnagames.teenpatti.presentation.home

import com.apnagames.teenpatti.data.MvpProfile
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.model.TableTierId

/** Per-player info shown on the home screen avatar grid. */
data class PlayerChipInfo(
    val name: String,
    val chips: Long,
    val isHuman: Boolean
)

/**
 * One bet-room tier row as shown on the HomeScreen tier grid.
 * Sourced from the server via [TableTierApi] (falls back to hardcoded values when offline).
 */
data class TierDisplayItem(
    val id: TableTierId,
    /** Display name, e.g. "Beginner", "Pro". */
    val label: String,
    /** Formatted boot amount string, e.g. "₹100", "₹2,000", "₹1,00,000". */
    val bootFormatted: String,
    /** Minimum chip balance required to sit at this table (0 = no requirement). */
    val minBalanceRequired: Long,
    val variation: GameVariation = GameVariation.CLASSIC,
    val badge: String? = null
)

data class HomeUiState(
    val isLoading: Boolean = false,
    val selectedDifficulty: BotDifficulty = BotDifficulty.EASY,
    val serverUrl: String = "",
    val isTestingConnection: Boolean = false,
    val connectionCheckOk: Boolean? = null,
    val connectionCheckMessage: String? = null,
    /** All 5 players (You + 4 bots) with current chip balances. */
    val players: List<PlayerChipInfo> = emptyList(),
    /** The 10 fixed MVP online profiles (PlayerA–PlayerJ). */
    val mvpProfiles: List<MvpProfile> = emptyList(),
    /** ID of the currently active online identity. */
    val selectedPlayerId: String = "player_a",
    /** Display label for the active profile, e.g. "Player A". */
    val selectedPlayerLabel: String = "Player A",
    val selectedBgIndex: Int = 4,
    val selectedTableIndex: Int = 4,
    val lastMatchResultTitle: String? = null,
    val lastMatchResultMessage: String? = null,
    /**
     * Bet-room tiers fetched from [TableTierApi].
     * Empty = still loading or request failed; HomeScreen falls back to hardcoded tiers.
     */
    val tiers: List<TierDisplayItem> = emptyList(),
    /** True while [TableTierApi.fetchTiers] is in-flight. */
    val isTiersLoading: Boolean = false,
    /** Currently selected game variation for the tier tab row. */
    val selectedVariation: GameVariation = GameVariation.CLASSIC
)
