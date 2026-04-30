package com.apnagames.teenpatti.data

/**
 * Thin adapter kept for backward compatibility.
 *
 * All calls now route through [WalletRepository], which deduplicates concurrent
 * fetches and maintains the single source of truth for wallet state.
 * New callers should use [WalletRepository] directly.
 */
object WalletRefreshBus {

    /** Signal that the wallet balance has changed and should be refreshed. */
    fun requestRefresh() = WalletRepository.requestRefresh()
}
