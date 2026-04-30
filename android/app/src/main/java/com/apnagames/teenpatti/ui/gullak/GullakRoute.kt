package com.apnagames.teenpatti.ui.gullak

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.gullak.GullakViewModel

@Composable
fun GullakRoute(
    onBack: () -> Unit, vm: GullakViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    GullakScreen(
        state = state,
        onBack = onBack,
        onBreakTier = vm::breakTier,
        onRefresh = vm::loadState,
        onDismissBreakResult = vm::dismissBreakResult   // ← was missing
    )
}
