package com.apnagames.teenpatti.domain.rules

import com.apnagames.teenpatti.domain.model.GameState

object SideShowRules {

    fun canRequest(state: GameState, requesterIndex: Int): Boolean {
        val me = state.players.getOrNull(requesterIndex) ?: return false
        if (!TeenPattiRules.canAct(state, requesterIndex)) return false
        if (!me.isSeen) return false // side-show is seen-only (common rule)
        if (state.pendingSideShowFromIndex != null) return false // already pending

        val activeCount = state.players.count { !it.isPacked }
        val eligibleActiveCount = state.players.count { !it.isPacked && !it.isEliminated }
        if (activeCount < 3 || eligibleActiveCount < 3) return false // with 2 players, use Show

        val prev = prevActiveIndex(state, requesterIndex)
        return prev != null
    }

    fun targetIndex(state: GameState, requesterIndex: Int): Int? {
        return prevActiveIndex(state, requesterIndex)
    }

    fun canRespond(state: GameState, responderIndex: Int): Boolean {
        return state.pendingSideShowToIndex == responderIndex
    }

    private fun prevActiveIndex(state: GameState, from: Int): Int? {
        val n = state.players.size
        for (i in 1..n) {
            val idx = (from - i + n) % n
            if (!state.players[idx].isPacked && !state.players[idx].isEliminated) return idx
        }
        return null
    }
}
