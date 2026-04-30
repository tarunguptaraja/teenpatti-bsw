package com.apnagames.teenpatti.ui.missions

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.dailychallenges.DailyChallengesViewModel
import com.apnagames.teenpatti.presentation.dailychallenges.TaskCtaType

@Composable
fun MissionsRoute(
    onBack: () -> Unit,
    onPlayGame: () -> Unit = {},
    onWatchAd: () -> Unit = {},
    vm: DailyChallengesViewModel = viewModel()
) {
    val state = vm.uiState.collectAsStateWithLifecycle()

    MissionsScreen(
        state = state.value, onBack = onBack, onTaskCta = { task ->
            when {
                task.claimed -> {}
                task.canCollect -> vm.claimReward(task.id)
                task.ctaType == TaskCtaType.PLAY -> onPlayGame()
                task.ctaType == TaskCtaType.WATCH -> onWatchAd()
                else -> vm.claimReward(task.id)
            }
        })
}
