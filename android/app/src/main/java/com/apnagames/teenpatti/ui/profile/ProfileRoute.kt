package com.apnagames.teenpatti.ui.profile

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.presentation.profile.ProfileUiAction
import com.apnagames.teenpatti.presentation.profile.ProfileViewModel
import com.apnagames.teenpatti.presentation.wallet.WalletViewModel

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    vm: ProfileViewModel = viewModel(),
    walletVm: WalletViewModel = viewModel()
) {
    val state = vm.uiState.collectAsStateWithLifecycle()
    val walletState by walletVm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.value.toastMessage) {
        val msg = state.value.toastMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        vm.onAction(ProfileUiAction.ConsumeToast)
    }

    ProfileScreen(
        state = state.value,
        walletState = walletState,
        onBack = onBack,
        onAction = { vm.onAction(it) }
    )
}