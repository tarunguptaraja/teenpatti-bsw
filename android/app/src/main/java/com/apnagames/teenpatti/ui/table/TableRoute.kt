package com.apnagames.teenpatti.ui.table

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.TableTierId
import com.apnagames.teenpatti.presentation.table.TableUiAction
import com.apnagames.teenpatti.presentation.table.TableViewModel
import com.apnagames.teenpatti.presentation.table.TableViewModelEvent
import com.apnagames.teenpatti.presentation.table.TableViewModelFactory
import kotlinx.coroutines.delay

@Composable
fun TableRoute(
    tierId: TableTierId,
    difficulty: BotDifficulty = BotDifficulty.EASY,
    autoJoin: Boolean = false,
    autoJoinVariation: String = "classic",
    privateTableId: String? = null,
    joinCode: String? = null,
    isHost: Boolean = false,
    onExit: () -> Unit,
    onSwitchTable: () -> Unit = onExit,
    onOpenShop: () -> Unit = {}
) {
    val context = LocalContext.current
    val vm: TableViewModel = viewModel(
        factory = TableViewModelFactory(tierId, difficulty, autoJoin, autoJoinVariation, privateTableId)
    )
    val state = vm.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState = state.value

    // If a joinCode was supplied externally (from the lobby), propagate it to state via
    // the mapper once the engine connects. The engine will also read it from the snapshot.
    // No extra action needed here — the engine populates GameState.joinCode from snapshot.

    LaunchedEffect(uiState.isSessionTakenOver, uiState.sessionTakenOverMessage) {
        if (!uiState.isSessionTakenOver) return@LaunchedEffect
        delay(900L)
        vm.exitAfterSessionTakeover(onExit)
    }

    // Collect one-shot VM events (e.g. ShareTableCode).
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is TableViewModelEvent.ShareCode -> {
                    val code = event.joinCode.ifBlank { uiState.joinCode }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Join my Teen Patti game! Code: $code — Download Apna Games app"
                        )
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share"))
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> vm.onAppBackground()
                Lifecycle.Event.ON_START -> vm.onAppForeground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    PortraitTableScreen(
        state = uiState,
        onOpenShop = onOpenShop,
        onAction = { action ->
            when (action) {
                is TableUiAction.ExitClicked ->
                    vm.requestExit(onExit)
                is TableUiAction.StandUpClicked ->
                    vm.requestStandUp()
                is TableUiAction.SwitchTableClicked ->
                    vm.requestExit(onSwitchTable)
                else ->
                    vm.onAction(action)
            }
        }
    )
}
