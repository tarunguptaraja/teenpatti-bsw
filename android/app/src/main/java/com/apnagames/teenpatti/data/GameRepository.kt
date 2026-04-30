package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.domain.model.MatchRecord
import com.apnagames.teenpatti.domain.model.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Singleton repository that persists chip balances and match history across
 * table sessions (lives for the app process lifetime).
 *
 * Chips are keyed by player name (stable across sessions):
 *   "You", "Ravi", "Ayesha", "Vikram", "Sana"
 *
 * 0L means "never played / use welcome chips".
 */
object GameRepository {

    private const val MAX_HISTORY = 6
    private const val RESET_CHIPS = 100_000_000L

    /**
     * Background scope for fire-and-forget server calls.
     * SupervisorJob ensures one failed coroutine doesn't cancel the rest.
     */
    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // ── Chips ──────────────────────────────────────────────────────────────────

    private val _chipsFlow = MutableStateFlow<Map<String, Long>>(emptyMap())
    val chipsFlow: StateFlow<Map<String, Long>> = _chipsFlow.asStateFlow()

    /** Returns stored chips for [name], or 0L if none stored yet. */
    fun chipsFor(name: String): Long = _chipsFlow.value[name] ?: 0L

    /** Called by TableViewModel.onCleared() — persists all players' final chips. */
    fun saveChips(players: List<PlayerState>) {
        val updated = _chipsFlow.value.toMutableMap()
        for (p in players) {
            updated[p.name] = p.chips
        }
        _chipsFlow.value = updated
    }

    /** Long-press reset — sets one player's chips to 100 million. */
    fun resetChips(playerName: String) {
        val updated = _chipsFlow.value.toMutableMap()
        updated[playerName] = RESET_CHIPS
        _chipsFlow.value = updated
    }

    /** Add [amount] chips for the human player (e.g. daily reward). Uses "You" as key. */
    fun addChipsForYou(amount: Long) {
        val key = "You"
        val current = _chipsFlow.value[key] ?: 0L
        val updated = _chipsFlow.value.toMutableMap()
        updated[key] = (current + amount).coerceAtLeast(0L)
        _chipsFlow.value = updated
    }

    // ── Match history ──────────────────────────────────────────────────────────

    private val _historyFlow = MutableStateFlow<List<MatchRecord>>(emptyList())
    val historyFlow: StateFlow<List<MatchRecord>> = _historyFlow.asStateFlow()

    /**
     * Prepends [record] to match history and caps at [MAX_HISTORY] entries.
     *
     * Side-effects (all best-effort):
     *  • Updates local DailyChallengesStore / LeaderboardStore for offline mode.
     *  • Fires "game_played" (every match) and "game_won" (human wins only) to:
     *    - MissionsApi  — server-side daily challenge progress
     *    - ProgressionApi — server-side XP / level progression
     */
    fun addMatch(record: MatchRecord) {
        val updated = ArrayDeque<MatchRecord>(_historyFlow.value)
        updated.addFirst(record)
        while (updated.size > MAX_HISTORY) updated.removeLast()
        _historyFlow.value = updated.toList()

        val winnerName = record.players.getOrNull(record.winnerIndex)?.name
        val youWon = winnerName == "You"
        if (youWon) {
            // Keep local store in sync for offline / fallback paths.
            DailyChallengesStore.recordWin()
            LeaderboardStore.recordWeeklyWin("You", record.winnerAmount)
        }

        // A stable match ID ensures idempotent XP grant if the call is retried.
        val matchId = UUID.randomUUID().toString()

        // Report game events to both mission and progression servers (fire-and-forget).
        ioScope.launch {
            try {
                MissionsApi.recordEvent("game_played")
                ProgressionApi.recordEvent("game_played", matchId)
                if (youWon) {
                    MissionsApi.recordEvent("game_won")
                    ProgressionApi.recordEvent("game_won", "$matchId-won")
                }
            } catch (_: Exception) {
                // Silently ignore — server state will sync on next session load.
            }
        }
    }
}
