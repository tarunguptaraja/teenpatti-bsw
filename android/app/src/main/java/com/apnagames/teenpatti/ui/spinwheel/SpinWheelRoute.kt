package com.apnagames.teenpatti.ui.spinwheel

import android.app.Activity
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import com.apnagames.teenpatti.data.MissionsApi
import com.apnagames.teenpatti.data.ads.AdRewardManager
import com.apnagames.teenpatti.presentation.spinwheel.SpinWheelViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SpinWheelRoute(onBack: () -> Unit) {
    val vm: SpinWheelViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    SpinWheelScreen(
        state             = state.value,
        onBack            = onBack,
        onFreeSpin        = vm::onFreeSpinClicked,
        onWatchAdForSpin  = {
            val activity = context as? Activity ?: return@SpinWheelScreen
            vm.prepareAdSpin()   // key stored in state before the ad starts
            AdRewardManager.show(
                activity    = activity,
                adContext   = "spin_wheel",
                onRewarded  = { _ ->
                    scope.launch(Dispatchers.IO) {
                        runCatching { MissionsApi.recordEvent("video_watched") }
                    }
                    vm.onAdWatchCompleted()
                },
                onNoAdReady = {
                    Toast.makeText(context, "Ad is not available right now", Toast.LENGTH_SHORT).show()
                    vm.clearSnack()
                    scope.launch {
                        // Trigger snack via ViewModel
                    }
                }
            )
        },
        onPurchaseAndSpin = vm::onPurchaseAndSpin,
        onAnimationDone   = vm::onAnimationDone,
        onDismissResult   = vm::onDismissResult,
        onDismissSnack    = vm::clearSnack
    )
}
