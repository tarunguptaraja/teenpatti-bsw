package com.apnagames.teenpatti.ui.streak

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.PersonaApi
import com.apnagames.teenpatti.data.StreakApi
import com.apnagames.teenpatti.data.WalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StreakViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(StreakUiState())
    val uiState: StateFlow<StreakUiState> = _uiState.asStateFlow()

    init {
        loadState()
    }

    /** Fetches streak state from the server (or silently stays loading on error). */
    fun loadState() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = StreakApi.fetchState()
            if (result == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val items = result.milestones.map { m ->
                MilestoneUiItem(
                    dayNo       = m.dayNo,
                    rewardChips = m.rewardChips,
                    label       = m.label,
                    tier        = MilestoneTier.from(m.tier),
                    status      = MilestoneStatus.from(m.status)
                )
            }
            // Fetch persona multiplier in parallel (fail-open: defaults to 1.0 on error).
            val personaMultiplier = runCatching {
                PersonaApi.fetchState()?.currentConfig?.streakMultiplier ?: 1.0
            }.getOrDefault(1.0)
            _uiState.update {
                it.copy(
                    isLoading                = false,
                    currentStreakDay         = result.currentStreakDay,
                    milestones               = items,
                    nextMilestoneDayNo       = result.nextMilestoneDayNo,
                    daysUntilNextMilestone   = result.daysUntilNextMilestone,
                    hasClaimable             = result.hasClaimable,
                    personaRewardMultiplier  = personaMultiplier
                )
            }
        }
    }

    /**
     * Claims the milestone reward for [dayNo].
     * Shows a success overlay on completion and refreshes the wallet balance.
     */
    fun claimMilestone(dayNo: Int, tier: MilestoneTier) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = StreakApi.claimMilestone(dayNo)
            if (result == null) {
                _uiState.update { it.copy(errorMessage = "Claim failed. Please try again.") }
                return@launch
            }
            // Mark this milestone as claimed in the local list immediately (optimistic update).
            _uiState.update { state ->
                state.copy(
                    milestones = state.milestones.map { m ->
                        if (m.dayNo == dayNo) m.copy(status = MilestoneStatus.CLAIMED) else m
                    },
                    hasClaimable = state.milestones.any { m ->
                        m.dayNo != dayNo && m.status == MilestoneStatus.CLAIMABLE
                    },
                    claimSuccess = ClaimSuccessData(
                        dayNo             = dayNo,
                        chipsAwarded      = result.chipsAwarded,
                        tier              = tier,
                        personaMultiplier = state.personaRewardMultiplier
                    )
                )
            }
            // Sync the wallet balance so the top bar updates.
            WalletRepository.requestRefresh()
        }
    }

    /** Dismisses the claim-success overlay. */
    fun clearClaimSuccess() {
        _uiState.update { it.copy(claimSuccess = null) }
    }

    /** Clears a transient error message after it has been displayed. */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
