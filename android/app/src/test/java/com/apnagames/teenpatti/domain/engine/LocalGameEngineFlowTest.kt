package com.apnagames.teenpatti.domain.engine

import com.apnagames.teenpatti.domain.model.GamePhase
import com.apnagames.teenpatti.domain.model.MatchTerminationReason
import com.apnagames.teenpatti.domain.model.TableTierId
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalGameEngineFlowTest {

    @Test
    fun round_after_round_reaches_betting_smoothly() = runBlocking {
        val engine = LocalGameEngine(TableTierId.BEGINNER)

        waitUntil(timeoutMs = 6_000) {
            val s = engine.state.value
            s.phase == GamePhase.ROUND_BETTING && s.roundNumber == 1
        }

        repeat(3) { index ->
            val expectedRound = index + 2
            engine.dispatch(PlayerAction.NewRound)

            assertEquals(GamePhase.ROUND_BOOT_COLLECTION, engine.state.value.phase)
            assertEquals(expectedRound, engine.state.value.roundNumber)

            waitUntil(timeoutMs = 6_000) {
                val s = engine.state.value
                s.phase == GamePhase.ROUND_BETTING && s.roundNumber == expectedRound
            }

            assertNull(engine.state.value.terminationReason)
            assertTrue(engine.state.value.players.size >= 2)
        }
    }

    @Test
    fun vip_table_terminates_when_human_cannot_post_boot() {
        val engine = LocalGameEngine(TableTierId.VIP)
        val s = engine.state.value

        assertEquals(GamePhase.MATCH_TERMINATED, s.phase)
        assertEquals(MatchTerminationReason.PLAYER_BANKRUPT, s.terminationReason)
    }

    private suspend fun waitUntil(timeoutMs: Long, predicate: () -> Boolean) {
        val startedAt = System.currentTimeMillis()
        while (!predicate()) {
            if (System.currentTimeMillis() - startedAt > timeoutMs) {
                throw AssertionError("Timed out after ${timeoutMs}ms")
            }
            delay(50)
        }
    }
}
