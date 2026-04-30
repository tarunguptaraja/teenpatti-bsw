package com.apnagames.teenpatti.presentation.table

sealed interface TableUiAction {
    data object ExitClicked : TableUiAction
    /** Pack current hand, free seat, stay on screen as spectator. */
    data object StandUpClicked : TableUiAction
    /** Finish current hand normally, then auto-stand-up after it settles. */
    data object StandUpNextRoundClicked : TableUiAction
    /** Pack current hand, leave table, auto-find a new table at same difficulty. */
    data object SwitchTableClicked : TableUiAction

    data object PackClicked : TableUiAction
    data object CallClicked : TableUiAction
    data class RaiseClicked(val amount: Long) : TableUiAction
    data object ShowClicked : TableUiAction
    data object SeeClicked : TableUiAction
    data object NewRoundClicked : TableUiAction
    /** Start the 3–2–1 countdown overlay; ViewModel will dispatch NewRound when done. */
    data object StartNewRoundCountdown : TableUiAction
    /** Cancel an in-progress new-round countdown (e.g. config change or user back). */
    data object CancelCountdown : TableUiAction
    data class ReplaySeedClicked(val seed: Long) : TableUiAction
    data object SideShowClicked : TableUiAction
    data object SideShowAcceptClicked : TableUiAction
    data object SideShowRejectClicked : TableUiAction
    data class SendGiftClicked(
        val giftId: String,
        val targetSeat: Int?,
        val targetAll: Boolean,
        val chipCost: Long,
        val displayName: String,
        val animationKey: String = ""
    ) : TableUiAction
    
    data class SendEmojiClicked(
        val emojiOrText: String,
        val isEmoji: Boolean
    ) : TableUiAction

    data object RetryConnectionClicked : TableUiAction

    // ── Private table actions ─────────────────────────────────────────────────
    data object ShareTableCode : TableUiAction
    data class SeatInviteTapped(val seatIndex: Int) : TableUiAction
    data object StartPrivateGame : TableUiAction

    // ── Table social actions ──────────────────────────────────────────────────
    /** Send an emoji reaction to all players at the table. */
    data class SendReaction(val reactionId: String) : TableUiAction
    /** Send a predefined quick message to all players at the table. */
    data class SendQuickMessage(val messageId: Long) : TableUiAction

    // ── Dealer actions ────────────────────────────────────────────────────────
    /** Tip the current dealer the given chip amount. */
    data class SendDealerTip(val dealerId: String, val chipCost: Long) : TableUiAction
    /** Switch the table's active dealer (pays switchCostChips). */
    data class SwitchDealer(val dealerId: String, val switchCost: Long) : TableUiAction
}
