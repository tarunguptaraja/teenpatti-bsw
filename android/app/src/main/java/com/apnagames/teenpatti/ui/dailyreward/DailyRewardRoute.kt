package com.apnagames.teenpatti.ui.dailyreward

import android.app.Activity
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.data.ads.AdRewardManager
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.presentation.dailyreward.DailyRewardViewModel

@Composable
fun DailyRewardRoute(
    onBack: () -> Unit
) {
    val vm: DailyRewardViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    DailyRewardScreen(
        state = state.value,
        onBack = onBack,
        onClaim = vm::onCollectClicked,
        onClearClaimSuccess = vm::clearClaimSuccess,
        onPopupContinue = vm::onPopupContinue,
        onPopupNoThanks = vm::onPopupNoThanks,
        onWatchVideoForDouble = {
            val activity = context as? Activity
            if (activity != null) {
                AdRewardManager.show(
                    activity  = activity,
                    adContext = "daily_reward",
                    onRewarded = { _ ->
                        // Ad fully watched — advance popup to MultiplierSuccess phase
                        // and refresh wallet so HomeHub balance is up-to-date.
                        vm.onMultiplierVideoCompleted()
                        WalletRepository.requestRefresh()
                    },
                    onNoAdReady = {
                        Toast.makeText(context, "Ad is not available right now", Toast.LENGTH_SHORT).show()
                        // No ad cached; grant the 2X as a fallback so the UX isn't broken.
                        vm.onMultiplierVideoCompleted()
                    }
                )
            } else {
                // Shouldn't happen; safe fallback.
                vm.onMultiplierVideoCompleted()
            }
        }
    )
}
