package com.apnagames.teenpatti.presentation.home

import com.apnagames.teenpatti.domain.bot.BotDifficulty

sealed interface HomeUiAction {
    data object PlayOfflineClicked : HomeUiAction
    data class SetDifficulty(val difficulty: BotDifficulty) : HomeUiAction
    data class SetServerUrl(val url: String) : HomeUiAction
    data object TestServerConnection : HomeUiAction
    /** Triggered by long-press on a player avatar — resets their chips to 100 million. */
    data class ResetPlayerChips(val playerName: String) : HomeUiAction
    /** Switch the active online identity (PlayerA–PlayerJ). */
    data class SelectPlayer(val playerId: String) : HomeUiAction
    data class SetBackgroundTheme(val index: Int) : HomeUiAction
    data class SetTableTheme(val index: Int) : HomeUiAction
    data object DismissLastMatchResultDialog : HomeUiAction
    /** Re-fetch bet-room tiers from the server (e.g. after a successful connection test). */
    data object RefreshTiers : HomeUiAction
}
