package com.apnagames.teenpatti.presentation.dailyreward

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.DAILY_REWARD_CONFIG
import com.apnagames.teenpatti.data.DailyRewardApi
import com.apnagames.teenpatti.data.DailyRewardStore
import com.apnagames.teenpatti.data.DayReward
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DailyRewardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DailyRewardUiState())
    val uiState: StateFlow<DailyRewardUiState> = _uiState.asStateFlow()

    /** Callback for analytics; set from outside if needed. */
    var onAnalytics: ((String) -> Unit)? = null

    /**
     * True when the current UI state was fetched from the server.
     * Determines which claim path (server vs local) is used.
     */
    private var usingServer = false

    init {
        loadState()
    }

    // ── Public API ─────────────────────────────────────────────────────────────

    fun loadState() {
        viewModelScope.launch {
            if (AuthManager.isAuthenticated) {
                try {
                    val result = withContext(Dispatchers.IO) { DailyRewardApi.fetchState() }
                    applyServerState(result)
                    usingServer = true
                    return@launch
                } catch (_: Exception) {
                    // Server unreachable — fall through to local store
                }
            }
            usingServer = false
            applyLocalState()
        }
    }

    /** User tapped Collect: show confirmation popup; reward is not credited yet. */
    fun onCollectClicked() {
        viewModelScope.launch {
            if (!_uiState.value.canClaimToday) return@launch

            val streakDay = _uiState.value.streakDay
            val dayIndex  = (streakDay - 1).coerceIn(0, _uiState.value.dayCards.lastIndex)
            val reward    = _uiState.value.dayCards.getOrNull(dayIndex)?.reward ?: return@launch

            // Respect server flag AND local "used today" guard
            val canOfferMultiplier = _uiState.value.videoDoubleEnabled &&
                    !DailyRewardStore.isMultiplierUsedToday()

            onAnalytics?.invoke("reward_collect_clicked")
            _uiState.update {
                it.copy(
                    rewardPopup = RewardPopupState(
                        day                = streakDay,
                        amount             = reward.amount,
                        phase              = RewardPopupPhase.Base,
                        canOfferMultiplier = canOfferMultiplier
                    )
                )
            }
            onAnalytics?.invoke("reward_confirmation_shown")
            if (canOfferMultiplier) onAnalytics?.invoke("reward_multiplier_offer_shown")
        }
    }

    /** Continue from base or multiplier-success popup: credit chips and close. */
    fun onPopupContinue() {
        viewModelScope.launch {
            val popup        = _uiState.value.rewardPopup ?: return@launch
            val videoDoubled = popup.phase == RewardPopupPhase.MultiplierSuccess

            if (usingServer) {
                try {
                    val result = withContext(Dispatchers.IO) {
                        DailyRewardApi.claim(videoDoubled = videoDoubled)
                    }
                    if (result != null) {
                        GameRepository.addChipsForYou(result.totalChips)
                        InAppMessageEventTracker.onDailyRewardClaimed()
                        if (videoDoubled) {
                            DailyRewardStore.setMultiplierUsedToday()
                            onAnalytics?.invoke("reward_multiplier_completed")
                        }
                        onAnalytics?.invoke("reward_popup_closed")
                        _uiState.update { it.copy(rewardPopup = null, claimSuccess = true) }
                        loadState()
                        return@launch
                    }
                } catch (_: Exception) {
                    // Fall through to local fallback
                }
            }

            // Offline / unauthenticated fallback — claim locally
            when (popup.phase) {
                RewardPopupPhase.Base -> {
                    if (!DailyRewardStore.claimToday()) return@launch
                    GameRepository.addChipsForYou(popup.amount)
                }
                RewardPopupPhase.MultiplierSuccess -> {
                    if (!DailyRewardStore.claimToday()) return@launch
                    GameRepository.addChipsForYou(popup.doubledAmount)
                    DailyRewardStore.setMultiplierUsedToday()
                    onAnalytics?.invoke("reward_multiplier_completed")
                }
            }
            InAppMessageEventTracker.onDailyRewardClaimed()
            onAnalytics?.invoke("reward_popup_closed")
            _uiState.update { it.copy(rewardPopup = null, claimSuccess = true) }
            loadState()
        }
    }

    /** No Thanks from the multiplier offer: credit base amount and close. */
    fun onPopupNoThanks() {
        viewModelScope.launch {
            val popup = _uiState.value.rewardPopup ?: return@launch
            if (popup.phase != RewardPopupPhase.Base || !popup.canOfferMultiplier) return@launch

            if (usingServer) {
                try {
                    val result = withContext(Dispatchers.IO) {
                        DailyRewardApi.claim(videoDoubled = false)
                    }
                    if (result != null) {
                        GameRepository.addChipsForYou(result.totalChips)
                        InAppMessageEventTracker.onDailyRewardClaimed()
                        onAnalytics?.invoke("reward_popup_closed")
                        _uiState.update { it.copy(rewardPopup = null, claimSuccess = true) }
                        loadState()
                        return@launch
                    }
                } catch (_: Exception) {
                    // Fall through to local fallback
                }
            }

            if (!DailyRewardStore.claimToday()) return@launch
            GameRepository.addChipsForYou(popup.amount)
            InAppMessageEventTracker.onDailyRewardClaimed()
            onAnalytics?.invoke("reward_popup_closed")
            _uiState.update { it.copy(rewardPopup = null, claimSuccess = true) }
            loadState()
        }
    }

    /** User chose Watch video for 2X; call after rewarded ad completes. */
    fun onMultiplierVideoCompleted() {
        onAnalytics?.invoke("reward_multiplier_accepted")
        _uiState.update { state ->
            state.rewardPopup?.let { popup ->
                state.copy(rewardPopup = popup.copy(phase = RewardPopupPhase.MultiplierSuccess))
            } ?: state
        }
    }

    /** Legacy alias — kept for callers using the old API. Prefer [onCollectClicked]. */
    fun claimReward() = onCollectClicked()

    fun clearClaimSuccess() {
        _uiState.update { it.copy(claimSuccess = false) }
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    /**
     * Applies a server [StateResult] to the UI state.
     * [totalChips] (after level multiplier) is used as the displayed reward amount,
     * so existing UI composables render the correct player-scaled value automatically.
     */
    private fun applyServerState(result: DailyRewardApi.StateResult) {
        val streakDay = result.streakDay
        val cards = result.days.map { serverDay ->
            val status = when {
                result.alreadyClaimedToday -> {
                    if (serverDay.day <= streakDay) DayCardStatus.CLAIMED else DayCardStatus.LOCKED
                }
                result.canClaimToday -> {
                    when {
                        serverDay.day < streakDay  -> DayCardStatus.CLAIMED
                        serverDay.day == streakDay -> DayCardStatus.ACTIVE
                        else                       -> DayCardStatus.LOCKED
                    }
                }
                else -> {
                    if (serverDay.day <= streakDay) DayCardStatus.CLAIMED else DayCardStatus.LOCKED
                }
            }
            DayCardState(
                day    = serverDay.day,
                reward = DayReward(day = serverDay.day, amount = serverDay.totalChips, isChest = serverDay.isChest),
                state  = status
            )
        }
        val activeIndex = cards.indexOfFirst { it.state == DayCardStatus.ACTIVE }.takeIf { it >= 0 } ?: 0
        _uiState.update {
            it.copy(
                streakDay           = streakDay,
                canClaimToday       = result.canClaimToday,
                alreadyClaimedToday = result.alreadyClaimedToday,
                dayCards            = cards,
                activeDayIndex      = activeIndex,
                claimSuccess        = false,
                tierLabel           = result.tierLabel,
                playerLevel         = result.playerLevel,
                videoDoubleEnabled  = result.videoDoubleEnabled
            )
        }
    }

    /** Reads streak and rewards from the local [DailyRewardStore] (offline path). */
    private fun applyLocalState() {
        val streakState = DailyRewardStore.getStreakState()
        val cards = DAILY_REWARD_CONFIG.mapIndexed { index, reward ->
            val day = index + 1
            val status = when {
                streakState.alreadyClaimedToday -> {
                    if (day <= streakState.currentStreakDay) DayCardStatus.CLAIMED else DayCardStatus.LOCKED
                }
                streakState.canClaimToday -> {
                    when {
                        day < streakState.currentStreakDay  -> DayCardStatus.CLAIMED
                        day == streakState.currentStreakDay -> DayCardStatus.ACTIVE
                        else                               -> DayCardStatus.LOCKED
                    }
                }
                else -> {
                    if (day <= streakState.currentStreakDay) DayCardStatus.CLAIMED else DayCardStatus.LOCKED
                }
            }
            DayCardState(day = day, reward = reward, state = status)
        }
        val activeIndex = cards.indexOfFirst { it.state == DayCardStatus.ACTIVE }.takeIf { it >= 0 } ?: 0
        _uiState.update {
            it.copy(
                streakDay           = streakState.currentStreakDay,
                canClaimToday       = streakState.canClaimToday,
                alreadyClaimedToday = streakState.alreadyClaimedToday,
                dayCards            = cards,
                activeDayIndex      = activeIndex,
                claimSuccess        = false
            )
        }
    }
}
