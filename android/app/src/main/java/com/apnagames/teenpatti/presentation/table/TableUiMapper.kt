package com.apnagames.teenpatti.presentation.table

import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.domain.hand.TeenPattiHandEvaluator
import com.apnagames.teenpatti.domain.model.ConnectionStatus
import com.apnagames.teenpatti.domain.model.GamePhase
import com.apnagames.teenpatti.domain.model.GameState
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.rules.TeenPattiRules

class TableUiMapper {
    fun map(state: GameState): TableUiState {
        val seatCount = state.seatCount.coerceIn(5, 6)
        val activeName = state.players.getOrNull(state.activePlayerIndex)?.name.orEmpty()
        val mySeatIndex = state.mySeatIndex
        val myPlayerIndex = mySeatIndex
            ?.let { seat -> state.players.indexOfFirst { it.seatIndex == seat } }
            ?.takeIf { it >= 0 }
            ?: 0
        val me = state.players.getOrNull(myPlayerIndex) ?: state.players.firstOrNull()
        val isMyTurn = TeenPattiRules.canAct(state, myPlayerIndex)
        val useServerActionHints = state.serverActionHintsAvailable && state.serverHasSeatActionHints
        val isActionPhase = state.phase == GamePhase.ROUND_BETTING
        val isShowdownRevealPhase = state.phase == GamePhase.ROUND_SHOWDOWN && state.revealedCardsBySeat.isNotEmpty()
        val isDealingPhase = state.phase == GamePhase.ROUND_BOOT_COLLECTION || state.phase == GamePhase.ROUND_DEALING
        val isBettingPhase = state.phase == GamePhase.ROUND_BETTING
        val isShowdownPhase = state.phase == GamePhase.ROUND_SHOWDOWN
        val isSettlementPhase = state.phase == GamePhase.ROUND_SETTLEMENT || state.phase == GamePhase.ROUND_WINNER_CELEBRATION
        val resolvedMySeatIndex = mySeatIndex ?: me?.seatIndex?.takeIf { it >= 0 }
        val activePlayerSeatIndex = state.activePlayerSeatIndex
            ?: state.players.getOrNull(state.activePlayerIndex)?.seatIndex?.takeIf { it >= 0 }

        val playersUi = state.players.mapIndexed { idx, p ->
            val labels = p.hand.map { it.shortLabel() }
            PlayerUi(
                id = p.id,
                name = p.name,
                avatarKey = p.avatarKey,
                chips = p.chips,
                tableHandsWon = p.tableHandsWon,
                tableChipNet = p.tableChipNet,
                isPacked = p.isPacked,
                isSeen = p.isSeen,
                currentBet = p.currentBet,
                isActive = (idx == state.activePlayerIndex),
                isMe = (idx == myPlayerIndex),
                handLabels = labels,
                seatIndex = p.seatIndex,
                visualSlot = p.seatIndex.takeIf { it >= 0 }?.let { backendSeat ->
                    resolvedMySeatIndex?.let { myBackendSeat ->
                        toVisualSlot(myBackendSeat, backendSeat, seatCount)
                    } ?: -1
                } ?: -1,
                activeGift = p.activeGift?.let {
                    ActiveGiftUi(
                        giftId = it.giftId,
                        displayName = it.displayName,
                        animationKey = it.animationKey,
                        fromUserId = it.fromUserId,
                        sentAtEpochMs = it.sentAtEpochMs
                    )
                }
            )
        }

        val incomingByPendingTarget = state.pendingSideShowToIndex == myPlayerIndex
        val incoming = if (useServerActionHints) {
            incomingByPendingTarget && (state.canSideShowAcceptServer || state.canSideShowRejectServer)
        } else {
            incomingByPendingTarget
        }
        val fromIdx = state.pendingSideShowFromIndex
        val fromName = if (incoming && fromIdx != null) state.players.getOrNull(fromIdx)?.name else null

        val winnerText =
            if (state.lastWinnerIndex != null && state.lastWinAmount > 0) {
                val winner = state.players.getOrNull(state.lastWinnerIndex)
                if (winner != null) "${winner.name} won ${state.lastWinAmount}" else null
            }
            else null

        val myHandLabel =
            if (me != null && me.isSeen && me.hand.size == 3)
                TeenPattiHandEvaluator.evaluate(me.hand).label
            else null

        val winnerLabel =
            state.lastWinnerIndex?.let { w ->
                val p = state.players.getOrNull(w)
                if (p != null && p.hand.size == 3)
                    TeenPattiHandEvaluator.evaluate(p.hand).label
                else null
            }
        val revealedSeatCards = state.revealedCardsBySeat.mapValues { (_, cards) ->
            cards.map { it.shortLabel() }
        }

        val localCallAmt = me?.let { TeenPattiRules.callAmount(state, it) } ?: state.config.blindBet
        val localMinR = me?.let { TeenPattiRules.minRaise(state, it) } ?: state.config.blindBet
        val localMaxR = me?.let { TeenPattiRules.maxRaise(state, it) } ?: state.config.maxBet
        val callAmt = if (useServerActionHints && state.serverCallAmount > 0) state.serverCallAmount else localCallAmt
        val exactBetOptions = if (useServerActionHints && state.serverExactBetOptions.isNotEmpty()) {
            state.serverExactBetOptions
        } else emptyList()
        val secondaryBetAmount = if (useServerActionHints && state.serverSecondaryBetAmount > 0) {
            state.serverSecondaryBetAmount
        } else exactBetOptions.getOrNull(1) ?: 0L
        val minR = if (useServerActionHints && state.serverMinRaiseAmount > 0) state.serverMinRaiseAmount else localMinR
        val maxR = if (useServerActionHints && state.serverMaxRaiseAmount > 0) state.serverMaxRaiseAmount else localMaxR
        val phaseText = when (state.phase) {
            GamePhase.WAITING_FOR_PLAYERS -> "WAITING"
            GamePhase.ROUND_BOOT_COLLECTION -> "DEALING"
            GamePhase.ROUND_DEALING -> "DEALING"
            GamePhase.ROUND_BETTING -> "BETTING"
            GamePhase.ROUND_SHOWDOWN -> "SHOWDOWN"
            GamePhase.ROUND_SETTLEMENT -> "SETTLEMENT"
            GamePhase.ROUND_WINNER_CELEBRATION -> "SETTLEMENT"
            GamePhase.MATCH_TERMINATED -> "TERMINATED"
        }
        val connectionMode = when {
            state.connectionStatus == ConnectionStatus.CONNECTED -> ConnectionUiMode.LIVE
            state.isResumingSession -> ConnectionUiMode.RESUMING
            state.isReconnectingSession -> ConnectionUiMode.RECONNECTING
            state.connectionStatus == ConnectionStatus.CONNECTING -> ConnectionUiMode.CONNECTING
            state.connectionStatus == ConnectionStatus.DESYNCED -> ConnectionUiMode.DESYNCED
            state.connectionStatus == ConnectionStatus.DISCONNECTED -> ConnectionUiMode.PAUSED
            else -> ConnectionUiMode.ERROR
        }
        val connectionText = when (connectionMode) {
            ConnectionUiMode.LIVE -> "Connected"
            ConnectionUiMode.CONNECTING -> "Connecting"
            ConnectionUiMode.PAUSED -> "Paused"
            ConnectionUiMode.RESUMING -> "Resuming"
            ConnectionUiMode.RECONNECTING -> "Reconnecting"
            ConnectionUiMode.DESYNCED -> "Connection unstable"
            ConnectionUiMode.ERROR -> "Error"
        }
        val isConnectionLive = state.connectionStatus == ConnectionStatus.CONNECTED
        val isUiReconnecting = state.isReconnectingSession ||
            (state.connectionStatus == ConnectionStatus.CONNECTING && !state.isResumingSession)

        val serverCanPack = useServerActionHints && isActionPhase && state.canPackServer
        val serverCanCall = useServerActionHints && isActionPhase && state.canCallServer
        val serverCanRaise = useServerActionHints && isActionPhase && state.canRaiseServer &&
            ((secondaryBetAmount > 0 && secondaryBetAmount != callAmt) || exactBetOptions.size >= 2)
        val serverCanSee = useServerActionHints && isActionPhase && state.canSeeServer
        val serverContextAction = state.serverContextAction?.lowercase()
        val serverShowContextSlot = useServerActionHints && isActionPhase && serverContextAction == "show"
        val serverSideShowContextSlot = useServerActionHints && isActionPhase && serverContextAction == "sideshow"
        val serverCanShow = serverShowContextSlot && state.canShowServer
        val serverCanSideShow = serverSideShowContextSlot && state.canSideShowServer
        val actionHintText = if (useServerActionHints && isActionPhase) {
            val reason = when {
                serverShowContextSlot && !state.canShowServer -> state.serverDisabledReasons["can_show"]
                serverSideShowContextSlot && !state.canSideShowServer -> state.serverDisabledReasons["can_sideshow"]
                !serverCanCall -> state.serverDisabledReasons["can_chaal"]
                !serverCanSee -> state.serverDisabledReasons["can_see"]
                else -> null
            }
            reason?.let(::humanizeServerReason)
        } else null

        return TableUiState(
            title = "Teen Patti Table",
            seatCount = seatCount,
            handId = state.handId,
            callAmount = callAmt,
            showAmount = if (useServerActionHints) state.serverShowAmount else callAmt,
            currentStakeAmount = state.serverCurrentStakeAmount,
            exactBetOptions = exactBetOptions,
            secondaryBetAmount = secondaryBetAmount,
            callButtonLabel = state.serverPrimaryCallLabel?.replaceFirstChar { it.uppercase() }
                ?: if (me?.isSeen == true) "Chaal" else "Blind",
            callAmountUnitLabel = state.serverAmountUnitLabel ?: if (me?.isSeen == true) "chaal" else "blind",
            minRaiseAmount = minR,
            maxRaiseAmount = maxR,
            raiseStepAmount = state.serverRaiseStepAmount.takeIf { it > 0 } ?: state.config.blindBet,
            supportedRaiseAmounts = if (exactBetOptions.isNotEmpty()) exactBetOptions else state.serverSupportedRaiseAmounts,
            phaseText = phaseText,
            isDealingPhase = isDealingPhase,
            isBettingPhase = isBettingPhase,
            isShowdownPhase = isShowdownPhase,
            isSettlementPhase = isSettlementPhase,
            pot = state.pot,
            myChips = me?.chips ?: state.myChips,
            activePlayerName = activeName,
            isMyTurn = isMyTurn,
            isMyCardsSeenByServer = me?.isSeen == true,
            isBootCollectionInProgress = state.phase == GamePhase.ROUND_BOOT_COLLECTION,
            mySeatIndex = resolvedMySeatIndex,
            activePlayerSeatIndex = activePlayerSeatIndex,
            lastActionText = state.lastActionText,
            actionLog = state.actionLog,
            players = playersUi,

            canPack = serverCanPack,
            canCall = serverCanCall,
            canRaise = serverCanRaise,
            canShow = serverCanShow,
            canSee = serverCanSee && isConnectionLive,
            showShowAction = serverShowContextSlot,
            showSideShowAction = serverSideShowContextSlot,
            canSideShowRequest = serverCanSideShow,
            isSideShowIncoming = incoming,
            canSideShowAccept = useServerActionHints && isActionPhase && state.canSideShowAcceptServer,
            canSideShowReject = useServerActionHints && isActionPhase && state.canSideShowRejectServer,
            sideShowFromName = fromName,
            winnerText = winnerText,
            winnerSeatIndex = state.lastWinnerIndex
                ?.let { idx -> state.players.getOrNull(idx)?.seatIndex }
                ?.takeIf { it >= 0 },
            myHandLabel = myHandLabel,
            winnerLabel = winnerLabel,
            isShowdownRevealPhase = isShowdownRevealPhase,
            showdownRevealUntilEpochMs = state.showdownRevealUntilEpochMs,
            dealingStartedAtEpochMs = state.dealingStartedAtEpochMs,
            actionStartedAtEpochMs = state.actionStartedAtEpochMs,
            settlementStartedAtEpochMs = state.settlementStartedAtEpochMs,
            revealedSeatCards = revealedSeatCards,
            handRankLabelBySeat = state.handRankLabelsBySeat,
            isLoading = false,
            lastActorSeatIndex = state.lastActorIndex
                ?.let { idx -> state.players.getOrNull(idx)?.seatIndex }
                ?.takeIf { it >= 0 },
            turnDeadlineEpochMs = state.turnDeadlineEpochMs,
            turnTimeSeconds = state.turnTimeSeconds,
            bootValue = state.config.blindBet,
            potLimit = state.config.potLimit,
            maxBetDisplay = state.config.maxBet,
            maxBlindCount = state.config.maxBlindCount,
            connectionText = connectionText,
            connectionMode = connectionMode,
            isConnectionLive = isConnectionLive,
            isConnectionResuming = state.isResumingSession,
            isConnectionReconnecting = isUiReconnecting,
            isConnectionDesynced = connectionMode == ConnectionUiMode.DESYNCED,
            reconnectAttempt = state.reconnectAttempt,
            reconnectDeadlineEpochMs = state.reconnectDeadlineEpochMs,
            canRetryConnection = connectionMode != ConnectionUiMode.LIVE &&
                connectionMode != ConnectionUiMode.RESUMING &&
                connectionMode != ConnectionUiMode.CONNECTING &&
                !state.sessionTakenOver,
            actionHintText = actionHintText,
            isSessionTakenOver = state.sessionTakenOver,
            sessionTakenOverMessage = state.sessionTakenOverMessage,
            giftFlights = state.giftFlights.map {
                GiftFlightUi(
                    eventId = it.eventId,
                    fromSeatIndex = it.fromSeatIndex,
                    targetSeatIndexes = it.targetSeatIndexes,
                    giftId = it.giftId,
                    displayName = it.displayName,
                    animationKey = it.animationKey,
                    targetAll = it.targetAll,
                    totalCost = it.totalCost,
                    sentAtEpochMs = it.sentAtEpochMs
                )
            },
            reactionEvents = state.reactionEvents.map {
                ReactionEventUi(
                    eventId = it.eventId,
                    fromSeat = it.fromSeat,
                    fromName = it.fromName,
                    emoji = it.emoji,
                    displayName = it.displayName,
                    sentAtEpochMs = it.sentAtEpochMs
                )
            },
            quickMessages = state.quickMessages.map {
                QuickMessageEventUi(
                    eventId = it.eventId,
                    fromSeat = it.fromSeat,
                    fromName = it.fromName,
                    messageText = it.messageText,
                    sentAtEpochMs = it.sentAtEpochMs
                )
            },
            activeDealerId = state.activeDealerId,
            dealerTipEvents = state.dealerTipEvents.map {
                DealerTipEventUi(
                    eventId       = it.eventId,
                    fromName      = it.fromName,
                    fromSeat      = it.fromSeat,
                    dealerId      = it.dealerId,
                    chipCost      = it.chipCost,
                    sentAtEpochMs = it.sentAtEpochMs
                )
            },
            dealerSwitchedEvent = state.dealerSwitchedEvent?.let {
                DealerSwitchedEventUi(
                    eventId         = it.eventId,
                    fromName        = it.fromName,
                    dealerId        = it.dealerId,
                    displayName     = it.displayName,
                    avatarKey       = it.avatarKey,
                    switchCostChips = it.switchCostChips
                )
            },
            roundNumber = state.roundNumber,
            tableId = state.tableId,
            isSpectating = state.isSpectating,
            isPrivateTable = state.isPrivateTable,
            joinCode = state.joinCode,
            isPrivateHost = state.hostUserId.isNotBlank() &&
                state.hostUserId.equals(PlayerIdentity.userId, ignoreCase = true),
            privateStarted = state.privateStarted,
            variation = state.variation,
            wildJokerRanks = state.wildJokerRanks,
        )
    }

    private fun humanizeServerReason(reason: String): String {
        return reason
            .replace('_', ' ')
            .replaceFirstChar { it.uppercase() }
    }

    private fun toVisualSlot(mySeatIndex: Int, backendSeatIndex: Int, seatCount: Int): Int {
        val seats = seatCount.coerceIn(5, 6)
        val delta = ((backendSeatIndex - mySeatIndex) % seats + seats) % seats
        return (seats - delta) % seats
    }
}
