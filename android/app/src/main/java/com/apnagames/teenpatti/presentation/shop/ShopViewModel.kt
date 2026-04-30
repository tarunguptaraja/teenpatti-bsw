package com.apnagames.teenpatti.presentation.shop

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.IAPApi
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.OfferTriggerBus
import com.apnagames.teenpatti.data.ShopCatalogService
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.data.auth.AuthManager
import com.apnagames.teenpatti.data.billing.BillingManager
import com.apnagames.teenpatti.data.billing.PurchaseUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShopViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    init {
        loadLocalThenRefresh()
        collectPurchaseUpdates()
    }

    private fun loadLocalThenRefresh() {
        val local = ShopCatalogService.localFallbackCatalog()
        _uiState.update {
            it.copy(
                isLoading = false,
                isRefreshing = false,
                error = null,
                nonBlockingNotice = null,
                usingOfflineCatalog = true,
                catalog = local,
                selectedTabIndex = it.selectedTabIndex.coerceIn(0, (local.tabs.size - 1).coerceAtLeast(0))
            )
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isLoading = state.catalog == null,
                    isRefreshing = state.catalog != null,
                    error = null,
                    nonBlockingNotice = if (state.catalog != null && state.usingOfflineCatalog) "Refreshing catalog..." else null
                )
            }
            ShopCatalogService.fetch()
                .onSuccess { catalog ->
                    if (catalog.tabs.isEmpty()) {
                        _uiState.update { state ->
                            if (state.catalog != null) {
                                state.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    nonBlockingNotice = "Offline catalog"
                                )
                            } else {
                                state.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    error = "Shop catalog is empty"
                                )
                            }
                        }
                        return@onSuccess
                    }
                    _uiState.update { state ->
                        val currentTabId = state.selectedTab?.id
                        val nextIndex = currentTabId
                            ?.let { id -> catalog.tabs.indexOfFirst { it.id == id } }
                            ?.takeIf { it >= 0 }
                            ?: state.selectedTabIndex
                        val clamped = nextIndex.coerceIn(0, (catalog.tabs.size - 1).coerceAtLeast(0))
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = null,
                            nonBlockingNotice = null,
                            usingOfflineCatalog = false,
                            catalog = catalog,
                            selectedTabIndex = clamped
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { state ->
                        if (state.catalog != null) {
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = null,
                                nonBlockingNotice = "Offline catalog",
                                usingOfflineCatalog = true
                            )
                        } else {
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = e.message ?: "Failed to load shop"
                            )
                        }
                    }
                }
        }
    }

    fun selectTab(index: Int) {
        _uiState.update {
            val max = (it.tabs.size - 1).coerceAtLeast(0)
            it.copy(selectedTabIndex = index.coerceIn(0, max), nonBlockingNotice = it.nonBlockingNotice)
        }
    }

    /**
     * Initiates the Google Play purchase flow for [productId].
     * Outcome delivered via [BillingManager.purchaseUpdates] → [collectPurchaseUpdates].
     */
    fun startPurchase(activity: Activity, productId: String) {
        if (_uiState.value.purchaseState is ShopPurchaseState.InProgress) return
        _uiState.update { it.copy(purchaseState = ShopPurchaseState.InProgress) }
        BillingManager.queryAndLaunch(activity, productId, AuthManager.currentUserId)
    }

    /** Clears any terminal purchase state (Success/Error) back to Idle. */
    fun dismissPurchaseState() {
        _uiState.update { it.copy(purchaseState = ShopPurchaseState.Idle) }
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private fun collectPurchaseUpdates() {
        viewModelScope.launch {
            BillingManager.purchaseUpdates.collect { update ->
                when (update) {
                    is PurchaseUpdate.Success -> handlePurchaseSuccess(update)
                    is PurchaseUpdate.Cancelled -> {
                        _uiState.update { it.copy(purchaseState = ShopPurchaseState.Idle) }
                    }
                    is PurchaseUpdate.Error -> {
                        _uiState.update {
                            it.copy(purchaseState = ShopPurchaseState.Error(update.message))
                        }
                    }
                }
            }
        }
    }

    private fun handlePurchaseSuccess(update: PurchaseUpdate.Success) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    IAPApi.verifyAndGrant(
                        productId     = update.productId,
                        purchaseToken = update.purchaseToken,
                        orderId       = update.orderId
                    )
                }

                _uiState.update {
                    it.copy(
                        purchaseState = ShopPurchaseState.Success(
                            productId     = result.productId,
                            amountGranted = result.amountGranted,
                            currencyCode  = result.currencyCode
                        )
                    )
                }
                InAppMessageEventTracker.onPurchaseCompleted()
                // Tell WalletViewModel(s) to refresh so the top bar shows updated balance.
                WalletRepository.requestRefresh()
                // Trigger post-purchase offer refresh (e.g., upsell or loyalty offer).
                OfferTriggerBus.emit("purchase_completed")
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        purchaseState = ShopPurchaseState.Error(
                            e.message ?: "Purchase verification failed"
                        )
                    )
                }
            }
        }
    }
}
