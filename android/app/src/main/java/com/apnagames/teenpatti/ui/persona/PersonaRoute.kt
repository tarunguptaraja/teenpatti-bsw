package com.apnagames.teenpatti.ui.persona

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PersonaRoute(onBack: () -> Unit) {
    val vm: PersonaViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()

    PersonaScreen(
        state     = state.value,
        onBack    = onBack,
        onRefresh = { vm.loadState(forceRefresh = true) }
    )
}
