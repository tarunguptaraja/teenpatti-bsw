package com.apnagames.teenpatti.presentation.offers

import com.apnagames.teenpatti.data.OfferApi

/**
 * UI state for the server-driven offer popup queue.
 *
 * [queue] is the ordered list of offers still to be shown.
 * The head of the list ([currentOffer]) is the one currently displayed.
 * Each call to [OfferQueueViewModel.dismissCurrent] drops the head and
 * the next offer (if any) automatically becomes visible.
 */
data class OfferQueueState(
    /** Remaining offers to show, in server-defined priority order. */
    val queue: List<OfferApi.OfferItem> = emptyList(),

    /** True while the initial fetch is in-flight. */
    val isLoading: Boolean = false,

    /** Remaining time for the currently visible offer's window, if time-limited. */
    val countdownRemainingMs: Long? = null
) {
    /** The offer currently displayed (head of the queue). Null = nothing to show. */
    val currentOffer: OfferApi.OfferItem? get() = queue.firstOrNull()

    /** True when at least one offer is waiting to be shown. */
    val hasOffer: Boolean get() = queue.isNotEmpty()
}
