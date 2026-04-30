package com.apnagames.teenpatti.presentation.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.DealerCatalogApi
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.data.LocalTurnNotificationManager
import com.apnagames.teenpatti.data.OnlineGameEngine
import com.apnagames.teenpatti.data.PrivateTableApi
import com.apnagames.teenpatti.data.ReactionApi
import com.apnagames.teenpatti.data.QuickMessageApi
import com.apnagames.teenpatti.domain.engine.GameEngine
import com.apnagames.teenpatti.domain.engine.PlayerAction
import com.apnagames.teenpatti.domain.model.ConnectionStatus
import com.apnagames.teenpatti.domain.model.GamePhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class TableViewModel(
    private val engine: GameEngine,
    private val mapper: TableUiMapper
) : ViewModel() {

    private val _uiState = MutableStateFlow(TableUiState(isLoading = true))
    val uiState: StateFlow<TableUiState> = _uiState

    /** One-shot events that the UI layer (TableRoute) should handle. */
    private val _events = MutableSharedFlow<TableViewModelEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TableViewModelEvent> = _events.asSharedFlow()

    // ── Timer jobs ──────────────────────────────────────────────────────────
    private var moveTimerJob: Job? = null
    private var botCountdownJob: Job? = null
    private var serverTurnTimerKey: Pair<Int, Long>? = null
    private var countdownJob: Job? = null

    // ── Card-deal animation gate ─────────────────────────────────────────────
    /** Blocks action controls / timers until the card-fly animation finishes. */
    private var cardDealJob: Job? = null
    /** Last betting round whose deal-gate we started; prevents re-firing on each state update. */
    private var lastBettingRoundNumber: Int = -1
    private var exitInProgress: Boolean = false
    private var lifecycleDisconnected: Boolean = false
    private var appInBackground: Boolean = false
    private var lastTurnNotificationKey: String? = null

    companion object {
        /** Server turn timer visual update cadence. */
        private const val TURN_TIMER_TICK_MS = 250L
        /** Product-fixed turn window (client and server): always 12 seconds. */
        private const val FIXED_TURN_SECS = 12

        /**
         * Time to block timers/controls after BETTING starts on a fresh deal.
         * Timeline: 15 steps × 180 ms stagger (2 700 ms) + last DealCardFly duration
         * (durationAction+120 = 400 ms) = 3 100 ms; add 100 ms buffer → 3 200 ms.
         */
        private const val CARD_DEAL_DURATION_MS = 3_200L
    }

    init {
        viewModelScope.launch {
            engine.state.collect { gameState ->
                val mapped = mapper.map(gameState).copy(
                    countdownRemaining = _uiState.value.countdownRemaining,
                    activePlayerTimeRemaining = _uiState.value.activePlayerTimeRemaining
                )

                val isBetting = gameState.phase == GamePhase.ROUND_BETTING
                val hasPendingSideShow =
                    gameState.pendingSideShowFromIndex != null || gameState.pendingSideShowToIndex != null

                // ── New-round deal gate ──────────────────────────────────────
                // Fires exactly once per new betting round: blocks controls/timers
                // until the card-fly animation completes.
                val isNewBettingRound = isBetting && gameState.roundNumber != lastBettingRoundNumber
                if (isNewBettingRound) {
                    lastBettingRoundNumber = gameState.roundNumber
                    // Cancel any stale timers from the previous round.
                    cardDealJob?.cancel()
                    moveTimerJob?.cancel(); moveTimerJob = null
                    botCountdownJob?.cancel(); botCountdownJob = null

                    _uiState.value = mapped.copy(
                        isCardDealInProgress = true,
                        moveTimeRemaining = null,
                        activePlayerTimeRemaining = null
                    )
                    updateBackgroundTurnNotification(_uiState.value)

                    // After the animation finishes, lift the gate and kick off timers.
                    cardDealJob = viewModelScope.launch {
                        delay(CARD_DEAL_DURATION_MS)
                        if (!isActive) return@launch
                        _uiState.update { it.copy(isCardDealInProgress = false) }
                        // State may not re-emit at this exact moment; proactively start timers.
                        triggerTimerForCurrentTurn()
                    }
                    return@collect  // don't touch timers yet
                }

                // ── Normal (non-new-round) state updates ─────────────────────
                val isDealInProgress = _uiState.value.isCardDealInProgress

                val isAnyTurnBetting =
                    gameState.connectionStatus == ConnectionStatus.CONNECTED &&
                    isBetting &&
                        !isDealInProgress &&
                        !hasPendingSideShow &&
                        (gameState.activePlayerSeatIndex ?: gameState.activePlayerIndex) >= 0

                if (isAnyTurnBetting) {
                    _uiState.value = mapped.copy(isCardDealInProgress = false)
                    updateBackgroundTurnNotification(_uiState.value)
                    startOrRefreshServerTurnCountdown(gameState)
                } else {
                    // Not an actionable betting turn (DEALING / SHOWDOWN / SETTLEMENT).
                    moveTimerJob?.cancel(); moveTimerJob = null
                    botCountdownJob?.cancel(); botCountdownJob = null
                    serverTurnTimerKey = null
                    _uiState.value = mapped.copy(
                        isCardDealInProgress = isDealInProgress,   // preserve gate while deal runs
                        moveTimeRemaining = null,
                        activePlayerTimeRemaining = null
                    )
                    updateBackgroundTurnNotification(_uiState.value)
                }
            }
        }
    }

    /**
     * Called when the card-deal animation gate expires.  The game state may not re-emit
     * at that exact moment, so we read the engine directly and start the server-driven visual timer.
     */
    private fun triggerTimerForCurrentTurn() {
        val current = engine.state.value
        if (current.connectionStatus != ConnectionStatus.CONNECTED) return
        if (current.phase != GamePhase.ROUND_BETTING) return
        if (current.pendingSideShowFromIndex != null || current.pendingSideShowToIndex != null) return
        startOrRefreshServerTurnCountdown(current)
    }

    private fun startOrRefreshServerTurnCountdown(gameState: com.apnagames.teenpatti.domain.model.GameState) {
        val deadline = gameState.turnDeadlineEpochMs ?: run {
            moveTimerJob?.cancel(); moveTimerJob = null
            botCountdownJob?.cancel(); botCountdownJob = null
            serverTurnTimerKey = null
            _uiState.update { it.copy(moveTimeRemaining = null, activePlayerTimeRemaining = null) }
            return
        }
        val activeSeat = gameState.activePlayerSeatIndex ?: gameState.activePlayerIndex
        val key = activeSeat to deadline
        if (serverTurnTimerKey == key && (moveTimerJob?.isActive == true || botCountdownJob?.isActive == true)) {
            return
        }
        serverTurnTimerKey = key

        val totalSeconds = FIXED_TURN_SECS
        val isMyTurn =
            when (val mySeat = gameState.mySeatIndex) {
                null -> gameState.activePlayerIndex == 0 // transient fallback before seat data arrives
                else -> activeSeat == mySeat
            }

        moveTimerJob?.cancel(); moveTimerJob = null
        botCountdownJob?.cancel(); botCountdownJob = null

        val remainingNow = secondsRemaining(deadline)
        _uiState.update {
            it.copy(
                turnDeadlineEpochMs = deadline,
                turnTimeSeconds = totalSeconds,
                moveTimeRemaining = if (isMyTurn) remainingNow else null,
                activePlayerTimeRemaining = if (isMyTurn) null else remainingNow
            )
        }

        val job = viewModelScope.launch {
            while (isActive) {
                val remaining = secondsRemaining(deadline)
                _uiState.update {
                    it.copy(
                        moveTimeRemaining = if (isMyTurn) remaining else null,
                        activePlayerTimeRemaining = if (isMyTurn) null else remaining
                    )
                }
                if (remaining <= 0) break
                delay(TURN_TIMER_TICK_MS)
            }
        }
        if (isMyTurn) {
            moveTimerJob = job
        } else {
            botCountdownJob = job
        }
    }

    private fun secondsRemaining(deadlineEpochMs: Long): Int {
        val deltaMs = deadlineEpochMs - System.currentTimeMillis()
        if (deltaMs <= 0L) return 0
        return ((deltaMs + 999L) / 1000L).toInt()
    }

    override fun onCleared() {
        super.onCleared()
        moveTimerJob?.cancel();    moveTimerJob = null
        countdownJob?.cancel();    countdownJob = null
        botCountdownJob?.cancel(); botCountdownJob = null
        cardDealJob?.cancel();     cardDealJob = null
        LocalTurnNotificationManager.cancelMyTurn()
        // Persist chip balances so the home screen and next session see up-to-date values.
        GameRepository.saveChips(engine.state.value.players)
        // Lifecycle teardown should preserve resume metadata for Phase 6 reconnect bootstrap.
        if (engine is OnlineGameEngine) engine.disconnectForLifecycle()
    }

    fun onAppBackground() {
        if (exitInProgress) return
        appInBackground = true
        updateBackgroundTurnNotification(_uiState.value)
        if (engine is OnlineGameEngine) {
            engine.disconnectForLifecycle()
            lifecycleDisconnected = true
        }
    }

    fun onAppForeground() {
        if (exitInProgress) return
        appInBackground = false
        lastTurnNotificationKey = null
        LocalTurnNotificationManager.cancelMyTurn()
        if (!lifecycleDisconnected) return
        lifecycleDisconnected = false
        if (engine is OnlineGameEngine) {
            engine.reconnectForLifecycle()
        }
    }

    fun onAction(action: TableUiAction) {
        when (action) {
            TableUiAction.ExitClicked -> {
                requestExit()
            }

            TableUiAction.PackClicked -> dispatchIfAllowed(action) { PlayerAction.Pack }
            TableUiAction.CallClicked -> dispatchIfAllowed(action) { PlayerAction.Call }
            is TableUiAction.RaiseClicked -> dispatchIfAllowed(action) { PlayerAction.Raise(action.amount) }
            TableUiAction.ShowClicked -> dispatchIfAllowed(action) { PlayerAction.Show }
            TableUiAction.SeeClicked -> dispatchIfAllowed(action) { PlayerAction.SeeCards }
            TableUiAction.NewRoundClicked -> dispatch(PlayerAction.NewRound)
            TableUiAction.StartNewRoundCountdown -> startNewRoundCountdown()
            TableUiAction.CancelCountdown -> cancelCountdown()
            is TableUiAction.ReplaySeedClicked -> dispatchIfAllowed(action) { PlayerAction.ReplaySeed(action.seed) }
            TableUiAction.SideShowClicked -> dispatchIfAllowed(action) { PlayerAction.SideShowRequest }
            TableUiAction.SideShowAcceptClicked -> dispatchIfAllowed(action) { PlayerAction.SideShowAccept }
            TableUiAction.SideShowRejectClicked -> dispatchIfAllowed(action) { PlayerAction.SideShowReject }
            is TableUiAction.SendGiftClicked -> dispatchIfAllowed(action) {
                PlayerAction.SendGift(
                    giftId = action.giftId,
                    targetSeat = action.targetSeat,
                    targetAll = action.targetAll,
                    chipCost = action.chipCost,
                    displayName = action.displayName,
                    animationKey = action.animationKey
                )
            }
            is TableUiAction.SendEmojiClicked -> {
                viewModelScope.launch {
                    _uiState.update { state ->
                        state.copy(players = state.players.map { player ->
                            if (player.isMe) {
                                player.copy(activeEmojiText = action.emojiOrText, isEmoji = action.isEmoji)
                            } else {
                                player
                            }
                        })
                    }
                    delay(3000) // Show for 3 seconds
                    _uiState.update { state ->
                        state.copy(players = state.players.map { player ->
                            if (player.isMe) {
                                player.copy(activeEmojiText = null)
                            } else {
                                player
                            }
                        })
                    }
                }
            }
            TableUiAction.RetryConnectionClicked -> retryConnection()
            // SwitchTableClicked is intercepted in TableRoute before reaching onAction.
            TableUiAction.StandUpClicked -> requestStandUp()
            TableUiAction.SwitchTableClicked -> Unit
            TableUiAction.StandUpNextRoundClicked -> requestStandUpNextRound()
            // Private table actions
            TableUiAction.ShareTableCode -> shareTableCode()
            is TableUiAction.SeatInviteTapped -> seatInviteTapped(action.seatIndex)
            TableUiAction.StartPrivateGame -> startPrivateGame()
            // Table social actions
            is TableUiAction.SendReaction -> sendReaction(action.reactionId)
            is TableUiAction.SendQuickMessage -> sendQuickMessage(action.messageId)
            // Dealer actions
            is TableUiAction.SendDealerTip -> sendDealerTip(action.dealerId, action.chipCost)
            is TableUiAction.SwitchDealer -> switchDealer(action.dealerId)
        }
    }

    fun requestExit(onComplete: (() -> Unit)? = null) {
        if (exitInProgress) return
        exitInProgress = true
        viewModelScope.launch {
            try {
                if (engine is OnlineGameEngine) {
                    // Leave should complete quickly; timeout keeps UX responsive on bad networks.
                    withTimeoutOrNull(3_500L) {
                        engine.leaveAndClose()
                    } ?: engine.close()
                }
            } finally {
                exitInProgress = false
                onComplete?.invoke()
            }
        }
    }

    /**
     * Stand Up (immediate): pack + free seat, stay on screen as spectator.
     */
    fun requestStandUp() {
        if (exitInProgress) return
        exitInProgress = true
        viewModelScope.launch {
            try {
                if (engine is OnlineGameEngine) {
                    withTimeoutOrNull(3_500L) {
                        engine.standUpAndWatch()
                    }
                }
            } finally {
                exitInProgress = false
            }
        }
    }

    /** Stand Up Next Round: mark server seat, player finishes hand then auto-leaves. */
    private fun requestStandUpNextRound() {
        if (exitInProgress) return
        viewModelScope.launch {
            (engine as? OnlineGameEngine)?.markStandUpNextRound()
        }
    }

    fun exitAfterSessionTakeover(onComplete: (() -> Unit)? = null) {
        if (exitInProgress) return
        exitInProgress = true
        viewModelScope.launch {
            try {
                if (engine is OnlineGameEngine) {
                    withTimeoutOrNull(1_000L) {
                        engine.closeAfterSessionTakeover()
                    } ?: engine.disconnectForLifecycle()
                }
            } finally {
                exitInProgress = false
                onComplete?.invoke()
            }
        }
    }

    private fun dispatch(a: PlayerAction) {
        LocalTurnNotificationManager.cancelMyTurn()
        viewModelScope.launch { engine.dispatch(a) }
    }

    private inline fun dispatchIfAllowed(action: TableUiAction, actionFactory: () -> PlayerAction) {
        val state = _uiState.value
        if (!isActionAllowed(action, state)) return
        dispatch(actionFactory())
    }

    private fun isActionAllowed(action: TableUiAction, state: TableUiState): Boolean {
        if (!state.isConnectionLive) return false
        return when (action) {
            TableUiAction.PackClicked -> state.canPack
            TableUiAction.CallClicked -> state.canCall
            is TableUiAction.RaiseClicked -> state.canRaise
            TableUiAction.ShowClicked -> state.canShow && state.showShowAction
            TableUiAction.SeeClicked -> state.canSee
            TableUiAction.SideShowClicked -> state.canSideShowRequest && state.showSideShowAction
            TableUiAction.SideShowAcceptClicked -> state.canSideShowAccept && state.isSideShowIncoming
            TableUiAction.SideShowRejectClicked -> state.canSideShowReject && state.isSideShowIncoming
            is TableUiAction.SendGiftClicked -> state.isConnectionLive && !state.isSessionTakenOver
            is TableUiAction.SendReaction -> state.isConnectionLive && !state.isSessionTakenOver
            is TableUiAction.SendQuickMessage -> state.isConnectionLive && !state.isSessionTakenOver
            is TableUiAction.SendDealerTip -> state.isConnectionLive && !state.isSessionTakenOver
            is TableUiAction.SwitchDealer -> state.isConnectionLive && !state.isSessionTakenOver
            is TableUiAction.ReplaySeedClicked -> true
            else -> true
        }
    }

    private fun retryConnection() {
        if (appInBackground) return
        lifecycleDisconnected = false
        if (engine is OnlineGameEngine) {
            engine.reconnectForLifecycle()
        }
    }

    private fun shareTableCode() {
        viewModelScope.launch {
            _events.emit(TableViewModelEvent.ShareCode(_uiState.value.joinCode))
        }
    }

    private fun startPrivateGame() {
        val tableId = (engine as? OnlineGameEngine)?.privateTableId
            ?: _uiState.value.tableId.ifBlank { return }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { PrivateTableApi.startTable(tableId) }
            }
        }
    }

    private fun sendReaction(reactionId: String) {
        val tableId = _uiState.value.tableId.ifBlank { return }
        val myName = _uiState.value.players.firstOrNull { it.isMe }?.name ?: ""
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { ReactionApi.sendReaction(tableId, reactionId, myName) }
            }
        }
    }

    private fun sendQuickMessage(messageId: Long) {
        val tableId = _uiState.value.tableId.ifBlank { return }
        val myName = _uiState.value.players.firstOrNull { it.isMe }?.name ?: ""
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { QuickMessageApi.sendMessage(tableId, messageId, myName) }
            }
        }
    }

    private fun sendDealerTip(dealerId: String, chipCost: Long) {
        val tableId = _uiState.value.tableId.ifBlank { return }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { DealerCatalogApi.sendTip(tableId, dealerId, chipCost) }
            }
        }
    }

    private fun switchDealer(dealerId: String) {
        val tableId = _uiState.value.tableId.ifBlank { return }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { DealerCatalogApi.switchDealer(tableId, dealerId) }
            }
        }
    }

    private fun seatInviteTapped(seatIndex: Int) {
        _uiState.update { it.copy(showInviteDialog = true) }
    }

    fun dismissInviteDialog() {
        _uiState.update { it.copy(showInviteDialog = false) }
    }

    private fun updateBackgroundTurnNotification(state: TableUiState) {
        if (!appInBackground) {
            LocalTurnNotificationManager.cancelMyTurn()
            lastTurnNotificationKey = null
            return
        }
        val actionableMyTurn =
            state.isConnectionLive &&
            state.isBettingPhase &&
                state.isMyTurn &&
                !state.isCardDealInProgress &&
                !state.isShowdownPhase &&
                !state.isSettlementPhase
        if (!actionableMyTurn) {
            LocalTurnNotificationManager.cancelMyTurn()
            lastTurnNotificationKey = null
            return
        }
        val now = System.currentTimeMillis()
        val secondsRemaining = state.turnDeadlineEpochMs
            ?.let { deadline -> (((deadline - now).coerceAtLeast(0L) + 999L) / 1000L).toInt() }
            ?: state.moveTimeRemaining
            ?: FIXED_TURN_SECS
        if (secondsRemaining <= 0) {
            LocalTurnNotificationManager.cancelMyTurn()
            lastTurnNotificationKey = null
            return
        }
        val key = "${state.tableId}:${state.handId ?: "-"}:${state.turnDeadlineEpochMs ?: -1L}"
        if (key == lastTurnNotificationKey) return
        lastTurnNotificationKey = key
        LocalTurnNotificationManager.showMyTurn(
            tableId = state.tableId.ifBlank { "your table" },
            secondsRemaining = secondsRemaining
        )
    }

    private fun startNewRoundCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _uiState.update { it.copy(countdownRemaining = 3) }
            delay(1_000)
            if (!isActive) return@launch
            _uiState.update { it.copy(countdownRemaining = 2) }
            delay(1_000)
            if (!isActive) return@launch
            _uiState.update { it.copy(countdownRemaining = 1) }
            delay(1_000)
            if (!isActive) return@launch
            _uiState.update { it.copy(countdownRemaining = null) }
            dispatch(PlayerAction.NewRound)
        }
    }

    private fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _uiState.update { it.copy(countdownRemaining = null) }
    }
}

/** One-shot events emitted by [TableViewModel] for the UI layer to handle. */
sealed interface TableViewModelEvent {
    /** Trigger Android share sheet with the private table join code. */
    data class ShareCode(val joinCode: String) : TableViewModelEvent
}
