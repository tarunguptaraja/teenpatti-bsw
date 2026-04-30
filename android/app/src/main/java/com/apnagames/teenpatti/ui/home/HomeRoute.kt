package com.apnagames.teenpatti.ui.home

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.model.TableTierId
import com.apnagames.teenpatti.presentation.home.HomeViewModel

@Composable
fun HomeRoute(
    onPlayTier: (TableTierId, BotDifficulty) -> Unit,
    onAutoMatch: (BotDifficulty) -> Unit = {},
    /** Called when the player taps a variation mode card — server picks the best room. */
    onAutoMatchVariation: (GameVariation, BotDifficulty) -> Unit = { _, _ -> },
    onLastResults: () -> Unit,
    onOpenShop: () -> Unit,
    onPrivateTable: () -> Unit = {}
) {
    val viewModel: HomeViewModel = viewModel()
    val state = viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        state = state.value,
        onPlayTier = onPlayTier,
        onAutoMatch = onAutoMatch,
        onAutoMatchVariation = onAutoMatchVariation,
        onLastResults = onLastResults,
        onOpenShop = onOpenShop,
        onPrivateTable = onPrivateTable,
        onSelectVariation = { viewModel.selectVariation(it) },
        onAction = { viewModel.onAction(it) }
    )
}
