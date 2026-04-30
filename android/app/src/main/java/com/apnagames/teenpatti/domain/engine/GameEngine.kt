package com.apnagames.teenpatti.domain.engine

import com.apnagames.teenpatti.domain.model.GameState
import kotlinx.coroutines.flow.StateFlow

interface GameEngine {
    val state: StateFlow<GameState>
    suspend fun dispatch(action: PlayerAction)
}
