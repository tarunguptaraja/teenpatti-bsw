package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.engine.GameEngine
import com.apnagames.teenpatti.domain.engine.LocalGameEngine
import com.apnagames.teenpatti.domain.model.TableTierId

object EngineProvider {
    private val engines = mutableMapOf<String, GameEngine>()
    private const val PVP_ENABLED = true

    fun engineFor(
        tierId: TableTierId,
        difficulty: BotDifficulty = BotDifficulty.EASY,
        autoJoin: Boolean = false,
        autoJoinVariation: String = "classic"
    ): GameEngine {
        val mode = if (PVP_ENABLED) "pvp" else "offline"
        val autoTag = if (autoJoin) "_auto_$autoJoinVariation" else ""
        val key = "${mode}_${tierId}_${difficulty.name}_${PlayerIdentity.userId}_${BackendConfig.httpUrl()}$autoTag"
        return engines.getOrPut(key) {
            if (PVP_ENABLED) {
                OnlineGameEngine(
                    tierId = tierId,
                    userId = PlayerIdentity.userId,
                    autoJoin = autoJoin,
                    autoJoinVariation = autoJoinVariation
                )
            } else {
                LocalGameEngine(tierId, difficulty)
            }
        }
    }

    fun engineForPrivate(tableId: String): GameEngine {
        val key = "pvp_private_${tableId}_${PlayerIdentity.userId}"
        return engines.getOrPut(key) {
            OnlineGameEngine(
                tierId = TableTierId.BEGINNER,
                userId = PlayerIdentity.userId,
                privateTableId = tableId
            )
        }
    }

    fun clearCachedEngines() {
        engines.clear()
    }
}
