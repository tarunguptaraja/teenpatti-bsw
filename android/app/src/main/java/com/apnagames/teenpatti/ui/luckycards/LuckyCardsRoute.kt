package com.apnagames.teenpatti.ui.luckycards

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.luckycards.LuckyCardsViewModel

@Composable
fun LuckyCardsRoute(
    onBack: () -> Unit,
    /** Call with [onCompleted] to play a rewarded ad; invoke [onCompleted] when ad finishes. */
    onWatchAdForDouble: ((onCompleted: () -> Unit) -> Unit) = {}
) {
    val vm: LuckyCardsViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()

    LuckyCardsScreen(
        state = state.value,
        onBack = onBack,
        onReveal = vm::reveal,
        onClaim = vm::claimReward,
        onDoubleViaAd = {
            vm.doubleViaAd()
            onWatchAdForDouble { vm.onAdCompleted() }
        },
        onSendCards = vm::sendCardsToFriends,
        onTogglePrizeBreakdown = vm::togglePrizeBreakdown
    )
}
