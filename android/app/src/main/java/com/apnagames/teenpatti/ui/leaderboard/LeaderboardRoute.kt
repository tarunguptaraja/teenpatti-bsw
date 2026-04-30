package com.apnagames.teenpatti.ui.leaderboard

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.leaderboard.LeaderboardViewModel

@Composable
fun LeaderboardRoute(
    onBack: () -> Unit, vm: LeaderboardViewModel = viewModel()
) {
    val state = vm.uiState.collectAsStateWithLifecycle()

    LeaderboardScreen(
        state = state.value, onBack = onBack
    )
}
