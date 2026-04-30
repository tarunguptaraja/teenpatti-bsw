package com.apnagames.teenpatti.domain.engine

/**
 * Game actions dispatched to the engine.
 *
 * To use saved table anchor points in the app, fetch them in the UI layer (where you have
 * [android.content.Context]): use [com.apnagames.teenpatti.ui.table.TableAnchorRepository.getEffectiveAnchors].
 * Example: in a Composable use `TableAnchorRepository.getEffectiveAnchors(LocalContext.current)`.
 */
sealed interface PlayerAction {
    data object Pack : PlayerAction
    data object Call : PlayerAction
    data class Raise(val amount: Long) : PlayerAction
    data object Show : PlayerAction
    data object SeeCards : PlayerAction
    data object NewRound : PlayerAction
    data class ReplaySeed(val seed: Long) : PlayerAction
    data object SideShowRequest : PlayerAction
    data object SideShowAccept : PlayerAction
    data object SideShowReject : PlayerAction
    data class SendGift(
        val giftId: String,
        val targetSeat: Int?,
        val targetAll: Boolean,
        val chipCost: Long,
        val displayName: String,
        val animationKey: String = ""
    ) : PlayerAction
    data class TipDealer(val amount: Long) : PlayerAction
}
