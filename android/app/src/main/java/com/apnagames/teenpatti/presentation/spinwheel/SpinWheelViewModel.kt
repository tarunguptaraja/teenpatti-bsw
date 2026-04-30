package com.apnagames.teenpatti.presentation.spinwheel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.SpinWheelApi
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class SpinWheelViewModel : ViewModel() {

    private val TAG = "SpinWheelViewModel"

    private val _uiState = MutableStateFlow(SpinWheelUiState())
    val uiState: StateFlow<SpinWheelUiState> = _uiState.asStateFlow()

    init { loadAll() }

    // ── Load ─────────────────────────────────────────────────────────────────

    fun loadAll() {
        if (!AuthManager.isAuthenticated) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val config = withContext(Dispatchers.IO) { SpinWheelApi.fetchConfig() }
                val status = withContext(Dispatchers.IO) { SpinWheelApi.fetchStatus() }
                _uiState.update {
                    it.copy(
                        segments           = config.segments,
                        purchaseCostChips  = config.purchaseCostChips,
                        maxAdSpinsPerDay   = config.maxAdSpinsPerDay,
                        secondarySpinType  = config.secondarySpinType,
                        freeSpinAvailable  = status.freeSpinAvailable,
                        adSpinsRemaining   = status.adSpinsRemaining,
                        canPurchase        = status.canPurchase,
                        nextFreeSpinAt     = status.nextFreeSpinAt,
                        isLoading          = false,
                        errorMessage       = null
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "loadAll failed: ${e.message}")
                _uiState.update { it.copy(isLoading = false, errorMessage = "Could not load spin wheel. Check connection.") }
            }
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    fun onFreeSpinClicked() {
        val key = UUID.randomUUID().toString()
        executeSpin("free", key)
    }

    /** Called before showing the ad. Returns the key so the Route can use it after the ad. */
    fun prepareAdSpin(): String {
        val key = UUID.randomUUID().toString()
        _uiState.update { it.copy(pendingIdempotencyKey = key) }
        return key
    }

    fun onAdWatchCompleted() {
        executeSpin("ad", _uiState.value.pendingIdempotencyKey)
    }

    fun onPurchaseAndSpin() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val purchaseKey = UUID.randomUUID().toString()
                val purchase = withContext(Dispatchers.IO) { SpinWheelApi.purchaseToken(purchaseKey) }
                WalletRepository.requestRefresh()
                val spinKey = UUID.randomUUID().toString()
                _uiState.update { it.copy(isLoading = false) }
                executeSpin("purchased", spinKey, tokenId = purchase.tokenId)
            } catch (e: Exception) {
                Log.w(TAG, "purchase failed: ${e.message}")
                val msg = when {
                    e.message?.contains("INSUFFICIENT_CHIPS", ignoreCase = true) == true ||
                    e.message?.contains("402", ignoreCase = true) == true ->
                        "Not enough chips to purchase a spin"
                    else -> "Purchase failed. Try again."
                }
                _uiState.update { it.copy(isLoading = false, snackMessage = msg) }
            }
        }
    }

    fun onDismissResult() {
        _uiState.update { it.copy(phase = SpinPhase.Idle, targetSegmentIndex = -1) }
        loadAll()  // refresh quota
    }

    fun clearSnack() {
        _uiState.update { it.copy(snackMessage = null) }
    }

    // ── Core spin execution ───────────────────────────────────────────────────

    private fun executeSpin(source: String, idempotencyKey: String, tokenId: Long? = null) {
        if (idempotencyKey.isBlank()) return
        viewModelScope.launch {
            // Start animation immediately (targetSegmentIndex = -1 → free-spin phase).
            _uiState.update {
                it.copy(
                    phase                = SpinPhase.Spinning,
                    pendingIdempotencyKey = idempotencyKey,
                    targetSegmentIndex   = -1
                )
            }
            try {
                val result = withContext(Dispatchers.IO) {
                    SpinWheelApi.spin(source, idempotencyKey, tokenId)
                }
                // Server responded — set target segment; animation will decelerate to it.
                _uiState.update {
                    it.copy(
                        targetSegmentIndex = result.segmentIndex,
                        wonLabel           = result.label,
                        wonPrizeType       = result.prizeType,
                        wonChips           = result.chipsAwarded,
                        wonMultiplier      = result.multiplier,
                        newBalance         = result.newBalance
                        // phase stays Spinning until animation ends; Screen calls onAnimationDone()
                    )
                }
                WalletRepository.requestRefresh()
            } catch (e: Exception) {
                Log.w(TAG, "spin failed: ${e.message}")
                val msg = when {
                    e.message?.contains("FREE_SPIN_USED", ignoreCase = true) == true -> "Free spin already used today"
                    e.message?.contains("AD_SPIN_LIMIT", ignoreCase = true) == true  -> "Ad spin limit reached"
                    else -> "Spin failed. Try again."
                }
                _uiState.update { it.copy(phase = SpinPhase.Idle, snackMessage = msg) }
            }
        }
    }

    /** Called by the Screen once the wheel animation finishes rotating. */
    fun onAnimationDone() {
        _uiState.update { it.copy(phase = SpinPhase.Result) }
    }
}
