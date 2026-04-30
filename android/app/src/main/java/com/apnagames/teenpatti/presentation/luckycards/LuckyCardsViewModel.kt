package com.apnagames.teenpatti.presentation.luckycards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.data.LuckyCardsStore
import com.apnagames.teenpatti.data.rewardForHandRank
import com.apnagames.teenpatti.domain.hand.HandRank
import com.apnagames.teenpatti.domain.hand.TeenPattiHandEvaluator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LuckyCardsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LuckyCardsUiState())
    val uiState: StateFlow<LuckyCardsUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    var onAnalytics: ((String) -> Unit)? = null

    init {
        loadState()
        startCountdown()
    }

    fun loadState() {
        viewModelScope.launch {
            onAnalytics?.invoke("lucky_cards_open")
            refreshFromStore()
        }
    }

    private fun refreshFromStore() {
        val cardsCount = LuckyCardsStore.getCardsCount()
        val revealed = LuckyCardsStore.getRevealedCards()
        val handRank = revealed?.let { TeenPattiHandEvaluator.evaluate(it) }
        val reward = handRank?.let { rewardForHandRank(it) } ?: 0L
        val claimed = LuckyCardsStore.isClaimed()
        val doubled = LuckyCardsStore.isDoubled()
        val countdown = LuckyCardsStore.getMillisUntilReset()
        _uiState.update {
            it.copy(
                cardsCount = cardsCount,
                revealedCards = revealed,
                handRank = handRank,
                rewardChips = reward,
                claimed = claimed,
                doubled = doubled,
                countdownMillis = countdown,
                showResultPopup = it.showResultPopup || (revealed != null && handRank != null && !claimed)
            )
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                _uiState.update { it.copy(countdownMillis = LuckyCardsStore.getMillisUntilReset()) }
                delay(60_000) // update every minute
            }
        }
    }

    fun reveal() {
        viewModelScope.launch {
            val rank = LuckyCardsStore.reveal() ?: return@launch
            onAnalytics?.invoke("lucky_cards_revealed")
            refreshFromStore()
            _uiState.update { it.copy(showResultPopup = true) }
        }
    }

    fun claimReward() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.claimed || state.handRank == null) return@launch
            var amount = state.rewardChips
            if (state.doubled) amount *= 2
            LuckyCardsStore.setClaimed()
            GameRepository.addChipsForYou(amount)
            onAnalytics?.invoke("lucky_reward_claimed")
            refreshFromStore()
            _uiState.update { it.copy(showResultPopup = false) }
        }
    }

    fun doubleViaAd() {
        viewModelScope.launch {
            if (_uiState.value.doubled || _uiState.value.claimed) return@launch
            // Caller (UI) will play ad and then call onAdCompleted()
            onAnalytics?.invoke("lucky_reward_doubled")
        }
    }

    fun onAdCompleted() {
        viewModelScope.launch {
            LuckyCardsStore.setDoubled()
            onAnalytics?.invoke("lucky_ad_completed")
            refreshFromStore()
        }
    }

    fun sendCardsToFriends() {
        onAnalytics?.invoke("lucky_card_sent")
        // In a full implementation this would open share or friend picker
    }

    fun togglePrizeBreakdown() {
        _uiState.update { it.copy(prizeBreakdownExpanded = !it.prizeBreakdownExpanded) }
    }

    fun dismissResultPopup() {
        _uiState.update { it.copy(showResultPopup = false) }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }
}
