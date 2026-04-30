package com.apnagames.teenpatti.presentation.table

import com.apnagames.teenpatti.domain.model.GameVariation

data class TableUiState(
    val title: String = "Teen Patti",
    val tableId: String = "",          // e.g. "tbl_000001" — shown as debug badge on game screen
    val seatCount: Int = 5,
    val handId: String? = null,
    val phaseText: String = "BETTING",
    val isDealingPhase: Boolean = false,
    val isBettingPhase: Boolean = false,
    val isShowdownPhase: Boolean = false,
    val isSettlementPhase: Boolean = false,
    val pot: Long = 0,
    val myChips: Long = 0,
    val activePlayerName: String = "",
    /** True when it is the local human player's turn to act (authoritative from game rules). */
    val isMyTurn: Boolean = false,
    /** Server snapshot truth for local player card state (blind vs seen). */
    val isMyCardsSeenByServer: Boolean = false,
    val mySeatIndex: Int? = null,
    val activePlayerSeatIndex: Int? = null,
    val lastActionText: String? = null,
    val actionLog: List<String> = emptyList(),

    // NEW
    val players: List<PlayerUi> = emptyList(),

    val callAmount: Long = 0,
    val showAmount: Long = 0,
    val currentStakeAmount: Long = 0,
    val exactBetOptions: List<Long> = emptyList(),
    val secondaryBetAmount: Long = 0,
    val callButtonLabel: String = "Call",
    val callAmountUnitLabel: String = "blind",
    val minRaiseAmount: Long = 100,
    val maxRaiseAmount: Long = 0,
    val raiseStepAmount: Long = 0,
    val supportedRaiseAmounts: List<Long> = emptyList(),
    val canPack: Boolean = true,
    val canCall: Boolean = true,
    val canRaise: Boolean = true,
    val canShow: Boolean = false,
    val canSee: Boolean = true,
    val showShowAction: Boolean = false,
    val showSideShowAction: Boolean = false,
    val canSideShowRequest: Boolean = false,
    val isSideShowIncoming: Boolean = false,
    val canSideShowAccept: Boolean = false,
    val canSideShowReject: Boolean = false,
    val sideShowFromName: String? = null,
    val winnerText: String? = null,
    val winnerSeatIndex: Int? = null,
    val myHandLabel: String? = null,
    val winnerLabel: String? = null,
    val isShowdownRevealPhase: Boolean = false,
    val showdownRevealUntilEpochMs: Long? = null,
    val dealingStartedAtEpochMs: Long? = null,
    val actionStartedAtEpochMs: Long? = null,
    val settlementStartedAtEpochMs: Long? = null,
    val revealedSeatCards: Map<Int, List<String>> = emptyMap(),
    val handRankLabelBySeat: Map<Int, String> = emptyMap(),
    val isLoading: Boolean = false,
    /** Seat index of player who just acted (for active speaker glow). */
    val lastActorSeatIndex: Int? = null,
    /** Seconds left for human to act when it's their turn (null when not applicable). When 0, user is auto-packed. */
    val moveTimeRemaining: Int? = null,
    /** Seconds left on the pie for the active bot (7 down to 0). Null when not a bot's turn or when human. */
    val activePlayerTimeRemaining: Int? = null,
    /** Server-authoritative turn deadline (epoch millis) for visual timers. */
    val turnDeadlineEpochMs: Long? = null,
    /** Server-authoritative configured turn duration in seconds. */
    val turnTimeSeconds: Int? = null,
    /** Boot (blind) value for footer display. */
    val bootValue: Long = 0,
    /** Pot limit for footer display. */
    val potLimit: Long = 0,
    /** Max bet for footer display. */
    val maxBetDisplay: Long = 0,
    /** Max number of rounds a player can stay blind before cards are auto-revealed. */
    val maxBlindCount: Int = 4,
    val connectionText: String = "Connected",
    val connectionMode: ConnectionUiMode = ConnectionUiMode.LIVE,
    val isConnectionLive: Boolean = true,
    val isConnectionResuming: Boolean = false,
    val isConnectionReconnecting: Boolean = false,
    val isConnectionDesynced: Boolean = false,
    val reconnectAttempt: Int = 0,
    val reconnectDeadlineEpochMs: Long? = null,
    val canRetryConnection: Boolean = false,
    val actionHintText: String? = null,
    val isSessionTakenOver: Boolean = false,
    val sessionTakenOverMessage: String? = null,
    val giftFlights: List<GiftFlightUi> = emptyList(),
    val reactionEvents: List<ReactionEventUi> = emptyList(),
    val quickMessages: List<QuickMessageEventUi> = emptyList(),
    val activeDealerId: String = "",
    val dealerTipEvents: List<DealerTipEventUi> = emptyList(),
    val dealerSwitchedEvent: DealerSwitchedEventUi? = null,
    /** Round number (for dealer seat derivation in UI). */
    val roundNumber: Int = 1,
    /** Seconds remaining in the new-round countdown (3, 2, 1). Null when not counting down. */
    val countdownRemaining: Int? = null,
    /**
     * True from the moment BETTING starts on a fresh deal until the card-fly animation
     * completes (~3.2 s).  While true, action controls and move timers are suppressed so
     * the player is not asked to act while cards are still in the air.
     */
    val isCardDealInProgress: Boolean = false,
    /** True while the server is in the "boot" collection phase (≈ 2 s at round start). */
    val isBootCollectionInProgress: Boolean = false,
    /**
     * True after the player taps Stand Up and the server has freed their seat.
     * They remain on the game screen watching other players; action controls are hidden
     * and a "New Game" button is shown instead.
     */
    val isSpectating: Boolean = false,

    // ── Private table fields ──────────────────────────────────────────────────
    val isPrivateTable: Boolean = false,
    val joinCode: String = "",
    val isPrivateHost: Boolean = false,
    val privateStarted: Boolean = false,
    val showInviteDialog: Boolean = false,

    // ── Variation fields ──────────────────────────────────────────────────────
    val variation: GameVariation = GameVariation.CLASSIC,
    /** Card ranks that are wild jokers (for AK47 overlay). E.g. {14, 13, 4, 7} for AK47. */
    val wildJokerRanks: Set<Int> = emptySet()
)

enum class ConnectionUiMode {
    LIVE,
    CONNECTING,
    PAUSED,
    RESUMING,
    RECONNECTING,
    DESYNCED,
    ERROR
}

data class PlayerUi(
    val name: String,
    val chips: Long,
    val isPacked: Boolean,
    val isSeen: Boolean,
    val currentBet: Long,
    val isActive: Boolean,
    val isMe: Boolean,
    val handLabels: List<String>, // NEW
    val seatIndex: Int = -1,
    val visualSlot: Int = -1,
    val id: String = "",
    val avatarKey: String? = null,
    val tableHandsWon: Int = 0,
    val tableChipNet: Long = 0,
    val activeGift: ActiveGiftUi? = null,
    val activeEmojiText: String? = null,
    val isEmoji: Boolean = true
)

data class ActiveGiftUi(
    val giftId: String,
    val displayName: String,
    val animationKey: String,
    val fromUserId: String,
    val sentAtEpochMs: Long
)

data class GiftFlightUi(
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

data class ReactionEventUi(
    val eventId: String,
    val fromSeat: Int,
    val fromName: String,
    val emoji: String,
    val displayName: String,
    val sentAtEpochMs: Long
)

data class QuickMessageEventUi(
    val eventId: String,
    val fromSeat: Int,
    val fromName: String,
    val messageText: String,
    val sentAtEpochMs: Long
)

data class DealerTipEventUi(
    val eventId: String,
    val fromName: String,
    val fromSeat: Int,
    val dealerId: String,
    val chipCost: Long,
    val sentAtEpochMs: Long
)

data class DealerSwitchedEventUi(
    val eventId: String,
    val fromName: String,
    val dealerId: String,
    val displayName: String,
    val avatarKey: String,
    val switchCostChips: Long
)
