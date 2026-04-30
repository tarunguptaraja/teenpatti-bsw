package com.apnagames.teenpatti.ui.referral

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.referral.ReferralViewModel

@Composable
fun ReferralRoute(
    onBack: () -> Unit, vm: ReferralViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    ReferralScreen(
        state = state, onBack = onBack, onRefresh = vm::refresh
    )
}
