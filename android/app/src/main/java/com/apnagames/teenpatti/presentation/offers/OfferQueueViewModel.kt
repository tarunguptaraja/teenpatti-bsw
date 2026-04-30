package com.apnagames.teenpatti.presentation.offers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.OfferApi
import com.apnagames.teenpatti.data.OfferTriggerBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

/**
 * Manages the server-driven offer popup queue for the HomeHub.
 *
 * Flow:
 * 1. [loadOffers] is called once when the HomeHub enters composition.
 * 2. Server returns an ordered list of offers (filtered by player level,
 *    purchase history, cooldown, and admin config).
 * 3. [OfferQueueState.currentOffer] drives the visible popup.
 * 4. [dismissCurrent] pops the head; the next offer becomes current automatically.
 * 5. [onCtaClicked] pops the current offer and tells the UI to navigate to Shop.
 *
 * Offer loading is *best-effort*: a network failure simply leaves the queue empty
 * and the HomeHub continues normally without any popup.
 */
class OfferQueueViewModel : ViewModel() {

    private val _state = MutableStateFlow(OfferQueueState())
    val state: StateFlow<OfferQueueState> = _state.asStateFlow()
    private val queueMutex = Mutex()
    private val consumedOfferIds = linkedSetOf<String>()
    private val trackedShownIds = linkedSetOf<String>()
    private var lastRequestId = 0L
    private var countdownJob: Job? = null
    private var serverClockOffsetMs: Long = 0L

    init {
        collectTriggerEvents()
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Fetch offers from the server. Call once on HomeHub enter.
     * Safe to call multiple times (idempotent while loading).
     */
    fun loadOffers(trigger: String? = null, level: Int? = null) {
        viewModelScope.launch {
            val requestId = ++lastRequestId
            if (trigger == null) {
                _state.update { it.copy(isLoading = true) }
            }
            runCatching {
                withContext(Dispatchers.IO) { OfferApi.fetchOffers(trigger = trigger, level = level) }
            }.onSuccess { result ->
                if (requestId != lastRequestId) return@onSuccess
                result.serverTimeEpochMs?.let { serverNow ->
                    serverClockOffsetMs = serverNow - System.currentTimeMillis()
                }
                queueMutex.withLock {
                    val nowMs = nowServerMs()
                    val dedupIncoming = result.offers
                        .sortedByDescending { it.priority }
                        .distinctBy { it.id }
                        .filterNot { consumedOfferIds.contains(it.id) }
                        .filter { isOfferWindowActive(it, nowMs) }
                    val existing = _state.value.queue.filterNot { consumedOfferIds.contains(it.id) }
                        .filter { isOfferWindowActive(it, nowMs) }
                    val merged = if (trigger.isNullOrBlank()) {
                        dedupIncoming
                    } else {
                        (dedupIncoming + existing).distinctBy { it.id }
                    }
                    _state.update { it.copy(queue = merged, isLoading = false, countdownRemainingMs = null) }
                }
                refreshCountdownAndPrune()
                startCountdownTickerIfNeeded()
                trackCurrentOfferShown()
            }.onFailure {
                // Offers are non-critical; fail silently so HomeHub is unaffected
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * Dismiss the current popup and reveal the next offer (if any).
     * Call this when the player taps "Maybe Later" or the close button.
     */
    fun dismissCurrent() {
        val current = _state.value.currentOffer ?: return
        consumedOfferIds += current.id
        _state.update { it.copy(queue = it.queue.drop(1), countdownRemainingMs = null) }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { OfferApi.trackOffer(current.id, "dismissed", current.trigger) }
        }
        refreshCountdownAndPrune()
        startCountdownTickerIfNeeded()
        trackCurrentOfferShown()
    }

    /**
     * Called when the CTA button is tapped.
     * Dismisses the current popup so the caller can navigate to Shop.
     * Returns the [OfferApi.OfferItem.productId] of the dismissed offer so the
     * caller can optionally deep-link into the correct shop tab.
     */
    fun onCtaClicked(): String? {
        val current = _state.value.currentOffer
        val productId = current?.productId
        if (current != null) {
            consumedOfferIds += current.id
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { OfferApi.trackOffer(current.id, "cta", current.trigger) }
            }
            _state.update { it.copy(queue = it.queue.drop(1), countdownRemainingMs = null) }
            refreshCountdownAndPrune()
            startCountdownTickerIfNeeded()
            trackCurrentOfferShown()
        }
        return productId
    }

    /** Remove all offers from the queue (e.g. user explicitly closes all). */
    fun dismissAll() {
        _state.value.queue.forEach { consumedOfferIds += it.id }
        countdownJob?.cancel()
        countdownJob = null
        _state.update { it.copy(queue = emptyList(), countdownRemainingMs = null) }
    }

    fun onOfferDisplayed(offerId: String) {
        val current = _state.value.currentOffer ?: return
        if (current.id != offerId) return
        trackCurrentOfferShown()
    }

    private fun trackCurrentOfferShown() {
        val current = _state.value.currentOffer ?: return
        if (!trackedShownIds.add(current.id)) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { OfferApi.trackOffer(current.id, "shown", current.trigger) }
        }
    }

    private fun collectTriggerEvents() {
        viewModelScope.launch {
            OfferTriggerBus.events.collect { event ->
                loadOffers(trigger = event.trigger, level = event.level)
            }
        }
    }

    private fun startCountdownTickerIfNeeded() {
        countdownJob?.cancel()
        countdownJob = null
        if (_state.value.queue.isEmpty()) return
        if (_state.value.queue.none { !it.startAt.isNullOrBlank() || !it.endAt.isNullOrBlank() }) return
        countdownJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                refreshCountdownAndPrune()
                if (_state.value.queue.isEmpty()) break
                if (_state.value.queue.none { !it.startAt.isNullOrBlank() || !it.endAt.isNullOrBlank() }) break
                trackCurrentOfferShown()
            }
        }
    }

    private fun refreshCountdownAndPrune() {
        val nowMs = nowServerMs()
        val filtered = _state.value.queue.filterNot { consumedOfferIds.contains(it.id) }
            .filter { isOfferWindowActive(it, nowMs) }
        val current = filtered.firstOrNull()
        val remainingMs = current?.let { offerRemainingMs(it, nowMs) }
        _state.update { it.copy(queue = filtered, countdownRemainingMs = remainingMs) }
    }

    private fun isOfferWindowActive(offer: OfferApi.OfferItem, nowMs: Long): Boolean {
        val startMs = parseIsoToEpochMs(offer.startAt)
        if (startMs != null && nowMs < startMs) return false
        val endMs = parseIsoToEpochMs(offer.endAt)
        if (endMs != null && nowMs >= endMs) return false
        return true
    }

    private fun offerRemainingMs(offer: OfferApi.OfferItem, nowMs: Long): Long? {
        val endMs = parseIsoToEpochMs(offer.endAt) ?: return null
        return (endMs - nowMs).coerceAtLeast(0L)
    }

    private fun parseIsoToEpochMs(raw: String?): Long? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
    }

    private fun nowServerMs(): Long = System.currentTimeMillis() + serverClockOffsetMs

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }
}
