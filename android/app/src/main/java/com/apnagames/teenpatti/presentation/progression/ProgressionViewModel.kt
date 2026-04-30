package com.apnagames.teenpatti.presentation.progression

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.ProgressionApi
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages the player's progression state (level + XP) for the HomeHub screen.
 *
 * Fetches data from the server on init and can be refreshed after game events.
 * Silently no-ops when the player is unauthenticated or the server is unreachable;
 * the default [ProgressionUiState] (Level 1, 0 XP) is shown in those cases.
 */
class ProgressionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressionUiState())
    val uiState: StateFlow<ProgressionUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /** Fetches fresh progression from the server. Safe to call at any time. */
    fun refresh() {
        viewModelScope.launch {
            if (!AuthManager.isAuthenticated) return@launch
            try {
                val previousLevel = _uiState.value.level
                val result = withContext(Dispatchers.IO) { ProgressionApi.fetchProgression() }
                _uiState.update {
                    it.copy(
                        level                  = result.level,
                        currentLevelXP         = result.currentLevelXP,
                        totalXP                = result.totalXP,
                        nextLevelXPRequired    = result.nextLevelXPRequired,
                        xpRemainingToNextLevel = result.xpRemainingToNextLevel,
                        progressPercent        = result.progressPercent
                    )
                }
                if (result.level > previousLevel) {
                    InAppMessageEventTracker.onLevelUp()
                }
            } catch (_: Exception) {
                // Server unreachable — keep showing previous / default state
            }
        }
    }
}
