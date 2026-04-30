package com.apnagames.teenpatti.domain.engine

import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.domain.hand.TeenPattiHandEvaluator
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.Card
import com.apnagames.teenpatti.domain.model.GamePhase
import com.apnagames.teenpatti.domain.model.GameState
import com.apnagames.teenpatti.domain.model.MatchRecord
import com.apnagames.teenpatti.domain.model.MatchTerminationReason
import com.apnagames.teenpatti.domain.model.PlayerMatchRecord
import com.apnagames.teenpatti.domain.model.PlayerState
import com.apnagames.teenpatti.domain.model.Rank
import com.apnagames.teenpatti.domain.model.Suit
import com.apnagames.teenpatti.domain.model.TableTierId
import com.apnagames.teenpatti.domain.model.TableTiers
import com.apnagames.teenpatti.domain.rules.SideShowRules
import com.apnagames.teenpatti.domain.rules.TeenPattiRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class LocalGameEngine(
    private val tierId: TableTierId,
    private val difficulty: BotDifficulty = BotDifficulty.EASY,
    /** Chip balances loaded from GameRepository; 0L = first launch → use welcomeChips. */
    private val initialChips: Map<String, Long> = emptyMap()
) : GameEngine {

    companion object {
        private const val BOT_TURN_DELAY_MS_MIN = 3_000L
        private const val BOT_TURN_DELAY_MS_MAX = 5_000L
        private const val PHASE_TRANSITION_DELAY_MS = 1_100L
        private const val CELEBRATION_DELAY_MS = 1_300L
        private const val WELCOME_CHIPS = 10_000L
        private val BOT_NAMES = listOf("Ravi", "Ayesha", "Vikram", "Sana", "Arjun", "Kriti", "Kabir", "Neha")
    }

    private val _state = MutableStateFlow(initialWaitingState())
    override val state: StateFlow<GameState> = _state

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var botJob: Job? = null
    private var showdownJob: Job? = null

    init {
        // Match starts only after UI countdown dispatches NewRound.
    }

    override suspend fun dispatch(action: PlayerAction) {
        val current = _state.value
        if (current.phase == GamePhase.MATCH_TERMINATED && action !is PlayerAction.NewRound && action !is PlayerAction.ReplaySeed) {
            return
        }

        when (action) {
            PlayerAction.Pack -> handlePack(0)
            PlayerAction.Call -> handleCall(0)
            is PlayerAction.Raise -> handleRaise(0, action.amount)
            PlayerAction.Show -> handleShow(0)
            PlayerAction.SeeCards -> handleSee(0)
            PlayerAction.NewRound -> beginRound(_state.value.roundNumber + 1, forcedSeed = null, manual = true)
            is PlayerAction.ReplaySeed -> beginRound(_state.value.roundNumber + 1, forcedSeed = action.seed, manual = true)
            PlayerAction.SideShowRequest -> handleSideShowRequest(0)
            PlayerAction.SideShowAccept -> handleSideShowAccept(0)
            PlayerAction.SideShowReject -> handleSideShowReject(0)
            is PlayerAction.SendGift -> Unit
            is PlayerAction.TipDealer -> handleTipDealer(0, action.amount)
        }

        scheduleBotIfNeeded()
    }

    private fun beginRound(roundNumber: Int, forcedSeed: Long?, manual: Boolean) {
        botJob?.cancel()
        showdownJob?.cancel()

        val before = _state.value
        if (before.phase == GamePhase.MATCH_TERMINATED && !manual) return

        _state.update { s ->
            if (s.phase == GamePhase.MATCH_TERMINATED && !manual) return@update s

            val boot = s.config.blindBet
            val seed = forcedSeed ?: deriveRoundSeed(s.matchSeed, roundNumber)

            var prepared = s.players.mapIndexed { index, p ->
                if (index == 0) {
                    p.copy(
                        isBot = false,
                        isEliminated = p.chips < boot,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 0,
                        hand = emptyList()
                    )
                } else {
                    p.copy(
                        isEliminated = p.chips < boot,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 0,
                        hand = emptyList()
                    )
                }
            }

            val human = prepared.firstOrNull()
            if (human == null || human.isEliminated) {
                return@update terminateState(
                    s,
                    MatchTerminationReason.PLAYER_BANKRUPT,
                    "You are bankrupt. Match terminated."
                )
            }

            prepared = prepared.mapIndexed { index, p ->
                if (index == 0 || !p.isEliminated) p else freshBotForSeat(index, roundNumber, s.config.blindBet)
            }

            val fundedCount = prepared.count { it.chips >= boot && !it.isEliminated }
            if (fundedCount < 2) {
                return@update terminateState(
                    s,
                    MatchTerminationReason.INSUFFICIENT_PLAYERS,
                    "Not enough funded players to continue."
                )
            }

            val contributions = prepared.map { p -> if (p.chips >= boot) boot else 0L }
            val totalBoot = contributions.sum()
            val afterBoot = prepared.mapIndexed { idx, p ->
                val paid = contributions[idx]
                p.copy(
                    chips = p.chips - paid,
                    isPacked = paid == 0L,
                    isSeen = false,
                    currentBet = 0,
                    hand = emptyList(),
                    isEliminated = paid == 0L
                )
            }

            val active = activePlayerIndices(afterBoot)
            if (active.size < 2) {
                return@update terminateState(
                    s,
                    MatchTerminationReason.INSUFFICIENT_PLAYERS,
                    "Not enough funded players to continue."
                )
            }

            val dealerIndex = (roundNumber - 1).mod(afterBoot.size)
            val firstActive = nextActiveIndex(afterBoot, dealerIndex)

            val reset = s.copy(
                phase = GamePhase.ROUND_BOOT_COLLECTION,
                roundNumber = roundNumber,
                roundSeed = seed,
                players = afterBoot,
                pot = totalBoot,
                currentBet = s.config.blindBet,
                activePlayerIndex = firstActive,
                pendingSideShowFromIndex = null,
                pendingSideShowToIndex = null,
                lastWinnerIndex = null,
                lastWinAmount = 0,
                terminationReason = null,
                lastActorIndex = null
            )
            addLog(reset, "Round #$roundNumber boot collected (seed=$seed)")
        }

        if (_state.value.phase == GamePhase.MATCH_TERMINATED) return

        engineScope.launch {
            val round = roundNumber

            delay(PHASE_TRANSITION_DELAY_MS)
            _state.update { s ->
                if (s.phase != GamePhase.ROUND_BOOT_COLLECTION || s.roundNumber != round) return@update s
                addLog(s.copy(phase = GamePhase.ROUND_DEALING), "Dealing cards")
            }

            delay(PHASE_TRANSITION_DELAY_MS)
            _state.update { s ->
                if (s.phase != GamePhase.ROUND_DEALING || s.roundNumber != round) return@update s
                val dealt = dealHandsToActivePlayers(s.players, s.roundSeed)
                val start = if (dealt.isNotEmpty()) normalizeActiveIndex(dealt, s.activePlayerIndex) else 0
                val betting = s.copy(
                    phase = GamePhase.ROUND_BETTING,
                    players = dealt,
                    activePlayerIndex = start,
                    pendingSideShowFromIndex = null,
                    pendingSideShowToIndex = null
                )
                addLog(betting, "Cards dealt")
            }

            scheduleBotIfNeeded()
        }
    }

    private fun handlePack(actorIndex: Int) {
        _state.update { s ->
            if (!TeenPattiRules.canAct(s, actorIndex)) return@update s
            val actor = s.players.getOrNull(actorIndex) ?: return@update s

            val packed = s.copy(
                players = s.players.mapIndexed { idx, p -> if (idx == actorIndex) p.copy(isPacked = true) else p },
                activePlayerIndex = nextActiveIndex(s.players, s.activePlayerIndex),
                lastActorIndex = actorIndex
            )
            addLog(packed, "${actor.name} packed")
        }
        checkLastPlayerStanding()
    }

    private fun handleCall(actorIndex: Int) {
        _state.update { s ->
            if (!TeenPattiRules.canAct(s, actorIndex)) return@update s
            val actor = s.players.getOrNull(actorIndex) ?: return@update s
            val amount = TeenPattiRules.callAmount(s, actor)

            if (amount > 0 && actor.chips < amount) {
                val packed = s.copy(
                    players = s.players.mapIndexed { idx, p -> if (idx == actorIndex) p.copy(isPacked = true) else p },
                    activePlayerIndex = nextActiveIndex(s.players, s.activePlayerIndex),
                    lastActorIndex = actorIndex
                )
                return@update addLog(packed, "${actor.name} auto-packed (insufficient chips)")
            }

            val called = s.copy(
                pot = s.pot + amount,
                players = s.players.mapIndexed { idx, p ->
                    if (idx == actorIndex) p.copy(chips = p.chips - amount, currentBet = p.currentBet + amount) else p
                },
                activePlayerIndex = nextActiveIndex(s.players, s.activePlayerIndex),
                lastActorIndex = actorIndex
            )

            val withLog = if (amount == 0L) addLog(called, "${actor.name} checked") else addLog(called, "${actor.name} called $amount")
            if (withLog.pot >= withLog.config.potLimit) {
                addLog(withLog.copy(phase = GamePhase.ROUND_SHOWDOWN), "Pot limit reached. Going to showdown")
            } else {
                withLog
            }
        }

        if (_state.value.phase == GamePhase.ROUND_SHOWDOWN) {
            scheduleShowdownResolution()
        } else {
            checkLastPlayerStanding()
        }
    }

    private fun handleRaise(actorIndex: Int, amount: Long) {
        _state.update { s ->
            if (!TeenPattiRules.canAct(s, actorIndex)) return@update s
            val actor = s.players.getOrNull(actorIndex) ?: return@update s

            val minRaise = TeenPattiRules.minRaise(s, actor)
            val maxRaise = TeenPattiRules.maxRaise(s, actor)
            if (amount !in minRaise..maxRaise) return@update s
            if (actor.chips < amount) return@update s

            val blindEquivalent = if (actor.isSeen) amount / s.config.seenMultiplier else amount
            val updatedCurrentBet = blindEquivalent.coerceAtMost(s.config.maxBet)

            val raised = s.copy(
                currentBet = updatedCurrentBet,
                pot = s.pot + amount,
                players = s.players.mapIndexed { idx, p ->
                    if (idx == actorIndex) p.copy(chips = p.chips - amount, currentBet = p.currentBet + amount) else p
                },
                activePlayerIndex = nextActiveIndex(s.players, s.activePlayerIndex),
                lastActorIndex = actorIndex
            )

            val withLog = addLog(raised, "${actor.name} raised to $amount")
            if (withLog.pot >= withLog.config.potLimit) {
                addLog(withLog.copy(phase = GamePhase.ROUND_SHOWDOWN), "Pot limit reached. Going to showdown")
            } else {
                withLog
            }
        }

        if (_state.value.phase == GamePhase.ROUND_SHOWDOWN) {
            scheduleShowdownResolution()
        } else {
            checkLastPlayerStanding()
        }
    }

    private fun handleShow(actorIndex: Int) {
        _state.update { s ->
            if (!TeenPattiRules.canShow(s, actorIndex)) return@update s
            val actor = s.players.getOrNull(actorIndex) ?: return@update s
            addLog(
                s.copy(
                    phase = GamePhase.ROUND_SHOWDOWN,
                    lastActorIndex = actorIndex,
                    pendingSideShowFromIndex = null,
                    pendingSideShowToIndex = null
                ),
                "${actor.name} requested show"
            )
        }
        scheduleShowdownResolution()
    }

    private fun handleSee(actorIndex: Int) {
        _state.update { s ->
            if (!TeenPattiRules.canAct(s, actorIndex)) return@update s
            val actor = s.players.getOrNull(actorIndex) ?: return@update s
            if (!TeenPattiRules.canSee(actor)) return@update s
            val seen = s.copy(
                players = s.players.mapIndexed { idx, p -> if (idx == actorIndex) p.copy(isSeen = true) else p },
                lastActorIndex = actorIndex
            )
            addLog(seen, "${actor.name} saw cards")
        }
    }

    private fun handleTipDealer(actorIndex: Int, amount: Long) {
        _state.update { s ->
            val actor = s.players.getOrNull(actorIndex) ?: return@update s
            if (actor.chips < amount) {
                return@update addLog(s, "${actor.name} failed to tip (low balance)")
            }
            val tipped = s.copy(
                players = s.players.mapIndexed { idx, p ->
                    if (idx == actorIndex) p.copy(chips = p.chips - amount) else p
                },
                lastActorIndex = actorIndex
            )
            addLog(tipped, "${actor.name} tipped the dealer ₹$amount")
        }
    }

    private fun handleSideShowRequest(actorIndex: Int) {
        _state.update { s ->
            if (!SideShowRules.canRequest(s, actorIndex)) return@update s
            val actor = s.players.getOrNull(actorIndex) ?: return@update s
            val target = SideShowRules.targetIndex(s, actorIndex) ?: return@update s
            val requested = s.copy(
                pendingSideShowFromIndex = actorIndex,
                pendingSideShowToIndex = target,
                lastActorIndex = actorIndex
            )
            addLog(requested, "${actor.name} requested side-show with ${s.players[target].name}")
        }
    }

    private fun handleSideShowAccept(responderIndex: Int) {
        _state.update { s ->
            if (!SideShowRules.canRespond(s, responderIndex)) return@update s
            val from = s.pendingSideShowFromIndex ?: return@update s
            val requester = s.players.getOrNull(from) ?: return@update s
            val responder = s.players.getOrNull(responderIndex) ?: return@update s
            if (requester.hand.size != 3 || responder.hand.size != 3) return@update s

            val requesterRank = TeenPattiHandEvaluator.evaluate(requester.hand)
            val responderRank = TeenPattiHandEvaluator.evaluate(responder.hand)
            val isMuflis = s.variation == com.apnagames.teenpatti.domain.model.GameVariation.MUFLIS
            val loser = if (TeenPattiHandEvaluator.compareMuflis(requesterRank, responderRank, isMuflis) >= 0) responderIndex else from

            val resolved = s.copy(
                pendingSideShowFromIndex = null,
                pendingSideShowToIndex = null,
                players = s.players.mapIndexed { idx, p -> if (idx == loser) p.copy(isPacked = true) else p },
                activePlayerIndex = nextActiveIndex(s.players, s.activePlayerIndex),
                lastActorIndex = responderIndex
            )
            addLog(resolved, "Side-show resolved: ${s.players[loser].name} packed")
        }

        checkLastPlayerStanding()
    }

    private fun handleSideShowReject(responderIndex: Int) {
        _state.update { s ->
            if (!SideShowRules.canRespond(s, responderIndex)) return@update s
            val from = s.pendingSideShowFromIndex ?: return@update s
            val rejected = s.copy(
                pendingSideShowFromIndex = null,
                pendingSideShowToIndex = null,
                lastActorIndex = responderIndex
            )
            addLog(rejected, "${s.players[responderIndex].name} rejected side-show from ${s.players[from].name}")
        }
    }

    private fun scheduleShowdownResolution() {
        showdownJob?.cancel()
        showdownJob = engineScope.launch {
            delay(PHASE_TRANSITION_DELAY_MS)
            settleShowdown()
        }
    }

    private fun settleShowdown() {
        _state.update { s ->
            if (s.phase != GamePhase.ROUND_SHOWDOWN) return@update s
            val active = activePlayerIndices(s.players)
            if (active.isEmpty()) {
                return@update terminateState(s, MatchTerminationReason.ENGINE_ERROR, "Invalid showdown state")
            }
            if (active.size == 1) {
                val winner = active.first()
                return@update settleState(
                    s,
                    winners = listOf(winner),
                    message = "${s.players[winner].name} won ${s.pot}"
                )
            }

            val ranked = active.mapNotNull { idx ->
                val hand = s.players[idx].hand
                if (hand.size != 3) null else idx to TeenPattiHandEvaluator.evaluate(hand)
            }
            if (ranked.isEmpty()) {
                return@update terminateState(s, MatchTerminationReason.ENGINE_ERROR, "Could not evaluate showdown hands")
            }

            val isMuflis = s.variation == com.apnagames.teenpatti.domain.model.GameVariation.MUFLIS
            val bestRank = ranked.maxWithOrNull { (_, a), (_, b) -> TeenPattiHandEvaluator.compareMuflis(a, b, isMuflis) }?.second
                ?: return@update s
            val winners = ranked.filter { (_, rank) -> TeenPattiHandEvaluator.compareMuflis(rank, bestRank, isMuflis) == 0 }.map { it.first }
            val winnerLabel = ranked.firstOrNull { it.first == winners.firstOrNull() }?.second?.label ?: "Hand"
            val message = if (winners.size == 1) {
                "${s.players[winners[0]].name} won ${s.pot} ($winnerLabel)"
            } else {
                "${winners.joinToString(" & ") { s.players[it].name }} split ${s.pot} ($winnerLabel)"
            }
            settleState(s, winners, message)
        }

        proceedSettlementToNextRound()
    }

    private fun settleByLastStanding(winnerIndex: Int) {
        _state.update { s ->
            settleState(
                s,
                winners = listOf(winnerIndex),
                message = "${s.players[winnerIndex].name} won ${s.pot} (everyone else packed)"
            )
        }

        proceedSettlementToNextRound()
    }

    private fun settleState(state: GameState, winners: List<Int>, message: String): GameState {
        if (winners.isEmpty()) return state

        val share = state.pot / winners.size
        val remainder = (state.pot % winners.size).toInt()

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            val base = p.copy(currentBet = 0)
            val order = winners.indexOf(idx)
            when {
                order < 0 -> base
                order < remainder -> base.copy(chips = base.chips + share + 1)
                else -> base.copy(chips = base.chips + share)
            }
        }

        val settled = state.copy(
            phase = GamePhase.ROUND_SETTLEMENT,
            players = updatedPlayers,
            pot = 0,
            currentBet = state.config.blindBet,
            lastWinnerIndex = winners.first(),
            lastWinAmount = share,
            pendingSideShowFromIndex = null,
            pendingSideShowToIndex = null
        )

        // Record match history for home-screen last-results display.
        recordMatch(state, winners, share)

        return addLog(settled, message)
    }

    private fun recordMatch(state: GameState, winners: List<Int>, sharePerWinner: Long) {
        val playerRecords = state.players.mapIndexed { idx, p ->
            PlayerMatchRecord(
                name = p.name,
                cardLabels = p.hand.map { card -> card.shortLabel() },
                totalBet = p.currentBet,
                wasSeen = p.isSeen,
                isPacked = p.isPacked,
                isWinner = winners.contains(idx)
            )
        }
        val winnerIdx = winners.firstOrNull() ?: -1
        GameRepository.addMatch(
            MatchRecord(
                roundNumber = state.roundNumber,
                players = playerRecords,
                winnerIndex = winnerIdx,
                winnerAmount = sharePerWinner,
                roundSeed = state.roundSeed
            )
        )
    }

    private fun proceedSettlementToNextRound() {
        engineScope.launch {
            delay(PHASE_TRANSITION_DELAY_MS)
            _state.update { s ->
                if (s.phase != GamePhase.ROUND_SETTLEMENT) return@update s
                addLog(s.copy(phase = GamePhase.ROUND_WINNER_CELEBRATION), "Winner celebration")
            }

            delay(CELEBRATION_DELAY_MS)
            val current = _state.value
            if (current.phase == GamePhase.ROUND_WINNER_CELEBRATION) {
                beginRound(current.roundNumber + 1, forcedSeed = null, manual = false)
            }
        }
    }

    private fun checkLastPlayerStanding() {
        val s = _state.value
        if (s.phase != GamePhase.ROUND_BETTING) return

        val active = activePlayerIndices(s.players)
        when {
            active.isEmpty() -> {
                _state.update {
                    terminateState(it, MatchTerminationReason.ENGINE_ERROR, "No active players left")
                }
            }
            active.size == 1 -> settleByLastStanding(active.first())
        }
    }

    private fun scheduleBotIfNeeded() {
        botJob?.cancel()

        val s = _state.value
        if (s.phase != GamePhase.ROUND_BETTING) return

        val pendingResponder = s.pendingSideShowToIndex
        if (pendingResponder != null) {
            if (pendingResponder == 0) return
            val responder = s.players.getOrNull(pendingResponder) ?: return
            if (responder.isPacked || responder.isEliminated) {
                _state.update { cur ->
                    addLog(
                        cur.copy(
                            pendingSideShowFromIndex = null,
                            pendingSideShowToIndex = null
                        ),
                        "Side-show cancelled"
                    )
                }
                return
            }

            botJob = engineScope.launch {
                delay(deterministicDelayMs(s, pendingResponder, 901L))
                val current = _state.value
                if (current.pendingSideShowToIndex != pendingResponder) return@launch
                applyBotSideShowResponse(pendingResponder)
            }
            return
        }

        val activeIndex = s.activePlayerIndex
        if (activeIndex == 0) return

        val bot = s.players.getOrNull(activeIndex) ?: return
        if (bot.isPacked || bot.isEliminated) {
            _state.update { cur ->
                val next = nextActiveIndex(cur.players, cur.activePlayerIndex)
                if (next == cur.activePlayerIndex) cur else cur.copy(activePlayerIndex = next)
            }
            if (_state.value.activePlayerIndex != activeIndex) {
                scheduleBotIfNeeded()
            }
            return
        }

        botJob = engineScope.launch {
            delay(deterministicDelayMs(s, activeIndex, 701L))
            val current = _state.value
            if (current.phase != GamePhase.ROUND_BETTING) return@launch
            if (current.activePlayerIndex != activeIndex) return@launch
            if (current.pendingSideShowFromIndex != null || current.pendingSideShowToIndex != null) return@launch

            val action = chooseBotAction(current, activeIndex) ?: return@launch
            applyBotAction(activeIndex, action)
        }
    }

    private fun applyBotSideShowResponse(botIndex: Int) {
        _state.update { s ->
            val from = s.pendingSideShowFromIndex ?: return@update s
            if (s.pendingSideShowToIndex != botIndex) return@update s

            val requester = s.players.getOrNull(from) ?: return@update s
            val responder = s.players.getOrNull(botIndex) ?: return@update s
            if (requester.hand.size != 3 || responder.hand.size != 3) {
                val cleared = s.copy(
                    pendingSideShowFromIndex = null,
                    pendingSideShowToIndex = null,
                    lastActorIndex = botIndex
                )
                return@update addLog(cleared, "Side-show cancelled")
            }

            val decisionRnd = deterministicRandom(s, botIndex, 905L)
            val acceptChance = if (responder.isSeen) 0.65f else 0.35f
            val accepted = decisionRnd.nextFloat() < acceptChance
            if (!accepted) {
                val rejected = s.copy(
                    pendingSideShowFromIndex = null,
                    pendingSideShowToIndex = null,
                    lastActorIndex = botIndex
                )
                return@update addLog(rejected, "${responder.name} rejected side-show")
            }

            val requesterRank = TeenPattiHandEvaluator.evaluate(requester.hand)
            val responderRank = TeenPattiHandEvaluator.evaluate(responder.hand)
            val isMuflisSS = s.variation == com.apnagames.teenpatti.domain.model.GameVariation.MUFLIS
            val loser = if (TeenPattiHandEvaluator.compareMuflis(requesterRank, responderRank, isMuflisSS) >= 0) botIndex else from

            val resolved = s.copy(
                pendingSideShowFromIndex = null,
                pendingSideShowToIndex = null,
                players = s.players.mapIndexed { idx, p -> if (idx == loser) p.copy(isPacked = true) else p },
                activePlayerIndex = nextActiveIndex(s.players, s.activePlayerIndex),
                lastActorIndex = botIndex
            )
            addLog(resolved, "Side-show resolved: ${s.players[loser].name} packed")
        }

        checkLastPlayerStanding()
        scheduleBotIfNeeded()
    }

    private sealed interface BotAction {
        data object Pack : BotAction
        data object Call : BotAction
        data class Raise(val amount: Long) : BotAction
        data object See : BotAction
        data object Show : BotAction
        data object SideShowRequest : BotAction
    }

    private fun chooseBotAction(state: GameState, botIndex: Int): BotAction? {
        if (!TeenPattiRules.canAct(state, botIndex)) return null
        val bot = state.players.getOrNull(botIndex) ?: return null

        val callAmount = TeenPattiRules.callAmount(state, bot)
        if (callAmount > 0 && bot.chips < callAmount) return BotAction.Pack

        val rnd = deterministicRandom(state, botIndex, 301L)
        val roll = rnd.nextFloat()
        val aggression = when (difficulty) {
            BotDifficulty.EASY -> 0.20f
            BotDifficulty.MEDIUM -> 0.28f
            BotDifficulty.HARD -> 0.36f
        }

        if (TeenPattiRules.canShow(state, botIndex) && roll < 0.15f) return BotAction.Show
        if (SideShowRules.canRequest(state, botIndex) && roll in 0.15f..0.24f) return BotAction.SideShowRequest
        if (TeenPattiRules.canSee(bot) && roll in 0.24f..0.33f) return BotAction.See

        val minRaise = TeenPattiRules.minRaise(state, bot)
        val maxRaise = TeenPattiRules.maxRaise(state, bot)
        val canRaise = bot.chips >= minRaise && minRaise <= maxRaise
        if (canRaise && roll > (1f - aggression)) {
            val options = listOf(minRaise, minRaise + state.config.blindBet, minRaise + 2 * state.config.blindBet)
                .map { it.coerceAtMost(maxRaise) }
                .distinct()
            val selected = options[rnd.nextInt(options.size)]
            return BotAction.Raise(selected)
        }

        return BotAction.Call
    }

    private fun applyBotAction(botIndex: Int, action: BotAction) {
        when (action) {
            BotAction.Pack -> handlePack(botIndex)
            BotAction.Call -> handleCall(botIndex)
            is BotAction.Raise -> handleRaise(botIndex, action.amount)
            BotAction.See -> handleSee(botIndex)
            BotAction.Show -> handleShow(botIndex)
            BotAction.SideShowRequest -> handleSideShowRequest(botIndex)
        }

        scheduleBotIfNeeded()
    }

    private fun activePlayerIndices(players: List<PlayerState>): List<Int> =
        players.indices.filter { idx -> !players[idx].isPacked && !players[idx].isEliminated }

    private fun nextActiveIndex(players: List<PlayerState>, fromIndex: Int): Int {
        if (players.isEmpty()) return 0
        val n = players.size
        for (i in 1..n) {
            val idx = (fromIndex + i) % n
            val p = players[idx]
            if (!p.isPacked && !p.isEliminated) return idx
        }
        return fromIndex.coerceIn(players.indices)
    }

    private fun normalizeActiveIndex(players: List<PlayerState>, activePlayerIndex: Int): Int {
        val current = players.getOrNull(activePlayerIndex)
        return if (current != null && !current.isPacked && !current.isEliminated) {
            activePlayerIndex
        } else {
            nextActiveIndex(players, activePlayerIndex)
        }
    }

    private fun addLog(s: GameState, text: String): GameState {
        val updated = (listOf(text) + s.actionLog).take(10)
        return s.copy(
            lastActionText = text,
            actionLog = updated,
            actionCounter = s.actionCounter + 1
        )
    }

    private fun terminateState(state: GameState, reason: MatchTerminationReason, message: String): GameState {
        val terminated = state.copy(
            phase = GamePhase.MATCH_TERMINATED,
            terminationReason = reason,
            pendingSideShowFromIndex = null,
            pendingSideShowToIndex = null
        )
        return addLog(terminated, message)
    }

    private fun freshDeck(seed: Long): MutableList<Card> {
        val deck = mutableListOf<Card>()
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                deck += Card(rank, suit)
            }
        }
        deck.shuffle(Random(seed))
        return deck
    }

    private fun dealHandsToActivePlayers(players: List<PlayerState>, seed: Long): List<PlayerState> {
        val deck = freshDeck(seed)
        return players.map { p ->
            if (p.isPacked || p.isEliminated) {
                p.copy(hand = emptyList())
            } else {
                p.copy(hand = List(3) { deck.removeAt(deck.lastIndex) })
            }
        }
    }

    private fun deriveRoundSeed(matchSeed: Long, roundNumber: Int): Long {
        return mix64(matchSeed xor roundNumber.toLong() * -7046029254386353131L)
    }

    private fun deterministicRandom(state: GameState, actorIndex: Int, salt: Long): Random {
        val seed = mix64(state.roundSeed xor (state.actionCounter + 1L) xor (actorIndex.toLong() shl 20) xor salt)
        return Random(seed)
    }

    private fun deterministicDelayMs(state: GameState, actorIndex: Int, salt: Long): Long {
        val rnd = deterministicRandom(state, actorIndex, salt)
        val span = BOT_TURN_DELAY_MS_MAX - BOT_TURN_DELAY_MS_MIN + 1L
        return BOT_TURN_DELAY_MS_MIN + rnd.nextLong(span)
    }

    private fun mix64(value: Long): Long {
        var z = value
        z = z xor (z shl 21)
        z = z xor (z ushr 35)
        z = z xor (z shl 4)
        return z
    }

    private fun freshBotForSeat(seatIndex: Int, roundNumber: Int, boot: Long): PlayerState {
        val name = BOT_NAMES[(seatIndex + roundNumber) % BOT_NAMES.size]
        val stack = maxOf(WELCOME_CHIPS, boot * 20)
        return PlayerState(
            id = "bot-${seatIndex}-$roundNumber",
            name = name,
            isBot = true,
            chips = stack,
            isEliminated = false,
            isPacked = false,
            isSeen = false,
            currentBet = 0,
            hand = emptyList()
        )
    }

    private fun chipsFor(name: String): Long {
        val stored = initialChips[name] ?: 0L
        return if (stored > 0L) stored else WELCOME_CHIPS
    }

    private fun initialWaitingState(): GameState {
        val table = TableTiers.byId(tierId)
        val players = listOf(
            PlayerState(id = "p0", name = "You",    isBot = false, chips = chipsFor("You")),
            PlayerState(id = "p1", name = "Ravi",   isBot = true,  chips = chipsFor("Ravi")),
            PlayerState(id = "p2", name = "Ayesha", isBot = true,  chips = chipsFor("Ayesha")),
            PlayerState(id = "p3", name = "Vikram", isBot = true,  chips = chipsFor("Vikram")),
            PlayerState(id = "p4", name = "Sana",   isBot = true,  chips = chipsFor("Sana"))
        )

        return GameState(
            tableId = "local-table-1",
            phase = GamePhase.WAITING_FOR_PLAYERS,
            pot = 0,
            myChips = players.first().chips,
            activePlayerIndex = 0,
            players = players,
            lastActionText = "Match initialized",
            actionLog = listOf("Match initialized"),
            config = table,
            currentBet = table.blindBet,
            roundNumber = 0,
            roundSeed = 0L,
            matchSeed = 42L,
            actionCounter = 0L,
            terminationReason = null,
            lastActorIndex = null
        )
    }

}
