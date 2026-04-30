package com.apnagames.teenpatti.presentation.gullak

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.GullakApi
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Drives the Gullak (piggy bank) screen.
 *
 * All tier config and accumulated chips are fetched from the server so that
 * the admin can adjust amounts without a client update.
 * Breaking a gullak calls the server, which credits the wallet and resets the tier.
 */
class GullakViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GullakUiState())
    val uiState: StateFlow<GullakUiState> = _uiState.asStateFlow()

    init {
        loadState()
    }

    /** Load (or reload) gullak status from the server. Called on screen entry. */
    fun loadState() {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isLoading = state.tiers.isEmpty() && state.error == null, error = null
                )
            }

            if (!AuthManager.isAuthenticated) {
                _uiState.update { it.copy(isLoading = false, error = "Not authenticated") }
                return@launch
            }

            try {
                val result = withContext(Dispatchers.IO) { GullakApi.fetchStatus() }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = null,
                        tiers = result.tiers.map(GullakTierState::from),
                        iapCount = result.iapCount
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Failed to load Gullak")
                }
            }
        }
    }

    /**
     * Claims all stored chips for [tierId] from the server.
     * On success, triggers a wallet refresh so the HomeHub balance updates.
     */
    fun breakTier(tierId: String) {
        if (_uiState.value.breakingTierId != null) return  // already in progress

        viewModelScope.launch {
            _uiState.update { it.copy(breakingTierId = tierId, lastBreakResult = null) }
            try {
                val result = withContext(Dispatchers.IO) { GullakApi.breakGullak(tierId) }
                _uiState.update {
                    it.copy(
                        breakingTierId = null, lastBreakResult = BreakResult(
                            tierId = result.tierId, claimedChips = result.claimedChips
                        )
                    )
                }
                // Refresh wallet balance so chips/gems update in the top bar
                WalletRepository.requestRefresh()
                // Reload gullak state so the UI shows the reset piggy bank
                loadState()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        breakingTierId = null, error = e.message ?: "Failed to break Gullak"
                    )
                }
            }
        }
    }

    /** Clears the last break result banner. */
    fun dismissBreakResult() {
        _uiState.update { it.copy(lastBreakResult = null) }
    }
}
