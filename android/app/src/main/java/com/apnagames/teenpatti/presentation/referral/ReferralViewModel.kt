package com.apnagames.teenpatti.presentation.referral

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.ReferralApi
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReferralViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ReferralUiState())
    val uiState: StateFlow<ReferralUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (!AuthManager.isAuthenticated) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Connect to server to use referral.",
                        code = "",
                        timeline = emptyList()
                    )
                }
                return@launch
            }

            _uiState.update { state ->
                state.copy(
                    isLoading = state.code.isBlank() && state.error == null, error = null
                )
            }
            runCatching {
                withContext(Dispatchers.IO) { ReferralApi.fetchStatus() }
            }.onSuccess { status ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = null,
                        isEnabled = status.isEnabled,
                        code = status.myReferralCode,
                        rewardPerFriendChips = status.rewardPerFriendChips,
                        stageSize = status.stageSize,
                        currentStage = status.currentStage,
                        currentStageProgress = status.currentStageProgress,
                        currentStageStart = status.currentStageStart,
                        currentStageEnd = status.currentStageEnd,
                        timeline = status.timeline.map { slot ->
                            ReferralTimelineSlotUi(
                                slotNumber = slot.slotNumber,
                                filled = slot.filled,
                                friendTag = slot.friendTag,
                                joinedAt = slot.joinedAt
                            )
                        })
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false, error = err.message ?: "Failed to load referral data."
                    )
                }
            }
        }
    }
}
