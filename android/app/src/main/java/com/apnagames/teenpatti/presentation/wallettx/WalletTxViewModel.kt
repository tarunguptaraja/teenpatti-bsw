package com.apnagames.teenpatti.presentation.wallettx

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.WalletApi
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the wallet transaction history screen.
 * Loads wallet transactions in pages (20 per request), newest first.
 */
class WalletTxViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(WalletTxUiState())
    val uiState: StateFlow<WalletTxUiState> = _uiState.asStateFlow()
    private var nextCursor: Long = 0L

    init {
        load()
    }

    fun load() {
        loadPage(reset = true)
    }

    fun loadMore() {
        loadPage(reset = false)
    }

    private fun loadPage(reset: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value
            if (reset) {
                _uiState.update {
                    it.copy(
                        isLoading = true,
                        isLoadingMore = false,
                        error = null,
                        loadMoreError = null
                    )
                }
            } else {
                if (current.isLoading || current.isLoadingMore || !current.hasMore || nextCursor <= 0L) return@launch
                _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
            }

            if (!AuthManager.isAuthenticated) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        hasMore = false,
                        error = "Not authenticated"
                    )
                }
                return@launch
            }

            try {
                val page = withContext(Dispatchers.IO) {
                    WalletApi.fetchTransactions(
                        limit = 20,
                        beforeId = if (reset) 0L else nextCursor
                    )
                }
                nextCursor = page.nextCursor
                _uiState.update {
                    val merged = if (reset) {
                        page.transactions
                    } else {
                        (it.transactions + page.transactions).distinctBy { txn -> txn.id }
                    }
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        transactions = merged,
                        hasMore = page.hasMore && page.nextCursor > 0L,
                        error = null,
                        loadMoreError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        hasMore = if (reset) false else it.hasMore,
                        error = if (reset) (e.message ?: "Failed to load transactions") else it.error,
                        loadMoreError = if (reset) null else (e.message ?: "Failed to load more transactions")
                    )
                }
            }
        }
    }
}
