package com.apnagames.teenpatti.domain.rules

import com.apnagames.teenpatti.domain.model.GameState
import com.apnagames.teenpatti.domain.model.GamePhase
import com.apnagames.teenpatti.domain.model.PlayerState

object TeenPattiRules {

    fun canAct(state: GameState, playerIndex: Int): Boolean {
        val player = state.players.getOrNull(playerIndex) ?: return false
        if (state.phase != GamePhase.ROUND_BETTING) return false
        if (state.pendingSideShowFromIndex != null || state.pendingSideShowToIndex != null) return false
        return state.activePlayerIndex == playerIndex && !player.isPacked && !player.isEliminated
    }

    /**
     * The flat amount this player must pay to call (chaal) on their current turn.
     * In Teen Patti you pay the current bet every turn you stay in — it is NOT
     * "total to match minus what you already put in" (that would be 0 after paying boot).
     * So we use state.currentBet * multiplier only; never subtract player.currentBet.
     * Capped by pot limit headroom.
     */
    fun callAmount(state: GameState, player: PlayerState): Long {
        val multiplier = if (player.isSeen) state.config.seenMultiplier else 1
        val amount = state.currentBet * multiplier
        val capByPot = (state.config.potLimit - state.pot).coerceAtLeast(0)
        return minOf(amount, capByPot)
    }

    fun minRaise(state: GameState, player: PlayerState): Long {
        val base = callAmount(state, player)
        // Minimum raise is at least one boot (blind) above the call, never 0
        val min = maxOf(base * 2, state.config.blindBet)
        val capByPot = (state.config.potLimit - state.pot).coerceAtLeast(0)
        return min.coerceAtMost(state.config.maxBet).coerceAtMost(capByPot)
    }

    fun maxRaise(state: GameState, player: PlayerState): Long {
        val multiplier = if (player.isSeen) state.config.seenMultiplier else 1
        val capByPot = (state.config.potLimit - state.pot).coerceAtLeast(0)
        return minOf(state.config.maxBet * multiplier, capByPot)
    }

    fun canSee(player: PlayerState): Boolean {
        return !player.isSeen && !player.isPacked && !player.isEliminated
    }

    fun canShow(state: GameState, playerIndex: Int): Boolean {
        val activePlayers = state.players.count { !it.isPacked && !it.isEliminated }
        return activePlayers == 2 && canAct(state, playerIndex)
    }
}
