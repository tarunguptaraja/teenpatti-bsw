package com.apnagames.teenpatti.ui.persona

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.PersonaApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PersonaViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PersonaUiState())
    val uiState: StateFlow<PersonaUiState> = _uiState

    init {
        loadState()
    }

    fun loadState(forceRefresh: Boolean = false) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = PersonaApi.fetchState(forceRefresh)
            if (result == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Could not load persona info") }
                return@launch
            }
            val tier   = PersonaTier.from(result.current.personaType)
            val config = result.currentConfig?.let { c ->
                PersonaConfigUi(
                    tier                = PersonaTier.from(c.personaType),
                    levelMin            = c.levelMin,
                    levelMax            = c.levelMax,
                    rewardMultiplier    = c.rewardMultiplier,
                    welcomeMultiplier   = c.welcomeMultiplier,
                    streakMultiplier    = c.streakMultiplier,
                    piggyBankMultiplier = c.piggyBankMultiplier,
                    effectiveAt         = c.effectiveAt.take(10)
                )
            }
            val pending = result.pendingTransition?.let { tx ->
                PendingTransitionUi(
                    fromTier    = PersonaTier.from(tx.fromPersona),
                    toTier      = PersonaTier.from(tx.toPersona),
                    triggeredBy = tx.triggeredBy,
                    effectiveAt = tx.effectiveAt.take(10),
                    applyMode   = tx.applyMode
                )
            }
            _uiState.update {
                it.copy(
                    isLoading               = false,
                    currentTier             = tier,
                    assignedAt              = result.current.assignedAt.take(10),
                    levelAtAssignment       = result.current.levelAtAssignment,
                    playerLevel             = result.level,
                    config                  = config,
                    pendingTransition       = pending,
                    appliedTransitionCount  = result.appliedCount,
                    errorMessage            = null
                )
            }
        }
    }
}
