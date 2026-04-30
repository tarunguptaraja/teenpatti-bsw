package com.apnagames.teenpatti.presentation.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.LeaderboardApi
import com.apnagames.teenpatti.data.LeaderboardStore
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LeaderboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LeaderboardUiState())
    val uiState: StateFlow<LeaderboardUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        loadState()
        startCountdown()
    }

    /**
     * Loads leaderboard data.
     *
     * Strategy:
     *  1. If authenticated → try the real server API (GET /v1/leaderboard/current).
     *  2. On any network / auth error → fall back to local mock from [LeaderboardStore].
     */
    fun loadState() {
        viewModelScope.launch {
            if (AuthManager.isAuthenticated) {
                try {
                    val result = withContext(Dispatchers.IO) { LeaderboardApi.fetchCurrentWeek() }
                    val lastWeek = runCatching {
                        withContext(Dispatchers.IO) { LeaderboardApi.fetchLastWeek() }
                    }.getOrNull()
                    val prizes = runCatching {
                        withContext(Dispatchers.IO) { LeaderboardApi.fetchPrizes() }
                    }.getOrNull() ?: emptyMap()
                    _uiState.update {
                        it.copy(
                            entries = result.entries,
                            lastWeekEntries = lastWeek?.entries ?: emptyList(),
                            lastWeekEpoch = lastWeek?.weekEpoch ?: 0L,
                            yourRank = result.yourRank,
                            yourChips = result.yourChipsWon,
                            countdownMillis = result.countdownMillis,
                            prizes = prizes
                        )
                    }
                    return@launch
                } catch (_: Exception) {
                    // Fall through to local mock (server may be unreachable in offline mode).
                }
            }

            // Local mock fallback — used when offline or not yet authenticated.
            val entries = LeaderboardStore.getTop40WithYou()
            val yourRank = LeaderboardStore.getYourRank()
            val yourChips = LeaderboardStore.getWeeklyChipsForYou()
            val countdown = LeaderboardStore.getMillisUntilReset()
            _uiState.update {
                it.copy(
                    entries = entries,
                    lastWeekEntries = emptyList(),
                    lastWeekEpoch = 0L,
                    yourRank = yourRank,
                    yourChips = yourChips,
                    countdownMillis = countdown
                )
            }
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                delay(60_000)
                // Use local store for live countdown ticks; full refresh happens via loadState().
                _uiState.update { it.copy(countdownMillis = LeaderboardStore.getMillisUntilReset()) }
            }
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }
}
