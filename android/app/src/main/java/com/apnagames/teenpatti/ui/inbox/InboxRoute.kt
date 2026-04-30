package com.apnagames.teenpatti.ui.inbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun InboxRoute(
    onBack: () -> Unit = {}, onNavigate: (String) -> Unit = {}, vm: InboxViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    InboxScreen(
        state = state,
        onBack = onBack,
        onMarkRead = vm::markRead,
        onMarkAllRead = vm::markAllRead,
        onNavigate = onNavigate
    )
}
