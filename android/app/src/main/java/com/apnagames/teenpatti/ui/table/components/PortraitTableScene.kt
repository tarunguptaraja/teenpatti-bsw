package com.apnagames.teenpatti.ui.table.components

import android.graphics.drawable.NinePatchDrawable
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.toColorInt
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.DealerCatalogApi.TipPreset
import com.apnagames.teenpatti.presentation.table.GiftFlightUi
import com.apnagames.teenpatti.presentation.table.PlayerUi
import com.apnagames.teenpatti.presentation.table.TableUiAction
import com.apnagames.teenpatti.presentation.table.TableUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.sound.GameHapticsManager
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.delay
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

/**
 * Portrait table scene: oval table content (pot, seats, cards, effects) without background.
 * Parent draws bg and table image; this draws on top.
 */
private val defaultAnchorsList: List<SeatAnchor> get() = listOf(DealerAnchor) + SixSeatAnchors

// ── Size constants for the seat slot (card + avatar stack) ────────────────────
private object SeatSlotSizes {
    val WINNER_PANEL_PLACEHOLDER = 72.dp   // reserved space above avatar for WinnerPanel
    val CARD_TOP_PADDING = 3.dp    // card wrapper Box top padding
    val SHOWDOWN_LABEL_BOT_PAD = 4.dp    // showdown hand-rank label bottom padding
    const val SEE_BUTTON_Z = 10f     // SEE button floats above all card layers
}

private data class RunningGiftFlight(
    val key: String, val fromVisualSlot: Int, val toVisualSlot: Int, val animationKey: String
)

@Composable
fun PortraitTableScene(
    state: TableUiState,
    onAction: (TableUiAction) -> Unit,
    modifier: Modifier = Modifier,
    onSeatProfileClick: (PlayerUi) -> Unit = {},
    onGiftBadgeClick: (PlayerUi) -> Unit = {},
    onEmojiBadgeClick: () -> Unit = {},
    onSwitchDealerClick: () -> Unit = {},
    tipPresets: List<TipPreset> = emptyList(),
    soundManager: GameSoundManager? = null,
    hapticsManager: GameHapticsManager? = null,
    anchorsOverride: List<SeatAnchor>? = null,
    isAnchorEditMode: Boolean = false,
    onSaveAnchors: (List<SeatAnchor>) -> Unit = {},
    onExitEditMode: () -> Unit = {},
    onResetAnchors: () -> Unit = {}
) {
    var showTipDropdown by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier = modifier) {
        this
        val slotCount = state.seatCount.coerceIn(FiveSeatAnchors.size, SixSeatAnchors.size)
        val sceneWidth = maxWidth
        val sceneHeight = maxHeight
        val dealerAnchor = anchorsOverride?.firstOrNull() ?: DealerAnchor
        val defaultSeatAnchors =
            if (slotCount == FiveSeatAnchors.size) FiveSeatAnchors else SixSeatAnchors
        val cardPlacements =
            if (slotCount == FiveSeatCardPlacements.size) FiveSeatCardPlacements else SixSeatCardPlacements
        val topRowSlots = if (slotCount == FiveSeatAnchors.size) setOf(2, 3) else setOf(2, 3, 4)
        val seatAnchors = if (anchorsOverride != null && anchorsOverride.size >= slotCount + 1) {
            anchorsOverride.subList(1, slotCount + 1)
        } else {
            defaultSeatAnchors
        }
        val playersByVisualSlot = state.players.filter { it.visualSlot in 0 until slotCount }
            .associateBy { it.visualSlot }
        val seats = (0 until slotCount).map { slot ->
            playersByVisualSlot[slot] ?: PlayerUi(
                name = "Empty",
                chips = 0,
                isPacked = false,
                isSeen = false,
                currentBet = 0,
                isActive = false,
                isMe = false,
                handLabels = emptyList(),
                seatIndex = -1,
                visualSlot = slot
            )
        }
        val occupiedVisualSlots = seats.indices.filter { seats[it].name != "Empty" }
        val seatIndexToVisualSlot =
            state.players.filter { it.seatIndex >= 0 && it.visualSlot in 0 until slotCount }
                .associate { it.seatIndex to it.visualSlot }
        val runningGiftFlights = remember { mutableStateListOf<RunningGiftFlight>() }
        val tipAnimations = remember { mutableStateListOf<Pair<Long, Long>>() }
        val consumedGiftFlightKeys = remember { mutableStateListOf<String>() }

        // Sizing: one viewport (no parent scale); scene element sizes tuned here (~0.5 of previous to match table).
        val isDealing = state.isDealingPhase
        // dealCardStep spans 3 rounds × occupied seats, dealt round-robin by visual slot order.
        // arrivedCards: which of the 15 steps have landed. arrivedSet: seats fully dealt (all 3 cards).
        var dealCardStep by remember { mutableStateOf(-1) }
        var arrivedCards by remember { mutableStateOf(emptySet<Int>()) }
        var arrivedSet by remember { mutableStateOf(emptySet<Int>()) }
        // dealingSubPhase: 0=none  2=collecting boot  3=done collecting.
        var dealingSubPhase by remember { mutableStateOf(0) }
        var visibleBootChips by remember { mutableStateOf(0) }
        // Hand-keyed animation guards (idempotent across duplicate snapshots for the same hand+phase).
        var lastBootAnimatedHandId by remember { mutableStateOf<String?>(null) }
        var lastDealtHandId by remember { mutableStateOf<String?>(null) }
        var lastCelebratedSettlementHandId by remember { mutableStateOf<String?>(null) }
        var lastShowdownRevealAnimatedHandId by remember { mutableStateOf<String?>(null) }
        var showdownRevealPulseHandId by remember { mutableStateOf<String?>(null) }
        var previousAnimatedPhaseHandId by remember { mutableStateOf<String?>(null) }
        var previousAnimatedPhaseText by remember { mutableStateOf<String?>(null) }
        var stickyRevealedSeatCards by remember { mutableStateOf<Map<Int, List<String>>>(emptyMap()) }
        var stickyHandRankLabels by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
        var stickyRevealHandId by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(
            state.handId, state.phaseText, state.revealedSeatCards, state.handRankLabelBySeat
        ) {
            if (state.revealedSeatCards.isNotEmpty()) {
                stickyRevealedSeatCards = state.revealedSeatCards
                stickyHandRankLabels = state.handRankLabelBySeat
                stickyRevealHandId = state.handId
            }

            val movedToAnotherActiveHand =
                !state.handId.isNullOrBlank() && stickyRevealHandId != null && state.handId != stickyRevealHandId && (state.isDealingPhase || state.isBettingPhase)
            if (movedToAnotherActiveHand) {
                stickyRevealedSeatCards = emptyMap()
                stickyHandRankLabels = emptyMap()
                stickyRevealHandId = null
            }
        }
        val player = seats.find { it.seatIndex == state.activePlayerSeatIndex }
        LaunchedEffect(state.activePlayerSeatIndex, player?.isPacked) {
            player?.let {
                if (it.isPacked) soundManager?.playPackVoiceover()
            }
        }

        LaunchedEffect(state.activePlayerSeatIndex, state.phaseText, state.isCardDealInProgress) {
            if (state.isBettingPhase && !state.isCardDealInProgress) {
                state.lastActorSeatIndex?.let { actorIndex ->
                    val lastPlayer = seats.find { it.seatIndex == actorIndex }
                    lastPlayer?.let {
                        if (lastPlayer.currentBet > state.bootValue) {
                            if (it.isPacked) soundManager?.playPackVoiceover()
                            else if (it.isSeen) soundManager?.playChaalVoiceover()
                            else soundManager?.playBlindVoiceover()
                        }
                    }
                }
                if (state.activePlayerSeatIndex != null) {
                    delay(1000)
                    soundManager?.playTurnChange()
                }
            }
        }

        fun getDynamicSize(betFlyAmount: Long): Int {
            val digits = betFlyAmount.toString().length
            val base = 33
            val increasePerDigit = 6

            val size = base + ((digits - 3).coerceAtLeast(0) * increasePerDigit)
            return size
        }

        val effectiveRevealedSeatCards = state.revealedSeatCards.ifEmpty { stickyRevealedSeatCards }
        val effectiveHandRankLabels = state.handRankLabelBySeat.ifEmpty { stickyHandRankLabels }

        LaunchedEffect(state.handId, state.phaseText, occupiedVisualSlots.size) {
            val currentHandId = state.handId
            val previousHandId = previousAnimatedPhaseHandId
            val previousPhase = previousAnimatedPhaseText
            previousAnimatedPhaseHandId = currentHandId
            previousAnimatedPhaseText = state.phaseText

            val enteredShowdownForSameHand =
                state.isShowdownPhase && currentHandId != null && previousHandId == currentHandId && previousPhase != "SHOWDOWN"
            if (enteredShowdownForSameHand && currentHandId != lastShowdownRevealAnimatedHandId) {
                lastShowdownRevealAnimatedHandId = currentHandId
                showdownRevealPulseHandId = currentHandId
                hapticsManager?.performShowdownReveal()
            } else if (!state.isShowdownPhase) {
                showdownRevealPulseHandId = null
            }

            when (state.phaseText) {
                "DEALING" -> {
                    val enteredFromWaiting = previousPhase == "WAITING"
                    val enteredForSameHand =
                        currentHandId != null && previousHandId == currentHandId && previousPhase != "DEALING"
                    val shouldAnimateBoot =
                        currentHandId != null && currentHandId != lastBootAnimatedHandId && (enteredFromWaiting || enteredForSameHand)

                    if (shouldAnimateBoot) {
                        lastBootAnimatedHandId = currentHandId
                        dealingSubPhase = 2          // boot chips fly in one by one
                        visibleBootChips = 0
                        repeat(occupiedVisualSlots.size) {
                            delay(AnimationSpecs.durationMicro.toLong())
                            visibleBootChips++
                        }
                        dealingSubPhase = 3
                    } else {
                        // Reconnect/duplicate snapshot path: restore an approximate sub-phase from server timestamp.
                        val startedAt = state.dealingStartedAtEpochMs
                        if (startedAt != null && occupiedVisualSlots.isNotEmpty()) {
                            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
                            val perSeatMs = 120L
                            val paid = ((elapsed / perSeatMs) + 1).coerceIn(
                                0L, occupiedVisualSlots.size.toLong()
                            ).toInt()
                            visibleBootChips = paid
                            dealingSubPhase = if (paid >= occupiedVisualSlots.size) 3 else 2
                        }
                    }
                }

                "BETTING" -> {
                    dealingSubPhase = 0
                    visibleBootChips = 0
                    val shouldAnimateDeal =
                        currentHandId != null && currentHandId != lastDealtHandId && previousHandId == currentHandId && previousPhase == "DEALING"
                    if (shouldAnimateDeal) {
                        lastDealtHandId = currentHandId
                        dealCardStep = -1
                        arrivedCards = emptySet()
                        arrivedSet = emptySet()
                        // Always animate deal on round start (cards are face-down if labels are hidden).
                        val dealSteps = occupiedVisualSlots.size * 3
                        for (step in 0 until dealSteps) {
                            delay(AnimationSpecs.durationCardFlip.toLong())
                            dealCardStep = step
                        }
                    } else if (currentHandId != null && currentHandId != lastDealtHandId) {
                        // Reconnect/late snapshot path: mark cards as already dealt for the current hand.
                        lastDealtHandId = currentHandId
                        val dealSteps = occupiedVisualSlots.size * 3
                        dealCardStep = dealSteps - 1
                        arrivedCards = (0 until dealSteps).toSet()
                        arrivedSet = occupiedVisualSlots.toSet()
                    }
                }

                else -> {
                    // SHOWDOWN / SETTLEMENT: preserve arrivedCards/arrivedSet so cards stay
                    // visible during the reveal and winner celebration.  Only reset the
                    // dealing-phase UI helpers (sub-phase indicator and boot-chip counter).
                    dealingSubPhase = 0
                    visibleBootChips = 0
                    // WAITING is a pre-game idle state with no cards dealt yet;
                    // clear any leftover visual state from a previous game.
                    if (state.phaseText == "WAITING") {
                        dealCardStep = -1
                        arrivedCards = emptySet()
                        arrivedSet = emptySet()
                    } else if ((state.isShowdownPhase || state.isSettlementPhase) && occupiedVisualSlots.isNotEmpty() && arrivedSet.isEmpty()) {
                        // Reconnect directly into showdown/settlement: ensure seat cards remain visible.
                        val dealSteps = occupiedVisualSlots.size * 3
                        dealCardStep = dealSteps - 1
                        arrivedCards = (0 until dealSteps).toSet()
                        arrivedSet = occupiedVisualSlots.toSet()
                    }
                }
            }
        }

        // Table rect: ContentScale.Fit so table image fits in scene; anchors are table-relative (0-1).
        val sceneAspect = sceneWidth.value / sceneHeight.value
        val tableLeft: Dp
        val tableTop: Dp
        val tableWidthDp: Dp
        val tableHeightDp: Dp
        if (sceneAspect > TABLE_ASPECT_RATIO) {
            tableWidthDp = (sceneHeight.value * TABLE_ASPECT_RATIO).dp
            tableHeightDp = sceneHeight
            tableLeft = (sceneWidth - tableWidthDp) / 2
            tableTop = 0.dp
        } else {
            tableWidthDp = sceneWidth
            tableHeightDp = (sceneWidth.value / TABLE_ASPECT_RATIO).dp
            tableLeft = 0.dp
            tableTop = (sceneHeight - tableHeightDp) / 2
        }
        fun anchorToSceneX(anchor: SeatAnchor) = tableLeft + tableWidthDp * anchor.x
        fun anchorToSceneY(anchor: SeatAnchor) = tableTop + tableHeightDp * anchor.y
        val avatarDiameterDp = 84.dp
        fun anchorToSceneYForTop(anchor: SeatAnchor) =
            anchorToSceneY(anchor) - (avatarDiameterDp * 2)

        // Card fly and seat box: square box (cards, avatar, nameplate); seatBoxScale reduces by 30%.
        val seatBoxScale = 0.7f
        val seatBoxWidth = (sceneWidth.value * 0.48f * seatBoxScale).dp
        val seatBoxHeight = (sceneHeight.value * 0.38f * seatBoxScale).dp
        val seatBoxSize = minOf(seatBoxWidth, seatBoxHeight) * 1.3f * 1.2f
        fun avatarCenterForSeat(slotIndex: Int, anchor: SeatAnchor): Pair<Dp, Dp> {
            val px = anchorToSceneX(anchor)
            val py = if (slotIndex in topRowSlots) anchorToSceneYForTop(anchor) else anchorToSceneY(
                anchor
            )
            return if (slotIndex == 0) {
                // Seat 0 box is anchored from its top edge; avatar is centered within the box.
                px to (py + seatBoxSize / 2)
            } else {
                px to py
            }
        }

        fun cardFanCenterForSeat(slotIndex: Int, anchor: SeatAnchor): Offset {
            val (avatarCx, avatarCy) = avatarCenterForSeat(slotIndex, anchor)
            val placement = cardPlacements.getOrElse(slotIndex) { MeSeatCardPlacement }
            return Offset(
                avatarCx.value + placement.offsetX.value, avatarCy.value + placement.offsetY.value
            )
        }
        LaunchedEffect(state.giftFlights, seatIndexToVisualSlot) {
            if (state.giftFlights.isEmpty()) return@LaunchedEffect
            state.giftFlights.forEach { flight: GiftFlightUi ->
                val fromVisual = seatIndexToVisualSlot[flight.fromSeatIndex] ?: return@forEach
                flight.targetSeatIndexes.forEach { targetSeat ->
                    val toVisual = seatIndexToVisualSlot[targetSeat] ?: return@forEach
                    val key = "${flight.eventId}:$targetSeat"
                    if (consumedGiftFlightKeys.contains(key)) return@forEach
                    consumedGiftFlightKeys.add(key)
                    runningGiftFlights.add(
                        RunningGiftFlight(
                            key = key,
                            fromVisualSlot = fromVisual,
                            toVisualSlot = toVisual,
                            animationKey = flight.animationKey
                        )
                    )
                    if (consumedGiftFlightKeys.size > 240) {
                        consumedGiftFlightKeys.removeAt(0)
                    }
                }
            }
        }
        val cardFlyW = 52.dp
        val cardFlyH = 72.dp
        val dealerCenterYOffset = 66.dp
        val startDp = Offset(
            (sceneWidth / 2 - cardFlyW / 2).value,
            (anchorToSceneYForTop(dealerAnchor) + dealerCenterYOffset).value - cardFlyH.value / 2
        )
        var previousPot by remember { mutableStateOf(state.pot) }
        var showBetFly by remember { mutableStateOf(false) }
        var betFlyAmount by remember { mutableStateOf(0L) }
        var showWinPayoutFly by remember { mutableStateOf(false) }
        var winPayoutFlyAmount by remember { mutableStateOf(0L) }
        var showSettlementWinnerPanel by remember { mutableStateOf(false) }
        var displayedPot by remember { mutableStateOf(state.pot) }
        val potScale = remember { Animatable(1f) }
        var showWinBurst by remember { mutableStateOf(false) }
        var bootCollectDone by remember { mutableStateOf(false) }
        var bootArrivedCount by remember { mutableStateOf(0) }
        var lastUrgentTimerTickKey by remember { mutableStateOf<String?>(null) }
        val urgencyClockMs by produceState(
            System.currentTimeMillis(),
            state.turnDeadlineEpochMs,
            state.mySeatIndex,
            state.activePlayerSeatIndex,
            state.isBettingPhase,
            state.isCardDealInProgress
        ) {
            while (true) {
                value = System.currentTimeMillis()
                delay(100)
            }
        }
        val urgencyRemainingMs =
            (state.turnDeadlineEpochMs?.minus(urgencyClockMs))?.coerceAtLeast(0L) ?: 0L
        val turnTimeSeconds = (state.turnTimeSeconds ?: 12).coerceAtLeast(1)
        val urgentWindowMs = ((turnTimeSeconds * 1000L) / 2L).coerceAtLeast(1_000L)
        val isMyUrgentTurnNow =
            state.isBettingPhase && !state.isCardDealInProgress && state.mySeatIndex != null && state.activePlayerSeatIndex == state.mySeatIndex && urgencyRemainingMs in 1L..urgentWindowMs
        val urgentHalfSecondBucket =
            if (isMyUrgentTurnNow) (urgencyRemainingMs / 500L).toInt() else null
        val myUrgentTimerFlashOn = urgentHalfSecondBucket?.let { (it % 2) == 0 }
        val urgentSecondBucket =
            if (isMyUrgentTurnNow) (((urgencyRemainingMs + 999L) / 1000L).toInt()) else null

        LaunchedEffect(state.handId, state.phaseText) {
            bootArrivedCount = 0
            if (!state.isDealingPhase) {
                bootCollectDone = false
            }
            // Sync the displayed pot at every phase boundary so it always
            // starts correct (e.g. boot total at BETTING, full pot at SETTLEMENT).
            displayedPot = state.pot
            if (state.phaseText == "SHOWDOWN") soundManager?.playShowVoiceover()
        }
        LaunchedEffect(state.pot) {
            if (state.isBettingPhase && state.pot > previousPot && previousPot >= 0) {
                showBetFly = true
                betFlyAmount = state.pot - previousPot
                potScale.snapTo(1f)
                potScale.animateTo(
                    1.08f, tween(
                        durationMillis = AnimationSpecs.durationPotPulse,
                        easing = AnimationSpecs.standardEasing
                    )
                )
                potScale.animateTo(
                    1f, tween(
                        durationMillis = AnimationSpecs.durationPotPulse,
                        easing = AnimationSpecs.standardEasing
                    )
                )
            } else if (state.isDealingPhase && state.pot > previousPot) {
                soundManager?.playPokerChipsCollect()
            }
            previousPot = state.pot
        }
        LaunchedEffect(state.handId, state.phaseText) {
            if (!state.isSettlementPhase) {
                showWinBurst = false
                showWinPayoutFly = false
                showSettlementWinnerPanel = false
            }
        }
        LaunchedEffect(state.handId, state.phaseText, state.winnerText) {
            val settlementHandId = state.handId
            if (state.isSettlementPhase && state.winnerText != null && settlementHandId != null && settlementHandId != lastCelebratedSettlementHandId) {
                lastCelebratedSettlementHandId = settlementHandId
                showSettlementWinnerPanel = false
                potScale.snapTo(1f)
                potScale.animateTo(
                    1.14f, tween(
                        durationMillis = AnimationSpecs.durationPotPulseWinUp,
                        easing = AnimationSpecs.standardEasing
                    )
                )
                potScale.animateTo(
                    1f, tween(
                        durationMillis = AnimationSpecs.durationPotPulseWinDown,
                        easing = AnimationSpecs.standardEasing
                    )
                )
                winPayoutFlyAmount = state.pot
                showWinPayoutFly = true
            }
        }
        LaunchedEffect(state.handId, state.isSettlementPhase, showSettlementWinnerPanel) {
            if (state.isSettlementPhase && showSettlementWinnerPanel) {
                val me = state.players.find { it.isMe }
                me?.let { myPlayer ->
                    if (state.winnerSeatIndex == myPlayer.seatIndex) soundManager?.playWin()
                    else soundManager?.playLose()
                }
                delay(AnimationSpecs.durationMicro.toLong())
                if (state.isSettlementPhase && showSettlementWinnerPanel) {
                    showWinBurst = true
                }
            }
        }
        LaunchedEffect(dealCardStep, occupiedVisualSlots.size) {
            if (state.isBettingPhase && dealCardStep in 0 until (occupiedVisualSlots.size * 3)) {
                soundManager?.playCardMove()
            }
        }
        LaunchedEffect(
            state.handId,
            state.mySeatIndex,
            state.activePlayerSeatIndex,
            state.isBettingPhase,
            state.isCardDealInProgress,
            urgentSecondBucket
        ) {
            if (urgentSecondBucket == null) {
                lastUrgentTimerTickKey = null
                soundManager?.stopTimerTick()
                return@LaunchedEffect
            }
            val tickKey =
                "${state.handId ?: "-"}:${state.activePlayerSeatIndex ?: -1}:$urgentSecondBucket"
            if (tickKey != lastUrgentTimerTickKey) {
                lastUrgentTimerTickKey = tickKey
                soundManager?.playTimerTick()
                hapticsManager?.performUrgentTick()
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                occupiedVisualSlots.forEachIndexed { orderIndex, slotIndex ->
                    val anchor = seatAnchors[slotIndex]
                    val cardFanCenter = cardFanCenterForSeat(slotIndex, anchor)
                    val endDp = Offset(
                        cardFanCenter.x - cardFlyW.value / 2, cardFanCenter.y - cardFlyH.value / 2
                    )
                    val seatCount = occupiedVisualSlots.size
                    // Each occupied seat gets cards at steps: orderIndex + round*seatCount.
                    val pendingFlyStep = listOf(
                        orderIndex, orderIndex + seatCount, orderIndex + seatCount * 2
                    ).firstOrNull { step -> step <= dealCardStep && step !in arrivedCards }
                    if (pendingFlyStep != null) {
                        val stepToMark = pendingFlyStep
                        key(pendingFlyStep) {
                            DealCardFly(
                                startDp = startDp,
                                endDp = endDp,
                                cardWidth = cardFlyW,
                                cardHeight = cardFlyH,
                                onArrival = {
                                    if (slotIndex == 0) hapticsManager?.performDealImpact()
                                    val newArrived = arrivedCards + stepToMark
                                    arrivedCards = newArrived
                                    // Mark seat as fully dealt once all 3 of its cards have landed.
                                    val allThree = setOf(
                                        orderIndex,
                                        orderIndex + seatCount,
                                        orderIndex + seatCount * 2
                                    )
                                    if (newArrived.containsAll(allThree)) {
                                        arrivedSet = arrivedSet + slotIndex
                                    }
                                })
                        }
                    }
                }
                // Show pot once the first boot chip lands; during boot collection display an accumulating boot total.
                if (dealingSubPhase != 2 || bootArrivedCount > 0) {
                    val displayPot = if (dealingSubPhase == 2) state.bootValue * bootArrivedCount
                    else displayedPot
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 12.sdp)
                            .graphicsLayer(scaleX = potScale.value, scaleY = potScale.value)
                    ) {
                        val pillShape = RoundedCornerShape(50)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.sdp),
                            modifier = Modifier
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color(0xCC121212), Color(0xCC121212))
                                    ), shape = pillShape
                                )
                                .border(
                                    width = 1.sdp, brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFD08100)
                                        )
                                    ), shape = pillShape
                                )
                                .padding(horizontal = 10.sdp, vertical = 4.sdp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.chip_bunch),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(20.sdp)
                            )
                            AnimatedContent(
                                targetState = displayPot, transitionSpec = {
                                    (fadeIn(animationSpec = tween(AnimationSpecs.durationMicro)) + slideInVertically { -it / 4 }).togetherWith(
                                        fadeOut(animationSpec = tween(AnimationSpecs.durationMicro)) + slideOutVertically { it / 4 })
                                }, label = "potCounter"
                            ) { pot ->
                                OutlinedShadowText(
                                    text = "%,d".format(pot),
                                    shadowColor = Color("#121212".toColorInt()),
                                    fontSize = 14.ssp
                                )
                            }
                        }
                    }
                }
                // Boot collection starts at sub-phase 2; chips fly in one by one (staggered by visibleBootChips).
                if (dealingSubPhase >= 2 && occupiedVisualSlots.isNotEmpty()) {
                    val flyChipX = getDynamicSize(state.bootValue).sdp
                    val flyChipY = 20.sdp
                    val potCenterDp = Offset(
                        sceneWidth.value / 2 - flyChipX.value,
                        sceneHeight.value / 2 - flyChipY.value
                    )
                    for ((i, slotIndex) in occupiedVisualSlots.withIndex()) {
                        if (i >= visibleBootChips) continue   // not yet this player's turn to pay
                        val anchor = seatAnchors.getOrNull(slotIndex) ?: continue
                        val ax = anchorToSceneX(anchor)
                        val ay =
                            if (slotIndex in topRowSlots) anchorToSceneYForTop(anchor) else anchorToSceneY(
                                anchor
                            )
                        val seatCenterDp = Offset(
                            ax.value - flyChipX.value / 2, ay.value - flyChipY.value / 2
                        )
                        key("bootFly", i) {
                            BetChipFly(
                                startDp = seatCenterDp,
                                endDp = potCenterDp,
                                chipSize = flyChipY,
                                amount = state.bootValue,
                                durationMs = 1_000,
                                onArrival = {
                                    bootArrivedCount += 1
                                    if (bootArrivedCount >= occupiedVisualSlots.size) bootCollectDone =
                                        true
                                })
                        }
                    }
                }

                val dealerBoxHeight = 108.sdp
                val dealerMoveUp = dealerBoxHeight * 0.9f
                Box(
                    modifier = Modifier
                        .offset(
                            x = anchorToSceneX(dealerAnchor) - 80.sdp,
                            y = anchorToSceneYForTop(dealerAnchor) - dealerMoveUp
                        )
                        .size(150.sdp, dealerBoxHeight), contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_dealer),
                            contentDescription = "Dealer",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .width(90.sdp)
                                .aspectRatio(267f / 323f)
                        )
                    }
                    DealerTipCapsule(
                        onClick = { showTipDropdown = !showTipDropdown },
                        onLongClick = onSwitchDealerClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .zIndex(1f)
                            .offset(x = 28.dp, y = 30.dp)
                    )
                    if (showTipDropdown) {
                        DealerTipDropdown(
                            presets = tipPresets,
                            myChips = state.myChips,
                            onTip = { chipCost ->
                                onAction(
                                    TableUiAction.SendDealerTip(
                                        state.activeDealerId, chipCost
                                    )
                                )
                                showTipDropdown = false
                                tipAnimations.add(System.currentTimeMillis() to chipCost)
                                soundManager?.playPokerChipsCollect()
                            },
                            onDismiss = { showTipDropdown = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 28.dp, y = 45.dp)
                        )
                    }
                }

                val lastActorVisualSlot =
                    state.lastActorSeatIndex?.let { seatIndexToVisualSlot[it] }
                if (showBetFly) {
                    val flyChipX = getDynamicSize(betFlyAmount).sdp
                    val flyChipY = 20.sdp
                    val actorIndex = lastActorVisualSlot ?: 0
                    val actorAnchor = seatAnchors[actorIndex]
                    val actorX = anchorToSceneX(actorAnchor)
                    val actorY =
                        if (actorIndex in topRowSlots) anchorToSceneYForTop(actorAnchor) else anchorToSceneY(
                            actorAnchor
                        )
                    val betStartDp = Offset(
                        actorX.value - flyChipX.value / 2, actorY.value - flyChipY.value / 2
                    )

                    val betEndDp = Offset(
                        sceneWidth.value / 2 - flyChipX.value,
                        sceneHeight.value / 2 - flyChipY.value
                    )
                    key("betFly") {
                        BetChipFly(
                            startDp = betStartDp,
                            endDp = betEndDp,
                            chipSize = flyChipY,
                            amount = betFlyAmount,
                            durationMs = 1_000,
                            onArrival = {
                                // Update the visible pot counter only once the
                                // chip animation has physically reached the center.
                                hapticsManager?.performChipImpact()
                                displayedPot += betFlyAmount
                                showBetFly = false
                            })
                    }
                }

                val winnerVisualSlot =
                    state.winnerSeatIndex?.let { seatIndexToVisualSlot[it] } ?: -1
                val isSettlement = state.isSettlementPhase
                val density = LocalDensity.current

                if (showWinPayoutFly && state.isSettlementPhase && state.winnerText != null && winnerVisualSlot in 0 until slotCount) {
                    val anchor = seatAnchors[winnerVisualSlot]
                    val ax = anchorToSceneX(anchor)
                    val ay =
                        if (winnerVisualSlot in topRowSlots) anchorToSceneYForTop(anchor) else anchorToSceneY(
                            anchor
                        )
                    val flyChipX = getDynamicSize(betFlyAmount).sdp
                    val flyChipY = 20.sdp
                    val payoutStartDp = Offset(
                        sceneWidth.value / 2 - flyChipX.value,
                        sceneHeight.value / 2 - flyChipY.value
                    )
                    val payoutEndDp = Offset(
                        ax.value - 18f, ay.value - 18f
                    )
                    key("winPayoutFly", state.handId ?: "settlement_${state.roundNumber}") {
                        BetChipFly(
                            startDp = payoutStartDp,
                            endDp = payoutEndDp,
                            chipSize = flyChipY,
                            amount = winPayoutFlyAmount,
                            durationMs = 1_000,
                            modifier = Modifier.zIndex(2.9f),
                            onArrival = {
                                hapticsManager?.performPayoutImpact()
                                displayedPot = 0L
                                showWinPayoutFly = false
                                showSettlementWinnerPanel = true
                            })
                    }
                }

                /*if (showWinBurst && state.winnerText != null) {
                    val anchor = seatAnchors.getOrNull(winnerVisualSlot.coerceIn(0, slotCount - 1)) ?: seatAnchors[0]
                    val ax = anchorToSceneX(anchor)
                    val ay = if (winnerVisualSlot in topRowSlots) anchorToSceneYForTop(anchor) else anchorToSceneY(anchor)
                    val winnerCenterDp = Offset(ax.value, ay.value)
                    val potCenterDp = Offset(sceneWidth.value / 2, sceneHeight.value / 2 - 12f)
                    val chipSize = 14.dp
                    key("winBurst") {
                        WinBurst(
                            potCenterDp = potCenterDp,
                            winnerCenterDp = winnerCenterDp,
                            chipSize = chipSize,
                            onComplete = { showWinBurst = false },
                            modifier = Modifier.fillMaxSize().zIndex(3f)
                        )
                    }
                }*/

                runningGiftFlights.toList().forEach { flight ->
                    val fromAnchor = seatAnchors.getOrNull(flight.fromVisualSlot) ?: return@forEach
                    val toAnchor = seatAnchors.getOrNull(flight.toVisualSlot) ?: return@forEach
                    val (fromX, fromY) = avatarCenterForSeat(flight.fromVisualSlot, fromAnchor)
                    val (toX, toY) = avatarCenterForSeat(flight.toVisualSlot, toAnchor)
                    key("giftFlight_${flight.key}") {
                        GiftFlightOverlay(
                            startDp = Offset(fromX.value - 18f, fromY.value - 18f),
                            endDp = Offset(toX.value - 18f, toY.value - 18f),
                            animationKey = flight.animationKey,
                            onComplete = { runningGiftFlights.remove(flight) },
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(4f)
                        )
                    }
                }

                // Dealer Tip Animation
                tipAnimations.toList().forEach { (time, chipCost) ->
                    val myVisualSlot = state.mySeatIndex?.let { seatIndexToVisualSlot[it] } ?: 0
                    val anchor = seatAnchors.getOrNull(myVisualSlot) ?: seatAnchors[0]
                    val ax = anchorToSceneX(anchor)
                    val ay =
                        if (myVisualSlot in topRowSlots) anchorToSceneYForTop(anchor) else anchorToSceneY(
                            anchor
                        )
                    val tipStartDp = Offset(ax.value - 18f, ay.value - 18f)

                    val dealerX = anchorToSceneX(dealerAnchor)
                    val dealerY = anchorToSceneYForTop(dealerAnchor)
                    val tipEndDp = Offset(dealerX.value, dealerY.value)

                    key("tipFly_$time") {
                        BetChipFly(
                            startDp = tipStartDp,
                            endDp = tipEndDp,
                            chipSize = 20.sdp,
                            amount = chipCost,
                            durationMs = 1500,
                            onArrival = {
                                tipAnimations.remove(time to chipCost)
                            },
                        )
                    }
                }

                val dealerIndex = (state.roundNumber - 1).mod(slotCount).coerceIn(0, slotCount - 1)

                seatAnchors.forEachIndexed { index, anchor ->
                    val px = anchorToSceneX(anchor)
                    val pyBase =
                        if (index in topRowSlots) anchorToSceneYForTop(anchor) else anchorToSceneY(
                            anchor
                        )
                    // Unify seat box anchoring: all seats are centered on their anchor.
                    // Seat 0 keeps the same visual location by shifting its scene anchor down by half the box size.
                    val py = if (index == 0) pyBase + seatBoxSize / 2 else pyBase
                    val player = seats.getOrNull(index) ?: return@forEachIndexed
                    val isMySeat = player.isMe
                    // Card fan placement is avatar-relative for all seats. Per-seat offsets live in SeatAnchors.kt.
                    val cardPlacement = if (isMySeat) {
                        MeSeatCardPlacement
                    } else {
                        cardPlacements.getOrElse(index) { MeSeatCardPlacement }
                    }
                    val cardSize = if (isMySeat) MeCardSizeDp else OtherCardSizeDp
                    // Seat box centered on anchor; square, 30% larger.
                    val boxOffsetX = px - seatBoxSize / 2
                    val boxOffsetY = py - seatBoxSize / 2

                    Box(
                        modifier = Modifier
                            .offset(boxOffsetX, boxOffsetY)
                            .size(seatBoxSize, seatBoxSize)
                            .zIndex(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (player.name == "Empty") {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = Color(0xFFFFC107),
                                modifier = Modifier.size(50.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.btn_join),
                                    contentDescription = "Empty seat",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(25.dp),
                                )
                            }
                        } else {
                            SeatSlotContent(
                                player = player,
                                index = index,
                                state = state,
                                anchor = anchor,
                                cardPlacement = cardPlacement,
                                cardSize = cardSize,
                                isDealing = isDealing,
                                arrivedSet = arrivedSet,
                                isSettlement = isSettlement,
                                showSettlementWinnerPanel = showSettlementWinnerPanel,
                                dealerIndex = dealerIndex,
                                lastActorVisualSlot = lastActorVisualSlot,
                                myUrgentTimerFlashOn = myUrgentTimerFlashOn,
                                effectiveRevealedSeatCards = effectiveRevealedSeatCards,
                                effectiveHandRankLabels = effectiveHandRankLabels,
                                showdownRevealPulseHandId = showdownRevealPulseHandId,
                                onAction = onAction,
                                onSeatProfileClick = onSeatProfileClick,
                                onGiftBadgeClick = onGiftBadgeClick,
                                onEmojiBadgeClick = onEmojiBadgeClick
                            )
                        }
                    }
                }

                // Edit anchor mode: draggable markers and Save / Cancel.
                if (isAnchorEditMode) {
                    val editingList = listOf(dealerAnchor) + seatAnchors
                    var anchorOffsetX by remember { mutableStateOf(List(editingList.size) { 0.dp }) }
                    var anchorOffsetY by remember { mutableStateOf(List(editingList.size) { 0.dp }) }
                    LaunchedEffect(isAnchorEditMode) {
                        if (isAnchorEditMode) {
                            anchorOffsetX = List(editingList.size) { 0.dp }
                            anchorOffsetY = List(editingList.size) { 0.dp }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(110f)
                            .background(Color.Black.copy(alpha = 0.3f))
                    ) {
                        editingList.forEachIndexed { i, anchor ->
                            val markerSize = 44.dp
                            val seatSlotIndex = i - 1
                            val anchorY = if (i == 0 || seatSlotIndex in topRowSlots) {
                                anchorToSceneYForTop(anchor)
                            } else {
                                anchorToSceneY(anchor)
                            }
                            Box(
                                modifier = Modifier
                                    .offset(
                                        x = anchorToSceneX(anchor) + anchorOffsetX[i] - markerSize / 2,
                                        y = anchorY + anchorOffsetY[i] - markerSize / 2
                                    )
                                    .size(markerSize)
                                    .background(Color.Yellow, MaterialTheme.shapes.small)
                                    .border(2.dp, Color.Red, MaterialTheme.shapes.small)
                                    .pointerInput(i) {
                                        detectDragGestures(
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val dx = with(density) { dragAmount.x.toDp() }
                                                val dy = with(density) { dragAmount.y.toDp() }
                                                anchorOffsetX = anchorOffsetX.toMutableList()
                                                    .apply { set(i, get(i) + dx) }
                                                anchorOffsetY = anchorOffsetY.toMutableList()
                                                    .apply { set(i, get(i) + dy) }
                                            })
                                    })
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                                .widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = "Drag the ${editingList.size} points, then Save",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val newAnchors = (0 until editingList.size).map { idx ->
                                            val a = editingList[idx]
                                            val newX =
                                                (a.x + anchorOffsetX[idx].value / tableWidthDp.value).coerceIn(
                                                    0f, 1f
                                                )
                                            val newY =
                                                (a.y + anchorOffsetY[idx].value / tableHeightDp.value).coerceIn(
                                                    0f, 1f
                                                )
                                            SeatAnchor(x = newX, y = newY, cardTilt = a.cardTilt)
                                        }
                                        onSaveAnchors(newAnchors)
                                    }, modifier = Modifier.weight(1f)
                                ) { Text("Save") }
                                OutlinedButton(
                                    onClick = onExitEditMode, modifier = Modifier.weight(1f)
                                ) { Text("Cancel") }
                                OutlinedButton(
                                    onClick = onResetAnchors, modifier = Modifier.weight(1f)
                                ) { Text("Reset") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DealerTipCapsule(
    onClick: () -> Unit = {}, onLongClick: () -> Unit = {}, modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = Color(0xFF121212),
        border = BorderStroke(1.dp, Color(0xFFF5F5F5)),
        modifier = modifier
            .width(64.sdp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TIP",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontFamily = montserrat,
                fontWeight = FontWeight.SemiBold
            )
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = Color(0xFF5BCB2F),
                border = BorderStroke(1.dp, Color(0xFF8CFF6A)),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+",
                        color = Color.White,
                        fontSize = 14.ssp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = montserrat
                    )
                }
            }
        }
    }
}

@Composable
private fun DealerTipDropdown(
    presets: List<TipPreset>,
    myChips: Long,
    onTip: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(64.sdp)
            .clip(RoundedCornerShape(bottomEnd = 8.sdp, bottomStart = 8.sdp))
            .background(Color(0xFF121212))
            .border(
                1.dp, Color(0xFFF5F5F5), RoundedCornerShape(bottomEnd = 8.sdp, bottomStart = 8.sdp)
            )
            .padding(top = 14.sdp), verticalArrangement = Arrangement.Center
    ) {
        presets.forEachIndexed { index, preset ->
            val canAfford = myChips >= preset.chipCost
            Surface(
                color = Color(0xFF121212),
                modifier = Modifier
                    .height(30.sdp)
                    .clickable(enabled = canAfford) { onTip(preset.chipCost) },
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 8.sdp, end = 4.dp, top = 4.dp, bottom = 4.dp
                            )
                    )
                    if (index != presets.lastIndex) {
                        HorizontalDivider(
                            color = Color(0x80FFFFFF),
                            thickness = 1.dp,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(3000L)
        onDismiss()
    }
}

// ── SeatSlotContent ───────────────────────────────────────────────────────────

/**
 * Renders the full content of a populated seat slot: card fans (normal + packed),
 * avatar with WinnerPanel / nameplate / hand-label, and the gift badge.
 * All z-ordering between cards and avatar is managed here via [cardPlacement].
 */

@Composable
fun ninePatchPainter(@DrawableRes resId: Int): Painter {
    val context = LocalContext.current

    return remember(resId) {
        val drawable = context.getDrawable(resId) as NinePatchDrawable

        object : Painter() {
            override val intrinsicSize = Size.Unspecified

            override fun DrawScope.onDraw() {
                drawIntoCanvas { canvas ->
                    drawable.setBounds(
                        0, 0, size.width.toInt(), size.height.toInt()
                    )
                    drawable.draw(canvas.nativeCanvas)
                }
            }
        }
    }
}

@Composable
private fun SeatSlotContent(
    player: PlayerUi,
    index: Int,
    state: TableUiState,
    anchor: SeatAnchor,
    cardPlacement: SeatCardPlacement,
    cardSize: Dp,
    isDealing: Boolean,
    arrivedSet: Set<Int>,
    isSettlement: Boolean,
    showSettlementWinnerPanel: Boolean,
    dealerIndex: Int?,
    lastActorVisualSlot: Int?,
    myUrgentTimerFlashOn: Boolean?,
    effectiveRevealedSeatCards: Map<Int, List<String>>,
    effectiveHandRankLabels: Map<Int, String>,
    showdownRevealPulseHandId: String?,
    onAction: (TableUiAction) -> Unit,
    onSeatProfileClick: (PlayerUi) -> Unit,
    onGiftBadgeClick: (PlayerUi) -> Unit,
    onEmojiBadgeClick: () -> Unit,
) {
    val isMySeat = player.isMe
    val scale = if (isMySeat) 1.4f else 1f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(scaleX = scale, scaleY = scale),
        contentAlignment = Alignment.Center
    ) {
        // Card placement is avatar-relative (center + offset) for every seat.
        // Layering remains configurable via SeatCardPlacement.avatarDrawsOnTopOfCards.
        val cardsOnTopForMe = isMySeat && !cardPlacement.avatarDrawsOnTopOfCards
        val cardsModifier = Modifier
            .align(Alignment.Center)
            .offset(x = cardPlacement.offsetX, y = cardPlacement.offsetY)
            .then(
                when {
                    cardPlacement.avatarDrawsOnTopOfCards -> Modifier.zIndex(0f)
                    cardsOnTopForMe -> Modifier.zIndex(1f)
                    else -> Modifier
                }
            )
        val avatarModifier = when {
            cardPlacement.avatarDrawsOnTopOfCards -> Modifier.zIndex(1f)
            cardsOnTopForMe -> Modifier.zIndex(0f)
            else -> Modifier
        }

        AnimatedVisibility(
            visible = !isDealing && !player.isPacked && index in arrivedSet,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut(animationSpec = tween(AnimationSpecs.durationAction)) + scaleOut(
                animationSpec = tween(
                    AnimationSpecs.durationAction, easing = AnimationSpecs.standardEasing
                ), targetScale = 0f
            ),
            modifier = cardsModifier
        ) {
            SeatCardsContent(
                player = player,
                state = state,
                revealedSeatCards = effectiveRevealedSeatCards,
                handRankLabelBySeat = effectiveHandRankLabels,
                anchor = anchor,
                placement = cardPlacement,
                index = index,
                showdownRevealPulseKey = showdownRevealPulseHandId,
                winnerSeatIndex = state.winnerSeatIndex,
                isSettlement = isSettlement,
                onAction = onAction,
                cardSize = cardSize
            )
        }
        AnimatedVisibility(
            visible = !isDealing && player.isPacked && index in arrivedSet,
            enter = fadeIn(),
            exit = fadeOut(animationSpec = tween(AnimationSpecs.durationAction)),
            modifier = cardsModifier
        ) {
            PackedSeatCardsContent(
                player = player,
                anchor = anchor,
                placement = cardPlacement,
                cardSize = cardSize,
                seatIndex = index
            )
        }
        // Parent Box centers avatar in the square; winner panel and nameplate aligned top/bottom.
        val showWinnerPanel =
            player.seatIndex >= 0 && player.seatIndex == state.winnerSeatIndex && isSettlement && showSettlementWinnerPanel
        val seatCardsReadyForTurnVisuals = !isDealing && index in arrivedSet
        val seatShowdownCards =
            player.seatIndex.takeIf { it >= 0 }?.let { effectiveRevealedSeatCards[it] }.orEmpty()
        val hasSeatShowdownCards = seatShowdownCards.size >= 3
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(avatarModifier)
                .graphicsLayer(scaleX = 1f, scaleY = 1f)
        ) {
            SeatAvatar(
                player = player,
                isDealing = !seatCardsReadyForTurnVisuals,
                seatIndex = index,
                phaseText = state.phaseText,
                isWinner = showWinnerPanel,
                isDealer = index == dealerIndex,
                lastActorSeatIndex = lastActorVisualSlot,
                moveTimeRemaining = if (player.isActive && seatCardsReadyForTurnVisuals) {
                    if (player.isMe) state.moveTimeRemaining else state.activePlayerTimeRemaining
                } else null,
                urgentTimerFlashOn = if (player.isMe && player.isActive) myUrgentTimerFlashOn else null,
                // Keep status inside avatar for bot seats (1..4); for me, it stays over cards.
                showStatusBarInAvatar = !isMySeat,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable(
                        enabled = player.seatIndex >= 0 && !player.isMe
                    ) {
                        onSeatProfileClick(player)
                    },
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-20).dp)
                    .then(if (isMySeat) Modifier.zIndex(2f) else Modifier)
            ) {
                if (!isMySeat) {
                    SeatNameplate(
                        player = player, isWinner = showWinnerPanel, bootValue = state.bootValue
                    )
                }
            }
        }
        if (isMySeat && seatCardsReadyForTurnVisuals && !player.isSeen && !hasSeatShowdownCards && !state.isShowdownRevealPhase) {
            val canTapSee = state.canSee && state.isConnectionLive
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(
                        x = cardPlacement.offsetX, y = cardPlacement.offsetY + 8.dp
                    )
                    .zIndex(SeatSlotSizes.SEE_BUTTON_Z), contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(shape = RoundedCornerShape(6.dp))
                        .background(Color(0xFF2ECD1D))
                        .border(1.dp, color = Color(0xFF9BFF3A), shape = RoundedCornerShape(6.dp))
                        .clickable(enabled = canTapSee) {
                            onAction(TableUiAction.SeeClicked)
                        }) {
                    OutlinedShadowText(
                        text = "See",
                        shadowColor = Color("#0E4104".toColorInt()),
                        fontSize = 14.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        val giftAlignment = when (index) {
            0 -> Alignment.CenterEnd
            1, 2 -> Alignment.CenterStart
            3 -> Alignment.CenterEnd
            4, 5 -> Alignment.CenterEnd
            else -> Alignment.CenterEnd
        }
        val giftOffsetModifier = when (index) {
            0 -> Modifier.offset(x = (-30).sdp, y = 2.sdp)
            1, 2 -> Modifier.offset(x = 20.sdp, y = 2.sdp)
            3, 4, 5 -> Modifier.offset(x = (-20).sdp, y = 2.sdp)
            else -> Modifier
        }

        if (isMySeat) {
            SeatEmojiBadge(
                onClick = onEmojiBadgeClick,
                modifier = Modifier
                    .align(giftAlignment)
                    .then(giftOffsetModifier)
            )
        } else {
            SeatGiftBadge(
                giftAnimationKey = player.activeGift?.animationKey,
                isAnimated = player.activeGift != null,
                onClick = { onGiftBadgeClick(player) },
                modifier = Modifier
                    .align(giftAlignment)
                    .then(giftOffsetModifier)
            )
        }

        if (!player.activeEmojiText.isNullOrEmpty()) {
            val alignment = when (index) {
                0 -> Alignment.TopCenter
                1, 2 -> Alignment.CenterEnd
                3, 4, 5 -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }

            Box(
                modifier = Modifier
                    .align(alignment)
                    .zIndex(100f)
            ) {
                if (player.isEmoji) {
                    val emojiRes = emojiDrawableResForKey(player.activeEmojiText)
                    Image(
                        painter = painterResource(id = emojiRes),
                        contentDescription = "Emoji",
                        modifier = Modifier.size(48.sdp)
                    )
                } else {
                    val bubbleShape = when (index) {
                        3, 4, 5 -> RoundedCornerShape(
                            topStart = 12.sdp,
                            topEnd = 12.sdp,
                            bottomEnd = 0.sdp,
                            bottomStart = 12.sdp
                        )

                        else -> RoundedCornerShape(
                            topStart = 12.sdp,
                            topEnd = 12.sdp,
                            bottomEnd = 12.sdp,
                            bottomStart = 0.sdp
                        )
                    }

                    Surface(
                        shape = bubbleShape,
                        color = Color.White,
                        border = BorderStroke(1.sdp, Color.Black),
                        modifier = Modifier.shadow(4.sdp, bubbleShape)
                    ) {
                        Text(
                            text = player.activeEmojiText ?: "Hello",
                            color = Color.Black,
                            fontFamily = montserrat,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 10.sdp, vertical = 6.sdp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatGiftBadge(
    giftAnimationKey: String?,
    isAnimated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = Color(0xFF121212),
        border = BorderStroke(1.sdp, Color(0xFFF5F5F5)),
        modifier = modifier
            .size(24.sdp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isAnimated) {
                val rawRes = giftRawResForKey(giftAnimationKey)
                val composition by rememberLottieComposition(rawRes?.let {
                    LottieCompositionSpec.RawRes(
                        it
                    )
                } ?: LottieCompositionSpec.RawRes(R.raw.boxing_gloves))
                val progress by animateLottieCompositionAsState(
                    composition = composition,
                    iterations = LottieConstants.IterateForever,
                    isPlaying = true
                )
                if (composition != null) {
                    LottieAnimation(
                        composition = composition,
                        progress = { progress },
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Image(
                        painter = painterResource(id = giftDrawableResForKey(giftAnimationKey)),
                        contentDescription = "Gift",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Image(
                    painter = painterResource(id = giftDrawableResForKey(giftAnimationKey)),
                    contentDescription = "Gift",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(10.sdp)
                )
            }
        }
    }
}

@Composable
private fun SeatEmojiBadge(
    onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = Color(0xFF121212),
        border = BorderStroke(1.sdp, Color(0xFFF5F5F5)),
        modifier = modifier
            .size(18.sdp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.icon_emoji),
                contentDescription = "Emoji",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(9.sdp)
            )
        }
    }
}

private fun emojiDrawableResForKey(emojiKey: String?): Int {
    return when (emojiKey?.trim()?.lowercase()) {
        "cry" -> R.drawable.cry
        "laugh" -> R.drawable.laugh
        "sleepy" -> R.drawable.sleepy
        "thinking" -> R.drawable.thinking
        "tongue" -> R.drawable.tongue
        else -> R.drawable.icon_emoji
    }
}

private fun giftDrawableResForKey(animationKey: String?): Int {
    return when (animationKey?.trim()?.lowercase()) {
        "poop" -> R.drawable.d1
        "bucket_water" -> R.drawable.d2
        "paint_spray" -> R.drawable.d3
        "knife" -> R.drawable.d4
        "chain_saw" -> R.drawable.d5
        "boxing_gloves", "dog" -> R.drawable.d6
        else -> R.drawable.icon_gift
    }
}

private fun giftRawResForKey(animationKey: String?): Int? {
    return when (animationKey?.trim()?.lowercase()) {
        "poop" -> R.raw.poop
        "bucket_water" -> R.raw.bucket_water
        "paint_spray" -> R.raw.paint_spray
        "knife" -> R.raw.knife
        "chain_saw" -> R.raw.chain_saw
        "boxing_gloves", "dog" -> R.raw.boxing_gloves
        else -> null
    }
}

@Composable
private fun GiftFlightOverlay(
    startDp: Offset,
    endDp: Offset,
    animationKey: String?,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flightProgress = remember { Animatable(0f) }
    var isPlayingAtDestination by remember { mutableStateOf(false) }

    val rawRes = giftRawResForKey(animationKey)
    val composition by rememberLottieComposition(rawRes?.let { LottieCompositionSpec.RawRes(it) }
        ?: LottieCompositionSpec.RawRes(R.raw.boxing_gloves))

    val lottieState = animateLottieCompositionAsState(
        composition = composition,
        iterations = 1,
        isPlaying = isPlayingAtDestination,
        restartOnPlay = false
    )

    LaunchedEffect(startDp, endDp, animationKey) {
        flightProgress.snapTo(0f)
        flightProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = AnimationSpecs.standardEasing)
        )
        if (rawRes != null) {
            isPlayingAtDestination = true
        } else {
            delay(1000)
            onComplete()
        }
    }

    LaunchedEffect(lottieState.isAtEnd, isPlayingAtDestination) {
        if (isPlayingAtDestination && lottieState.isAtEnd) {
            delay(200)
            onComplete()
        }
    }

    val p = flightProgress.value
    val x = startDp.x + (endDp.x - startDp.x) * p
    val arcLift =
        if (!isPlayingAtDestination) -32f * (1f - ((p * 2f) - 1f) * ((p * 2f) - 1f)) else 0f
    val y = startDp.y + (endDp.y - startDp.y) * p + arcLift
    val scale = if (!isPlayingAtDestination) {
        0.88f + (0.24f * (1f - kotlin.math.abs((p * 2f) - 1f)))
    } else 1.15f

    Box(
        modifier = modifier, contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = x.dp, y = y.dp)
                .size(102.sdp)
                .graphicsLayer(scaleX = scale, scaleY = scale)
        ) {
            if (composition != null) {
                LottieAnimation(
                    composition = composition,
                    progress = { if (isPlayingAtDestination) lottieState.progress else 0f },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = giftDrawableResForKey(animationKey)),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun SeatCardsContent(
    player: PlayerUi,
    state: TableUiState,
    revealedSeatCards: Map<Int, List<String>>,
    handRankLabelBySeat: Map<Int, String>,
    anchor: SeatAnchor,
    placement: SeatCardPlacement,
    index: Int,
    showdownRevealPulseKey: String?,
    winnerSeatIndex: Int?,
    isSettlement: Boolean,
    onAction: (TableUiAction) -> Unit,
    cardSize: Dp = OtherCardSizeDp
) {
    Box(
        modifier = Modifier.padding(top = SeatSlotSizes.CARD_TOP_PADDING),
        contentAlignment = Alignment.Center
    ) {
        val spread = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            spread.snapTo(0f)
            spread.animateTo(1f, tween(durationMillis = AnimationSpecs.durationCardFanSpread))
        }
        val showdownCards =
            player.seatIndex.takeIf { it >= 0 }?.let { revealedSeatCards[it] }.orEmpty()
        val showdownLabel = player.seatIndex.takeIf { it >= 0 }?.let { handRankLabelBySeat[it] }
        val hasShowdownCards = showdownCards.size >= 3
        val revealPulseScale = remember { Animatable(1f) }
        LaunchedEffect(showdownRevealPulseKey, hasShowdownCards) {
            if (!showdownRevealPulseKey.isNullOrBlank() && hasShowdownCards) {
                revealPulseScale.snapTo(1f)
                revealPulseScale.animateTo(
                    1.07f, tween(durationMillis = AnimationSpecs.durationMicro)
                )
                revealPulseScale.animateTo(
                    1f, tween(durationMillis = AnimationSpecs.durationCardFlip)
                )
            }
        }
        val faceUp = when {
            hasShowdownCards -> true
            // Do not reveal opponents unless the server explicitly sends revealed cards.
            // Me can still see my own cards after SEE.
            player.isMe -> player.isSeen || player.handLabels.size >= 3
            else -> false
        }
        val labels = when {
            hasShowdownCards -> showdownCards
            faceUp && player.handLabels.size >= 3 -> player.handLabels
            else -> emptyList()
        }
        Box(
            modifier = Modifier.graphicsLayer(
                scaleX = revealPulseScale.value, scaleY = revealPulseScale.value
            ), contentAlignment = Alignment.Center
        ) {
            CardFan(
                faceUp = faceUp,
                labels = labels,
                tilt = placement.fanRotationDeg,
                size = cardSize,
                spread = spread.value,
                botFanStyle = true,
                skipFlipScaleAnimation = player.isMe,
                wildJokerRanks = state.wildJokerRanks
            )
//            CardStatusOverlay(player = player)
        }
        val labelToShow = when {
            hasShowdownCards && !showdownLabel.isNullOrBlank() && !player.isPacked -> showdownLabel
            player.isMe && state.myHandLabel != null && !player.isPacked && !hasShowdownCards -> state.myHandLabel
            else -> null
        }

        labelToShow?.let { label ->
            Box(
                modifier = Modifier.align(if (player.isMe) Alignment.BottomCenter else Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = TeenPattiPalette.maroon.copy(alpha = 0.92f),
                    border = BorderStroke(1.sdp, TeenPattiPalette.goldLight)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = montserrat,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WinnerPanel(
    winnerName: String, winnerLabel: String?, modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = TeenPattiPalette.maroon,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Winner",
                style = MaterialTheme.typography.labelMedium,
                color = TeenPattiPalette.neonBlue
            )
            Text(
                text = winnerName, style = MaterialTheme.typography.titleSmall, color = Color.White
            )
            if (winnerLabel != null) {
                Text(
                    text = winnerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TeenPattiPalette.goldLight
                )
            }
        }
    }
}

@Composable
private fun PackedSeatCardsContent(
    player: PlayerUi,
    anchor: SeatAnchor,
    placement: SeatCardPlacement,
    cardSize: Dp = OtherCardSizeDp,
    seatIndex: Int = 0
) {
    Box(
        modifier = Modifier.padding(top = SeatSlotSizes.CARD_TOP_PADDING),
        contentAlignment = Alignment.Center
    ) {
        val spread = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            spread.snapTo(0f)
            spread.animateTo(1f, tween(durationMillis = AnimationSpecs.durationCardFanSpread))
        }
        CardFan(
            faceUp = false,
            labels = emptyList(),
            tilt = placement.fanRotationDeg,
            size = cardSize,
            spread = spread.value,
            botFanStyle = true,
            skipFlipScaleAnimation = seatIndex == 0
        )
//        CardStatusOverlay(player = player)
    }
}

@Composable
private fun CardStatusOverlay(player: PlayerUi) {
    val status = when {
        player.isPacked -> "PACKED"
        player.isSeen -> "SEEN"
        else -> "BLIND"
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = TeenPattiPalette.maroon.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, TeenPattiPalette.goldLight.copy(alpha = 0.8f))
        ) {
            Text(
                text = "YOU",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Table scene (portrait)", widthDp = 360)
@Composable
private fun PortraitTableScenePreview() {
    TeenpattiTheme {
        PortraitTableScene(
            state = TableUiState(
                phaseText = "BETTING",
                pot = 100_000L,
                bootValue = 20_000L,
                roundNumber = 1,
                players = listOf(
                    PlayerUi(
                        "You",
                        341_000,
                        isPacked = false,
                        isSeen = true,
                        currentBet = 20_000,
                        isActive = true,
                        isMe = true,
                        handLabels = listOf("9S", "4H", "7C")
                    ), PlayerUi(
                        "Rohit",
                        250_000,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 20_000,
                        isActive = false,
                        isMe = false,
                        handLabels = listOf("?", "?", "?")
                    ), PlayerUi(
                        "Guest",
                        180_000,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 20_000,
                        isActive = false,
                        isMe = false,
                        handLabels = listOf("?", "?", "?")
                    ), PlayerUi(
                        "Baba",
                        200_000,
                        isPacked = true,
                        isSeen = false,
                        currentBet = 0,
                        isActive = false,
                        isMe = false,
                        handLabels = emptyList()
                    ), PlayerUi(
                        "Op",
                        150_000,
                        isPacked = false,
                        isSeen = false,
                        currentBet = 0,
                        isActive = false,
                        isMe = false,
                        handLabels = listOf("?", "?", "?")
                    )
                ),
                myHandLabel = "High Card",
                activePlayerName = "You",
                callAmount = 20_000L,
                minRaiseAmount = 40_000L,
                maxRaiseAmount = 500_000L
            ),
            onAction = {},
            tipPresets = listOf(TipPreset("10", 10L), TipPreset("50", 50L), TipPreset("100", 100L))
        )
    }
}
