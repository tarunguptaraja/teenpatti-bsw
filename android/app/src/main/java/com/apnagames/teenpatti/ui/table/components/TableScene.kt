package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset as GeometryOffset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import androidx.compose.ui.zIndex
import com.apnagames.teenpatti.presentation.table.PlayerUi
import com.apnagames.teenpatti.presentation.table.TableUiAction
import com.apnagames.teenpatti.presentation.table.TableUiState
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme
import kotlinx.coroutines.delay

@Composable
fun TableScene(
    state: TableUiState,
    onAction: (TableUiAction) -> Unit,
    modifier: Modifier = Modifier,
    soundManager: GameSoundManager? = null
) {
    BoxWithConstraints(modifier = modifier) {
        TableBackground()
        TableFeltLayer()

        val sceneWidth = maxWidth
        val sceneHeight = maxHeight
        val seats = state.players + List((5 - state.players.size).coerceAtLeast(0)) {
            PlayerUi(
                name = "Empty",
                chips = 0,
                isPacked = false,
                isSeen = false,
                currentBet = 0,
                isActive = false,
                isMe = false,
                handLabels = emptyList()
            )
        }

        val minDim = if (sceneWidth < sceneHeight) sceneWidth else sceneHeight
        val contentScale = (minDim / 720.dp).coerceIn(0.8f, 1.05f)
        val isDealing = state.phaseText == "DEALING"
        var staggerRevealIndex by remember { mutableStateOf(-1) }
        val arrivedForSeat = remember { mutableStateListOf(false, false, false, false, false) }

        LaunchedEffect(state.phaseText) {
            if (state.phaseText == "BETTING" && state.players.any { it.handLabels.size == 3 }) {
                staggerRevealIndex = -1
                arrivedForSeat.indices.forEach { arrivedForSeat[it] = false }
                for (i in 0 until 5) {
                    delay(120)
                    staggerRevealIndex = i
                }
            } else {
                staggerRevealIndex = -1
                arrivedForSeat.indices.forEach { arrivedForSeat[it] = false }
            }
        }

        val cardFlyW = 52.dp
        val cardFlyH = 72.dp
        val startDp = Offset(
            (sceneWidth / 2 - cardFlyW / 2).value,
            (sceneHeight / 2 - cardFlyH / 2).value
        )
        val seatBoxWidth = 110.dp
        val seatBoxHeight = 250.dp
        var previousPot by remember { mutableStateOf(state.pot) }
        var showBetFly by remember { mutableStateOf(false) }
        var betFlyAmount by remember { mutableStateOf(0L) }
        val potScale = remember { Animatable(1f) }
        var showWinBurst by remember { mutableStateOf(false) }
        var showConfetti by remember { mutableStateOf(false) }

        LaunchedEffect(state.pot) {
            if (state.phaseText == "BETTING" && state.pot > previousPot && previousPot >= 0) {
                showBetFly = true
                betFlyAmount = state.pot - previousPot
                soundManager?.playChip()
                if (betFlyAmount >= 2000) soundManager?.playPotBig()
                potScale.snapTo(1f)
                potScale.animateTo(1.08f, tween(durationMillis = 140, easing = AnimationSpecs.standardEasing))
                potScale.animateTo(1f, tween(durationMillis = 140, easing = AnimationSpecs.standardEasing))
            }
            previousPot = state.pot
        }
        LaunchedEffect(state.phaseText) {
            if (state.phaseText == "SETTLEMENT") {
                if (state.winnerText != null) {
                    showWinBurst = true
                    soundManager?.playWin()
                }
                showConfetti = true
            }
            if (state.phaseText != "SETTLEMENT") {
                showWinBurst = false
                showConfetti = false
            }
        }
        LaunchedEffect(staggerRevealIndex) {
            if (state.phaseText == "BETTING" && staggerRevealIndex in 0..4) soundManager?.playDeal()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(scaleX = contentScale, scaleY = contentScale),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                FiveSeatAnchors.forEachIndexed { flyIndex, anchor ->
                    val pxValue = sceneWidth.value * anchor.x
                    val pyValue = sceneHeight.value * anchor.y
                    val boxOffsetYValue = if (anchor.y > 0.5f) pyValue - seatBoxHeight.value else pyValue
                    val endDp = Offset(
                        pxValue - cardFlyW.value / 2,
                        boxOffsetYValue + seatBoxHeight.value / 2 - cardFlyH.value / 2
                    )
                    if (staggerRevealIndex >= flyIndex && !arrivedForSeat.getOrElse(flyIndex) { false }) {
                        key(flyIndex) {
                            DealCardFly(
                                startDp = startDp,
                                endDp = endDp,
                                cardWidth = cardFlyW,
                                cardHeight = cardFlyH,
                                onArrival = { if (flyIndex in arrivedForSeat.indices) arrivedForSeat[flyIndex] = true }
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp)
                        .shadow(8.dp, MaterialTheme.shapes.medium)
                        .graphicsLayer(scaleX = potScale.value, scaleY = potScale.value)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ChipStack(count = (state.pot / 500).toInt().coerceAtLeast(1))
                        AnimatedContent(
                            targetState = state.pot,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(AnimationSpecs.durationMicro)) + slideInVertically { -it / 4 })
                                    .togetherWith(fadeOut(animationSpec = tween(AnimationSpecs.durationMicro)) + slideOutVertically { it / 4 })
                            },
                            label = "potCounter"
                        ) { pot ->
                            Text(
                                text = "Pot: $pot",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                if (showBetFly) {
                    val chipSize = 32.dp
                    val flyChipSize = chipSize * 3f
                    val actorIndex = (state.lastActorSeatIndex ?: 0).coerceIn(0, 4)
                    val actorAnchor = FiveSeatAnchors[actorIndex]
                    val actorX = sceneWidth.value * actorAnchor.x
                    val actorY = sceneHeight.value * actorAnchor.y
                    val betStartDp = Offset(
                        actorX - flyChipSize.value / 2,
                        actorY - flyChipSize.value / 2
                    )
                    val betEndDp = Offset(
                        sceneWidth.value / 2 - flyChipSize.value / 2,
                        sceneHeight.value / 2 - flyChipSize.value / 2
                    )
                    key("betFly") {
                        BetChipFly(
                            startDp = betStartDp,
                            endDp = betEndDp,
                            chipSize = flyChipSize,
                            amount = betFlyAmount,
                            durationMs = 1_500,
                            onArrival = { showBetFly = false }
                        )
                    }
                }

                val winnerIndex = state.winnerSeatIndex ?: -1
                val isSettlement = state.phaseText == "SETTLEMENT"
                val density = LocalDensity.current

                if (isSettlement) {
                    Box(modifier = Modifier.fillMaxSize().zIndex(2.4f)) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Color.Black.copy(alpha = 0.5f))
                            if (winnerIndex in 0..4) {
                                val anchor = FiveSeatAnchors[winnerIndex]
                                val wx = size.width * anchor.x
                                val pyVal = size.height * anchor.y
                                val seatBoxPx = with(density) { seatBoxHeight.toPx() }
                                val wy = if (anchor.y > 0.5f) pyVal - seatBoxPx / 2 else pyVal + seatBoxPx / 2
                                val r = maxOf(size.width, size.height) * 0.45f
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
                                        center = GeometryOffset(wx, wy),
                                        radius = r
                                    )
                                )
                            }
                        }
                    }
                }

                if (showWinBurst && state.winnerText != null) {
                    val anchor = FiveSeatAnchors.getOrNull(winnerIndex.coerceIn(0, 4)) ?: FiveSeatAnchors[0]
                    val pyVal = sceneHeight.value * anchor.y
                    val winnerCenterDp = Offset(
                        sceneWidth.value * anchor.x,
                        if (anchor.y > 0.5f) pyVal - seatBoxHeight.value / 2 else pyVal + seatBoxHeight.value / 2
                    )
                    val potCenterDp = Offset(sceneWidth.value / 2, 20f + 32f)
                    val chipSize = 28.dp
                    key("winBurst") {
                        WinBurst(
                            potCenterDp = potCenterDp,
                            winnerCenterDp = winnerCenterDp,
                            chipSize = chipSize,
                            onComplete = { showWinBurst = false },
                            modifier = Modifier.fillMaxSize().zIndex(3f)
                        )
                    }
                }

                if (showConfetti) {
                    key("confetti") {
                        ConfettiOverlay(
                            onComplete = { showConfetti = false },
                            modifier = Modifier.fillMaxSize().zIndex(3.5f)
                        )
                    }
                }

                if (isDealing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .zIndex(2f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.padding(bottom = 8.dp)) {
                                CardBack(modifier = Modifier.size(48.dp, 64.dp))
                            }
                            Text(
                                text = "Dealing…",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                val turnText = if (state.activePlayerName.equals("You", ignoreCase = true)) {
                    "Your turn"
                } else {
                    "Waiting for ${state.activePlayerName}…"
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(8.dp),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 2.dp
                ) {
                    Text(
                        text = turnText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                val dealerIndex = (state.roundNumber - 1).mod(5).coerceIn(0, 4)
                FiveSeatAnchors.forEachIndexed { index, anchor ->
                    val px = sceneWidth * anchor.x
                    val py = sceneHeight * anchor.y
                    val player = seats.getOrNull(index) ?: return@forEachIndexed
                    val seatAlignment = if (anchor.y > 0.5f) Alignment.BottomCenter else Alignment.TopCenter
                    val boxOffsetY = if (anchor.y > 0.5f) py - seatBoxHeight else py

                    Box(
                        modifier = Modifier
                            .offset(px - seatBoxWidth / 2, boxOffsetY)
                            .size(seatBoxWidth, seatBoxHeight)
                            .shadow(6.dp, MaterialTheme.shapes.medium)
                            .zIndex(1f),
                        contentAlignment = seatAlignment
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SeatWidget(
                                player = player,
                                isDealing = isDealing,
                                seatIndex = index,
                                phaseText = state.phaseText,
                                isWinner = index == winnerIndex && isSettlement,
                                isDealer = index == dealerIndex,
                                lastActorSeatIndex = state.lastActorSeatIndex,
                                moveTimeRemaining = if (player.isActive) (if (player.isMe) state.moveTimeRemaining else state.activePlayerTimeRemaining) else null
                            )

                            AnimatedVisibility(
                                visible = !isDealing && !player.isPacked && arrivedForSeat.getOrElse(index) { false },
                                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                                exit = fadeOut(animationSpec = tween(AnimationSpecs.durationAction)) + scaleOut(
                                    animationSpec = tween(AnimationSpecs.durationAction, easing = AnimationSpecs.standardEasing),
                                    targetScale = 0f
                                )
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .then(
                                                if (index == winnerIndex && isSettlement)
                                                    Modifier.border(3.dp, TeenPattiPalette.goldLight, MaterialTheme.shapes.medium)
                                                else Modifier
                                            )
                                    ) {
                                        val spread = remember { Animatable(0f) }
                                        LaunchedEffect(Unit) {
                                            spread.snapTo(0f)
                                            spread.animateTo(1f, tween(durationMillis = 260))
                                        }
                                        val isRevealPhase = state.phaseText == "SHOWDOWN" || state.phaseText == "SETTLEMENT"
                                        val faceUp = when {
                                            player.isMe -> player.isSeen || isRevealPhase
                                            else -> isRevealPhase && !player.isPacked
                                        }
                                        val labels = if (faceUp && player.handLabels.size >= 3) player.handLabels else emptyList()
                                        CardFan(
                                            faceUp = faceUp,
                                            labels = labels,
                                            tilt = anchor.cardTilt,
                                            size = 72.dp,
                                            spread = spread.value,
                                            botFanStyle = true,
                                            skipFlipScaleAnimation = index == 0,
                                            wildJokerRanks = state.wildJokerRanks
                                        )
                                        CardStatusOverlay(player = player)
                                        if (player.isMe && !player.isSeen) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.28f))
                                                    .clickable(enabled = state.canSee) { onAction(TableUiAction.SeeClicked) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = MaterialTheme.shapes.medium,
                                                    color = if (state.canSee) TeenPattiPalette.emeraldGreen else TeenPattiPalette.maroon.copy(alpha = 0.75f)
                                                ) {
                                                    Text(
                                                        text = "SEE",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (player.isMe && state.myHandLabel != null) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = TeenPattiPalette.maroon.copy(alpha = 0.9f),
                                            border = BorderStroke(1.dp, TeenPattiPalette.goldLight)
                                        ) {
                                            Text(
                                                text = state.myHandLabel!!,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TeenPattiPalette.goldLight,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardStatusOverlay(player: PlayerUi) {
    val status = when {
        player.isPacked -> "PACKED"
        player.isSeen -> "SEEN"
        else -> "BLIND"
    }
    val text = if (player.isMe) "YOU • $status" else status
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
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Table scene (landscape)")
@Composable
private fun TableScenePreview() {
    TeenpattiTheme {
        TableScene(
            state = TableUiState(
                phaseText = "BETTING",
                pot = 100_000L,
                bootValue = 20_000L,
                roundNumber = 1,
                players = listOf(
                    PlayerUi("You", 341_000, false, true, 20_000, true, true, listOf("9S", "4H", "7C")),
                    PlayerUi("Rohit", 250_000, false, false, 20_000, false, false, listOf("?", "?", "?")),
                    PlayerUi("Guest", 180_000, false, false, 20_000, false, false, listOf("?", "?", "?")),
                    PlayerUi("Baba", 200_000, true, false, 0, false, false, emptyList()),
                    PlayerUi("Op", 150_000, false, false, 0, false, false, listOf("?", "?", "?"))
                ),
                myHandLabel = "High Card",
                activePlayerName = "You",
                callAmount = 20_000L,
                minRaiseAmount = 40_000L,
                maxRaiseAmount = 500_000L
            ),
            onAction = {}
        )
    }
}
