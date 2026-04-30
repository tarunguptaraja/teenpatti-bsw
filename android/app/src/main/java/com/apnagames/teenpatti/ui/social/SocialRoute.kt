package com.apnagames.teenpatti.ui.social

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.social.SocialViewModel

@Composable
fun SocialRoute(onBack: () -> Unit) {
    val vm: SocialViewModel = viewModel()
    val state = vm.uiState.collectAsStateWithLifecycle()

    SocialScreen(
        state               = state.value,
        onBack              = onBack,
        onSelectTab         = { vm.selectTab(it) },
        onSendFriendRequest = { vm.sendFriendRequest(it) },
        onAccept            = { vm.acceptFriendRequest(it) },
        onDecline           = { vm.declineFriendRequest(it) },
        onRemoveFriend      = { vm.removeFriend(it) },
        onDismissMessage    = { vm.clearActionMessage() }
    )
}
