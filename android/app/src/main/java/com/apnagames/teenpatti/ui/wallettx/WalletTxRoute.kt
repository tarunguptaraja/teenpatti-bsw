package com.apnagames.teenpatti.ui.wallettx

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.wallettx.WalletTxViewModel

@Composable
fun WalletTxRoute(onBack: () -> Unit) {
    val vm: WalletTxViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()

    WalletTxScreen(
        state = state.value,
        onBack = onBack,
        onRefresh = vm::load,
        onLoadMore = vm::loadMore
    )
}
