package com.apnagames.teenpatti.domain.model

data class GameState(
    val variation: GameVariation = GameVariation.CLASSIC,
    val wildJokerRanks: Set<Int> = emptySet(),
    val tableId: String = "local-table",
    /** Authoritative table seat capacity from the server snapshot. */
    val seatCount: Int = 5,
    /** Current authoritative hand id (PvP) when a hand is active. */
    val handId: String? = null,
    val phase: GamePhase = GamePhase.WAITING_FOR_PLAYERS,
    val pot: Long = 0,
    val myChips: Long = 10_000,
    val activePlayerIndex: Int = 0,
    /** Authoritative backend seat index for the active player (PvP). */
    val activePlayerSeatIndex: Int? = null,
    /** Authoritative backend seat index for the local player (PvP). */
    val mySeatIndex: Int? = null,
    val players: List<PlayerState> = emptyList(),
    val lastActionText: String? = null,
    val actionLog: List<String> = emptyList(),

    val config: TableConfig = TableConfig.LOW,
    val currentBet: Long = TableConfig.LOW.blindBet,
    /** Server-authoritative turn deadline (epoch millis) for PvP action phase. */
    val turnDeadlineEpochMs: Long? = null,
    /** Server-authoritative turn duration for PvP (seconds). */
    val turnTimeSeconds: Int? = null,
    /** Server-authoritative showdown reveal deadline (epoch millis), if a reveal is in progress. */
    val showdownRevealUntilEpochMs: Long? = null,
    /** Optional server phase timestamps for reconnect-safe animation sync. */
    val dealingStartedAtEpochMs: Long? = null,
    val actionStartedAtEpochMs: Long? = null,
    val settlementStartedAtEpochMs: Long? = null,
    /** Publicly revealed showdown cards keyed by backend seat index. */
    val revealedCardsBySeat: Map<Int, List<Card>> = emptyMap(),
    /** Public hand-rank labels during showdown reveal, keyed by backend seat index. */
    val handRankLabelsBySeat: Map<Int, String> = emptyMap(),
    /** Whether server provided legal-actions snapshot hints for the local seat. */
    val serverActionHintsAvailable: Boolean = false,
    /** Whether the local seat had an entry in legal_actions_by_seat. */
    val serverHasSeatActionHints: Boolean = false,
    /** Server-authoritative legal actions for local seat. */
    val canPackServer: Boolean = false,
    val canSeeServer: Boolean = false,
    val canCallServer: Boolean = false,
    val canRaiseServer: Boolean = false,
    val canShowServer: Boolean = false,
    val canSideShowServer: Boolean = false,
    val canSideShowAcceptServer: Boolean = false,
    val canSideShowRejectServer: Boolean = false,
    /** Server-authoritative amounts/constraints for local seat. */
    val serverCallAmount: Long = 0,
    val serverCurrentStakeAmount: Long = 0,
    val serverExactBetOptions: List<Long> = emptyList(),
    val serverSecondaryBetAmount: Long = 0,
    val serverMinRaiseAmount: Long = 0,
    val serverMaxRaiseAmount: Long = 0,
    val serverRaiseStepAmount: Long = 0,
    val serverSupportedRaiseAmounts: List<Long> = emptyList(),
    val serverShowAmount: Long = 0,
    val serverSideShowAmount: Long = 0,
    /** Optional server UI hints for labels. */
    val serverPrimaryCallLabel: String? = null,
    val serverAmountUnitLabel: String? = null,
    /** Server hint for context action slot: "show", "sideshow", or "none". */
    val serverContextAction: String? = null,

    val pendingSideShowFromIndex: Int? = null,
    val pendingSideShowToIndex: Int? = null,

    val lastWinnerIndex: Int? = null,
    val lastWinAmount: Long = 0,

    val roundNumber: Int = 1,
    val roundSeed: Long = 0L,
    val matchSeed: Long = 42L,
    val actionCounter: Long = 0L,
    val terminationReason: MatchTerminationReason? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.CONNECTED,
    val isResumingSession: Boolean = false,
    val isReconnectingSession: Boolean = false,
    val reconnectAttempt: Int = 0,
    /** Deadline for reconnect grace UX countdown (epoch millis). */
    val reconnectDeadlineEpochMs: Long? = null,
    /** True when another device has taken ownership of this account's table session. */
    val sessionTakenOver: Boolean = false,
    val sessionTakenOverMessage: String? = null,
    val serverDisabledReasons: Map<String, String> = emptyMap(),

    /** Seat index of the player who just acted (for active speaker glow). Cleared on new round. */
    val lastActorIndex: Int? = null,
    /** Queue of server-authoritative gift flight events for UI animation. */
    val giftFlights: List<GiftFlightEvent> = emptyList(),
    /** Queue of incoming emoji reaction events (from all players at the table). */
    val reactionEvents: List<ReactionEvent> = emptyList(),
    /** Queue of incoming quick-message events (from all players at the table). */
    val quickMessages: List<QuickMessageEvent> = emptyList(),
    /** Active dealer ID for this table — "" means use the default (first catalog item). */
    val activeDealerId: String = "",
    /** Recent dealer tip events for seat toast display. */
    val dealerTipEvents: List<DealerTipEvent> = emptyList(),
    /** Most recent dealer-switch event (shown as broadcast notification). */
    val dealerSwitchedEvent: DealerSwitchedEvent? = null,
    /**
     * True after the player taps Stand Up and the server has freed their seat.
     * They remain on the game screen as a spectator (no action controls, "New Game" button shown).
     */
    val isSpectating: Boolean = false,

    // ── Private table metadata ─────────────────────────────────────────────────
    val isPrivateTable: Boolean = false,
    val joinCode: String = "",
    val hostUserId: String = "",
    val privateStarted: Boolean = false
)

data class DealerTipEvent(
    val eventId: String,
    val fromUserId: String,
    val fromSeat: Int,
    val fromName: String,
    val dealerId: String,
    val chipCost: Long,
    val sentAtEpochMs: Long
)

data class DealerSwitchedEvent(
    val eventId: String,
    val fromUserId: String,
    val fromSeat: Int,
    val fromName: String,
    val dealerId: String,
    val displayName: String,
    val avatarKey: String,
    val switchCostChips: Long
)

enum class GamePhase {
    WAITING_FOR_PLAYERS,
    ROUND_BOOT_COLLECTION,
    ROUND_DEALING,
    ROUND_BETTING,
    ROUND_SHOWDOWN,
    ROUND_SETTLEMENT,
    ROUND_WINNER_CELEBRATION,
    MATCH_TERMINATED
}

enum class MatchTerminationReason {
    PLAYER_BANKRUPT,
    PLAYER_EXITED,
    INSUFFICIENT_PLAYERS,
    ENGINE_ERROR
}

enum class ConnectionStatus {
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    DESYNCED,
    ERROR
}

data class PlayerState(
    val id: String,
    val name: String,
    val avatarKey: String? = null,
    val isBot: Boolean = true,
    val chips: Long,
    val isEliminated: Boolean = false,
    val isPacked: Boolean = false,
    val isSeen: Boolean = false,
    val currentBet: Long = 0,
    val hand: List<Card> = emptyList(),
    val tableHandsWon: Int = 0,
    val tableChipNet: Long = 0,
    /** Authoritative backend seat index (PvP). */
    val seatIndex: Int = -1,
    /** Sticky gift shown on the avatar until replaced. */
    val activeGift: ActiveGift? = null
)

data class ActiveGift(
    val giftId: String,
    val displayName: String,
    val animationKey: String,
    val chipCost: Long,
    val fromUserId: String,
    val sentAtEpochMs: Long
)

data class GiftFlightEvent(
    val eventId: String,
    val fromSeatIndex: Int,
    val targetSeatIndexes: List<Int>,
    val giftId: String,
    val displayName: String,
    val animationKey: String,
    val targetAll: Boolean,
    val totalCost: Long,
    val sentAtEpochMs: Long
)

data class ReactionEvent(
    val eventId: String,
    val fromUserId: String,
    val fromSeat: Int,
    val fromName: String,
    val reactionId: String,
    val emoji: String,
    val displayName: String,
    val sentAtEpochMs: Long
)

data class QuickMessageEvent(
    val eventId: String,
    val fromUserId: String,
    val fromSeat: Int,
    val fromName: String,
    val messageId: Long,
    val messageText: String,
    val sentAtEpochMs: Long
)
