package com.apnagames.teenpatti.presentation.wallettx

import com.apnagames.teenpatti.data.WalletApi

data class WalletTxUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val loadMoreError: String? = null,
    val hasMore: Boolean = false,
    val transactions: List<WalletApi.WalletTransaction> = emptyList()
) {
    val isEmpty: Boolean get() = !isLoading && transactions.isEmpty() && error == null
}
