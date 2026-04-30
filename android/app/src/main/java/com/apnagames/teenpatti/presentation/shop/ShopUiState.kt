package com.apnagames.teenpatti.presentation.shop

import com.apnagames.teenpatti.data.ShopCatalog

/** State of an in-app purchase flow. */
sealed class ShopPurchaseState {
    /** No purchase in progress. */
    object Idle : ShopPurchaseState()

    /** Waiting for Google Play or server to respond. */
    object InProgress : ShopPurchaseState()

    /** Purchase verified and wallet credited. */
    data class Success(
        val productId: String,
        val amountGranted: Long,
        val currencyCode: String   // "chips" or "gems"
    ) : ShopPurchaseState()

    /** Purchase failed (billing, network, or server error). */
    data class Error(val message: String) : ShopPurchaseState()
}

data class ShopUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val nonBlockingNotice: String? = null,
    val usingOfflineCatalog: Boolean = false,
    val catalog: ShopCatalog? = null,
    val selectedTabIndex: Int = 0,
    val purchaseState: ShopPurchaseState = ShopPurchaseState.Idle
) {
    val tabs get() = catalog?.tabs.orEmpty()
    val selectedTab get() = tabs.getOrNull(selectedTabIndex)
}
