package com.apnagames.teenpatti.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Outcome emitted to [BillingManager.purchaseUpdates] after a billing flow completes. */
sealed class PurchaseUpdate {
    /** Google Play confirmed the purchase; orderId, productId and token are ready to verify. */
    data class Success(
        val productId: String,
        val purchaseToken: String,
        val orderId: String
    ) : PurchaseUpdate()

    /** The user cancelled the purchase dialog. */
    object Cancelled : PurchaseUpdate()

    /** Any billing error (network, item unavailable, etc.). */
    data class Error(val message: String) : PurchaseUpdate()
}

/**
 * Singleton wrapper around Google Play's [BillingClient].
 *
 * Usage:
 * 1. Call [ensureInit] once (e.g. in the Shop composable) to connect to the Play store.
 * 2. Call [queryAndLaunch] with the Play product-ID to start a purchase.
 * 3. Collect [purchaseUpdates] in the ViewModel to react to outcomes.
 */
object BillingManager {

    private val _purchaseUpdates = MutableSharedFlow<PurchaseUpdate>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val purchaseUpdates: SharedFlow<PurchaseUpdate> = _purchaseUpdates.asSharedFlow()

    @Volatile private var billingClient: BillingClient? = null

    // ── Listener wired into the BillingClient ────────────────────────────────

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when {
            billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null -> {
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            }
            billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED -> {
                _purchaseUpdates.tryEmit(PurchaseUpdate.Cancelled)
            }
            else -> {
                _purchaseUpdates.tryEmit(
                    PurchaseUpdate.Error("Billing error ${billingResult.responseCode}: ${billingResult.debugMessage}")
                )
            }
        }
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Connects to the Play Billing service.  Safe to call multiple times — reuses
     * an already-connected client.
     */
    fun ensureInit(context: Context) {
        if (billingClient?.isReady == true) return
        billingClient = BillingClient.newBuilder(context.applicationContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()
        connect()
    }

    /**
     * Queries Play for product details for [productId] then launches the billing
     * flow from [activity].  Emits to [purchaseUpdates] when the flow completes.
     */
    fun queryAndLaunch(activity: Activity, productId: String, obfuscatedAccountId: String? = null) {
        val client = billingClient
        if (client == null || !client.isReady) {
            _purchaseUpdates.tryEmit(PurchaseUpdate.Error("Billing not ready — try again"))
            return
        }

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                _purchaseUpdates.tryEmit(
                    PurchaseUpdate.Error("Product query failed ${billingResult.responseCode}: ${billingResult.debugMessage}")
                )
                return@queryProductDetailsAsync
            }
            val details = productDetailsList.firstOrNull()
            if (details == null) {
                _purchaseUpdates.tryEmit(PurchaseUpdate.Error("Product not found: $productId"))
                return@queryProductDetailsAsync
            }

            val productDetailsParams = listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)
                    .build()
            )
            val billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParams)
                .apply {
                    val normalized = obfuscatedAccountId?.trim().orEmpty()
                    if (normalized.isNotEmpty()) {
                        setObfuscatedAccountId(normalized)
                    }
                }
                .build()

            client.launchBillingFlow(activity, billingFlowParams)
            // Outcome delivered through purchasesUpdatedListener → purchaseUpdates
        }
    }

    /**
     * Acknowledges the purchase with Google Play (required within 3 days to avoid
     * automatic refund).  Should be called *after* the server has successfully
     * verified and granted the reward.
     */
    fun acknowledge(purchaseToken: String, onDone: (Boolean) -> Unit) {
        val client = billingClient ?: run { onDone(false); return }
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        client.acknowledgePurchase(params) { result ->
            onDone(result.responseCode == BillingClient.BillingResponseCode.OK)
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private fun connect() {
        billingClient?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                // Connection ready; nothing to emit — purchases come through the listener.
            }

            override fun onBillingServiceDisconnected() {
                // Retry on next queryAndLaunch call.
                billingClient = null
            }
        })
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val productId = purchase.products.firstOrNull() ?: return
        _purchaseUpdates.tryEmit(
            PurchaseUpdate.Success(
                productId = productId,
                purchaseToken = purchase.purchaseToken,
                orderId = purchase.orderId ?: purchase.purchaseToken  // orderId may be absent in sandboxes
            )
        )
    }
}
