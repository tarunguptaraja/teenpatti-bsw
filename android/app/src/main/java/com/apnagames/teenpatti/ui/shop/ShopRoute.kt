package com.apnagames.teenpatti.ui.shop

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.data.billing.BillingManager
import com.apnagames.teenpatti.presentation.shop.ShopViewModel

@Composable
fun ShopRoute(
    onBack: () -> Unit, vm: ShopViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Connect Google Play Billing while the shop screen is alive.
    DisposableEffect(Unit) {
        BillingManager.ensureInit(context)
        onDispose { /* BillingClient lifetime is tied to the app process */ }
    }

    ShopScreen(
        state = state,
        onBack = onBack,
        onRetry = vm::refresh,
        onSelectTab = vm::selectTab,
        onBuyProduct = { productId ->
            val activity = context as? Activity ?: return@ShopScreen
            vm.startPurchase(activity, productId)
        },
        onDismissPurchaseState = vm::dismissPurchaseState
    )
}
