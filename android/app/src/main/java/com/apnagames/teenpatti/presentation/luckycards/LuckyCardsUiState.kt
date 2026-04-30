package com.apnagames.teenpatti.presentation.luckycards

import com.apnagames.teenpatti.domain.hand.HandRank
import com.apnagames.teenpatti.domain.model.Card

data class LuckyCardsUiState(
    val cardsCount: Int = 0,
    val revealedCards: List<Card>? = null,
    val handRank: HandRank? = null,
    val rewardChips: Long = 0L,
    val claimed: Boolean = false,
    val doubled: Boolean = false,
    val countdownMillis: Long = 0L,
    val prizeBreakdownExpanded: Boolean = false,
    val showResultPopup: Boolean = false
) {
    val canReveal: Boolean get() = cardsCount >= 3 && revealedCards == null
    val canClaim: Boolean get() = handRank != null && !claimed
    val canDouble: Boolean get() = handRank != null && !doubled && !claimed
}
