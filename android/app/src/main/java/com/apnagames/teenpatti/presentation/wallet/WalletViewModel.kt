package com.apnagames.teenpatti.presentation.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.OfferTriggerBus
import com.apnagames.teenpatti.data.WalletApi
import com.apnagames.teenpatti.data.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Exposes wallet state to the HomeHub screen.
 *
 * The ViewModel no longer owns the fetch logic; it observes [WalletRepository.walletFlow]
 * which is the single source of truth. All network deduplication and cache staleness
 * checks live in the repository.
 */
class WalletViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    private var lowChipsSignaled = false

    /** Refresh wallet balance if stale (> 30 s old). Safe to call from any screen entry. */
    fun refresh() = WalletRepository.refreshIfStale()

    init {
        // Ensure data is loaded; no-ops if a fresh fetch already happened recently.
        WalletRepository.refreshIfStale()

        // Mirror repository state into local UI state.
        viewModelScope.launch {
            WalletRepository.walletFlow.collect { result: WalletApi.WalletResult? ->
                if (result == null) return@collect
                _uiState.update {
                    it.copy(
                        chips    = result.chips,
                        gems     = result.gems,
                        boot     = result.boot,
                        isLoaded = true
                    )
                }
                // Low-chips offer — fire once per dip below threshold.
                val isLow = result.chips < 5_000L
                if (isLow && !lowChipsSignaled) OfferTriggerBus.emit("low_chips")
                lowChipsSignaled = isLow
            }
        }
    }
}
