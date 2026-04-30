package com.apnagames.teenpatti.ui.streak

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun StreakRoute(onBack: () -> Unit) {
    val vm: StreakViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()

    StreakScreen(
        state            = state.value,
        onBack           = onBack,
        onClaimMilestone = { dayNo, tier -> vm.claimMilestone(dayNo, tier) },
        onClearSuccess   = vm::clearClaimSuccess,
        onRefresh        = vm::loadState
    )
}
