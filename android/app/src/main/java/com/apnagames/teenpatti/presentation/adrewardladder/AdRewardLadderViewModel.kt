package com.apnagames.teenpatti.presentation.adrewardladder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.AD_LADDER_CONFIG
import com.apnagames.teenpatti.data.AdRewardApi
import com.apnagames.teenpatti.data.AdRewardLadderStore
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.WalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

class AdRewardLadderViewModel : ViewModel() {

    init {
        loadState()
    }

    private val _showPopup = MutableStateFlow(false)
    val showPopup: StateFlow<Boolean> = _showPopup.asStateFlow()

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<AdRewardLadderUiState> = _uiState.asStateFlow()

    var onAnalytics: ((String) -> Unit)? = null

    fun openPopup() {
        _showPopup.value = true
        loadState()
    }

    fun closePopup() {
        _showPopup.value = false
        clearLastRewardBanner()
    }

    private fun buildInitialState(): AdRewardLadderUiState {
        val ads = AdRewardLadderStore.getAdsWatchedToday()
        val claimed = AdRewardLadderStore.getClaimedMilestoneAds()
        val cap = AD_LADDER_CONFIG.dailyCap
        val baseReward = AD_LADDER_CONFIG.baseRewardChips

        val currentTargetAds = AD_LADDER_CONFIG.milestones
            .map { it.adsRequired }
            .filter { it > ads && it !in claimed }
            .minOrNull()

        val list = AD_LADDER_CONFIG.milestones.map { m ->
            val state = when {
                m.adsRequired in claimed || ads >= m.adsRequired -> MilestoneDisplayState.Claimed
                m.adsRequired == currentTargetAds -> MilestoneDisplayState.CurrentTarget
                else -> MilestoneDisplayState.Locked
            }
            MilestoneRowState(milestone = m, state = state)
        }

        return AdRewardLadderUiState(
            adsWatchedToday = ads,
            dailyCap = cap,
            milestones = list,
            canWatchMore = ads < cap,
            baseRewardChips = baseReward,
            effectiveRewardChips = baseReward, // temp (rush not loaded yet)
            totalPossibleDisplay = AD_LADDER_CONFIG.totalPossibleDisplay
        )
    }

    fun loadState() {
        viewModelScope.launch {
            val ads = AdRewardLadderStore.getAdsWatchedToday()
            val claimed = AdRewardLadderStore.getClaimedMilestoneAds()
            val rush = loadRushStatus()
            val cap = AD_LADDER_CONFIG.dailyCap
            val baseReward = AD_LADDER_CONFIG.baseRewardChips
            val rushMultiplier = rush?.multiplier?.takeIf { it > 0 } ?: 1.0
            val effectiveReward = if (rush?.active == true) {
                (baseReward.toDouble() * rushMultiplier).roundToLong().coerceAtLeast(0L)
            } else {
                baseReward
            }
            val currentTargetAds = AD_LADDER_CONFIG.milestones
                .map { it.adsRequired }
                .filter { it > ads && it !in claimed }
                .minOrNull()
            val list = AD_LADDER_CONFIG.milestones.map { m ->
                val state = when {
                    m.adsRequired in claimed || ads >= m.adsRequired -> MilestoneDisplayState.Claimed
                    m.adsRequired == currentTargetAds -> MilestoneDisplayState.CurrentTarget
                    else -> MilestoneDisplayState.Locked
                }
                MilestoneRowState(milestone = m, state = state)
            }
            val countdown = formatCountdown(AdRewardLadderStore.millisUntilReset())
            _uiState.update {
                it.copy(
                    adsWatchedToday = ads,
                    dailyCap = cap,
                    milestones = list,
                    resetCountdownText = countdown,
                    canWatchMore = ads < cap,
                    baseRewardChips = baseReward,
                    effectiveRewardChips = effectiveReward,
                    totalPossibleDisplay = AD_LADDER_CONFIG.totalPossibleDisplay,
                    rushEnabled = rush?.enabled == true,
                    rushActive = rush?.active == true,
                    rushTierName = rush?.tierName,
                    rushSlotId = rush?.slotId,
                    rushMultiplier = rushMultiplier,
                    rushNextChangeText = formatRushNextChange(rush?.nextChangeAt),
                    lastRewardChips = it.lastRewardChips
                )
            }
        }
    }

    /** Set after ad completed to show "You Won X Chips" banner; cleared on close. */
    fun setLastRewardChips(amount: Long) {
        _uiState.update { it.copy(lastRewardChips = amount) }
    }

    fun clearLastRewardBanner() {
        _uiState.update { it.copy(lastRewardChips = null) }
    }

    private fun formatCountdown(millis: Long): String {
        val totalSec = (millis / 1000).toInt()
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        return "%02dh %02dm".format(hours, minutes)
    }

    /** Call when user taps "Watch Ad". Stub: simulates ad completion after delay. Replace with real ad SDK. */
    fun onWatchAdClicked() {
        if (!_uiState.value.canWatchMore) return
        onAnalytics?.invoke("ad_watch_started")
        viewModelScope.launch {
            // TODO: Show rewarded ad; call onAdCompleted() from ad callback
            delay(500)
            onAdCompleted()
        }
    }

    /** Call when rewarded ad completed (or from stub). */
    fun onAdCompleted() {
        viewModelScope.launch {
            val previousClaimed = AdRewardLadderStore.getClaimedMilestoneAds()
            val previousCount = AdRewardLadderStore.getAdsWatchedToday()
            val newCount = AdRewardLadderStore.recordAdWatched()
            if (newCount == previousCount) return@launch
            onAnalytics?.invoke("ad_watch_completed")
            InAppMessageEventTracker.onRewardedVideoCompleted()
            val base = _uiState.value.effectiveRewardChips
            GameRepository.addChipsForYou(base)
            val bonus = AdRewardLadderStore.getJustReachedMilestoneBonus(newCount, previousClaimed)
            if (bonus > 0) {
                GameRepository.addChipsForYou(bonus)
                onAnalytics?.invoke("milestone_unlocked")
                onAnalytics?.invoke("milestone_claimed")
            }
            if (newCount >= AD_LADDER_CONFIG.dailyCap) {
                onAnalytics?.invoke("daily_ladder_completed")
            }
            WalletRepository.requestRefresh()
            loadState()
            setLastRewardChips(base + bonus)
        }
    }

    private suspend fun loadRushStatus(): AdRewardApi.RushStatusResult? =
        withContext(Dispatchers.IO) {
            runCatching { AdRewardApi.getRushStatus() }.getOrNull()
        }

    private fun formatRushNextChange(nextChangeAt: String?): String {
        val raw = nextChangeAt?.trim().orEmpty()
        if (raw.isBlank()) return ""
        // Example: 2026-03-08T18:30:00Z -> 18:30 UTC
        return if (raw.length >= 16 && raw[10] == 'T') {
            "Next slot change: ${raw.substring(11, 16)} UTC"
        } else {
            "Next slot change: $raw"
        }
    }
}
