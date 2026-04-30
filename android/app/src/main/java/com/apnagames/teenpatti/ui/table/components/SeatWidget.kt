package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.presentation.table.PlayerUi
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.delay
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

private fun formatChipAmount(amount: Long): String = "%,d".format(amount)

// ── Size constants for the avatar stack ──────────────────────────────────────

private object SeatSizes {
    val PLACEHOLDER = 84.dp
    val WINNER_OUTER_GLOW = 77.dp
    val JUST_ACTED_RING = 81.dp
    val RING_DIAMETER = 63.dp
    val AVATAR_DIAMETER = 58.dp
    val SPINNER_DIAMETER = 68.dp
    val THINKING_DOT = 4.dp
    val DEALER_ICON = 22.dp
    val CROWN_ICON = 27.dp
    val WINNER_BADGE_OFFSET = (-28).dp
}

// ── SeatWidget ────────────────────────────────────────────────────────────────

@Composable
fun SeatWidget(
    player: PlayerUi,
    isDealing: Boolean,
    seatIndex: Int,
    phaseText: String = "BETTING",
    isWinner: Boolean = false,
    isDealer: Boolean = false,
    lastActorSeatIndex: Int? = null,
    moveTimeRemaining: Int? = null,
    bootValue: Long? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SeatAvatar(
            player = player,
            isDealing = isDealing,
            seatIndex = seatIndex,
            phaseText = phaseText,
            isWinner = isWinner,
            isDealer = isDealer,
            lastActorSeatIndex = lastActorSeatIndex,
            moveTimeRemaining = moveTimeRemaining,
            showStatusBarInAvatar = false
        )
        SeatNameplate(
            player = player, isWinner = isWinner, bootValue = bootValue, modifier = Modifier
        )
    }
}

// ── SeatAvatar ────────────────────────────────────────────────────────────────

@Composable
fun SeatAvatar(
    player: PlayerUi,
    isDealing: Boolean,
    seatIndex: Int,
    phaseText: String = "BETTING",
    isWinner: Boolean = false,
    isDealer: Boolean = false,
    lastActorSeatIndex: Int? = null,
    moveTimeRemaining: Int? = null,
    urgentTimerFlashOn: Boolean? = null,
    showStatusBarInAvatar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val avatarRes = avatarResForPlayer(player.id, player.avatarKey)
    val isShowdown = phaseText == "SHOWDOWN" || phaseText == "SETTLEMENT"
    val isUrgentMyTimer = player.isMe && moveTimeRemaining in 1..5

    val ringPulse by rememberInfiniteTransition(label = "activeRingPulse").animateFloat(
        initialValue = 0.98f, targetValue = 1.03f, animationSpec = infiniteRepeatable(
            animation = tween(700), repeatMode = RepeatMode.Reverse
        ), label = "ringPulse"
    )
    val ringScale = when {
        isWinner -> 1f
        isUrgentMyTimer -> if (urgentTimerFlashOn == true) 1.06f else 1.0f
        player.isActive && !isDealing -> ringPulse
        else -> 1f
    }
    val ringColor = when {
        isWinner -> TeenPattiPalette.neonBlue
        isUrgentMyTimer && urgentTimerFlashOn == true -> Color(0xFFFF6B6B)
        isUrgentMyTimer -> Color(0xFF8B0000)
        isShowdown -> TeenPattiPalette.goldLight
        player.isSeen -> TeenPattiPalette.goldAccent
        else -> TeenPattiPalette.goldLight
    }
    val ringStroke = when {
        isWinner -> 6.dp
        player.isSeen -> 5.dp
        else -> 4.dp
    }
    val neonAlpha by rememberInfiniteTransition(label = "seatGlow").animateFloat(
        initialValue = 0.4f, targetValue = 1f, animationSpec = infiniteRepeatable(
            animation = tween(800), repeatMode = RepeatMode.Reverse
        ), label = "neonAlpha"
    )
    val justActedGlow = remember { Animatable(0f) }
    var previousActor by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(lastActorSeatIndex) {
        if (lastActorSeatIndex == seatIndex) {
            if (previousActor != seatIndex) {
                previousActor = seatIndex
                justActedGlow.snapTo(1f)
                justActedGlow.animateTo(
                    0f, tween(durationMillis = 300, easing = AnimationSpecs.standardEasing)
                )
            }
        } else {
            previousActor = lastActorSeatIndex
        }
    }

    Box(
        modifier = modifier.size(SeatSizes.PLACEHOLDER), contentAlignment = Alignment.Center
    ) {
        AvatarRings(
            isWinner = isWinner,
            justActedGlowValue = justActedGlow.value,
            isActive = player.isActive,
            isDealing = isDealing,
            ringColor = ringColor,
            ringStrokeWidth = ringStroke,
            ringScale = ringScale,
            neonAlpha = neonAlpha
        )
        AvatarImage(
            player = player, avatarRes = avatarRes, showStatusBarInAvatar = showStatusBarInAvatar
        )
        AvatarTimer(
            isActive = player.isActive,
            isDealing = isDealing,
            moveTimeRemaining = moveTimeRemaining,
            isUrgentMyTimer = isUrgentMyTimer,
            urgentTimerFlashOn = urgentTimerFlashOn
        )
        AvatarDecorations(
            isDealer = isDealer, isWinner = isWinner
        )
    }
}

// ── Private sub-composables ──────────────────────────────────────────────────

/** Renders all glow/ring layers that surround the avatar circle. */
@Composable
private fun AvatarRings(
    isWinner: Boolean,
    justActedGlowValue: Float,
    isActive: Boolean,
    isDealing: Boolean,
    ringColor: Color,
    ringStrokeWidth: Dp,
    ringScale: Float,
    neonAlpha: Float,
) {
    if (isWinner) {
        Box(
            modifier = Modifier
                .size(SeatSizes.WINNER_OUTER_GLOW)
                .drawBehind {
                    val strokePx = 6.dp.toPx()
                    drawCircle(
                        color = TeenPattiPalette.neonBlue.copy(alpha = neonAlpha * 0.9f),
                        style = Stroke(width = strokePx)
                    )
                    drawCircle(
                        color = TeenPattiPalette.neonBlueDim.copy(alpha = neonAlpha * 0.5f),
                        style = Stroke(width = strokePx * 2f)
                    )
                })
    }
    if (justActedGlowValue > 0.01f) {
        Box(
            modifier = Modifier
                .size(SeatSizes.JUST_ACTED_RING)
                .drawBehind {
                    drawCircle(
                        color = TeenPattiPalette.goldLight.copy(alpha = justActedGlowValue * 0.6f),
                        style = Stroke(width = 6.dp.toPx())
                    )
                })
    }
    if (isActive && !isDealing && !isWinner) {
        Box(
            modifier = Modifier
                .size(SeatSizes.RING_DIAMETER)
                .graphicsLayer(scaleX = ringScale, scaleY = ringScale)
                .drawBehind {
                    drawCircle(
                        color = ringColor, style = Stroke(width = ringStrokeWidth.toPx())
                    )
                })
    }
    if (isWinner) {
        Box(
            modifier = Modifier
                .size(SeatSizes.RING_DIAMETER)
                .drawBehind {
                    drawCircle(
                        color = TeenPattiPalette.neonBlue.copy(alpha = 0.7f),
                        style = Stroke(width = ringStrokeWidth.toPx())
                    )
                })
    }
}

/** Renders the circular avatar photo with an optional status badge at the bottom. */
@Composable
private fun AvatarImage(
    player: PlayerUi,
    avatarRes: Int,
    showStatusBarInAvatar: Boolean,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (player.isSeen) 2.5.dp else 2.dp,
            if (player.isSeen) TeenPattiPalette.goldAccent else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .size(SeatSizes.AVATAR_DIAMETER)
            .graphicsLayer(scaleX = 1f, scaleY = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = avatarRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = 1.2f, scaleY = 1.2f)
                    .clip(CircleShape)
            )
            if (showStatusBarInAvatar) {
                SeatStatusBadge(player = player, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

/**
 * Renders the turn timer:
 * - Pie canvas when [moveTimeRemaining] is not null (server is sending countdown data).
 * - CircularProgressIndicator + thinking dots when the player is active but no timer data yet.
 */
@Composable
private fun BoxScope.AvatarTimer(
    isActive: Boolean,
    isDealing: Boolean,
    moveTimeRemaining: Int?,
    isUrgentMyTimer: Boolean,
    urgentTimerFlashOn: Boolean?,
) {
    if (moveTimeRemaining != null) {
        var totalSeconds by remember { mutableStateOf(7) }
        var wasNull by remember { mutableStateOf(true) }
        var startTimeMillis by remember { mutableStateOf(0L) }
        var smoothProgress by remember { mutableStateOf(0f) }
        var isTimerVisible by remember { mutableStateOf(false) }
        LaunchedEffect(moveTimeRemaining) {
            if (moveTimeRemaining == null) {
                wasNull = true
                isTimerVisible = false
                return@LaunchedEffect
            }
            val timerDelayMs = 1000L
            if (wasNull) {
                totalSeconds = moveTimeRemaining
                startTimeMillis = System.currentTimeMillis() + timerDelayMs
                wasNull = false
                isTimerVisible = false
                smoothProgress = 0f
            }
            val totalMovesSecs = maxOf(0.1f, totalSeconds - (timerDelayMs / 1000f))
            val start = startTimeMillis
            while (true) {
                val elapsedSec = (System.currentTimeMillis() - start) / 1000f
                if (elapsedSec >= 0f) {
                    isTimerVisible = true
                }
                val p = if (elapsedSec < 0f) 0f else (elapsedSec / totalMovesSecs).coerceIn(0f, 1f)
                smoothProgress = p
                if (p >= 1f) break
                delay(50)
            }
        }
        val timerGreen = Color(0xFF2E7D32).copy(alpha = 0.75f)
        val timerRedDark = Color(0xFF8B0000).copy(alpha = 0.78f)
        val timerRedLight = Color(0xFFFF6B6B).copy(alpha = 0.78f)
        val timerFill = if (isUrgentMyTimer) {
            val flashOn = urgentTimerFlashOn ?: (((System.currentTimeMillis() / 500L) % 2L) == 0L)
            if (flashOn) timerRedDark else timerRedLight
        } else {
            timerGreen
        }
        if (isTimerVisible) {
            Canvas(modifier = Modifier.size(SeatSizes.AVATAR_DIAMETER)) {
                val radius = minOf(size.minDimension) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = Color.Black.copy(alpha = 0.18f), radius = radius)
                drawArc(
                    color = timerFill,
                    startAngle = 90f,
                    sweepAngle = (1f - smoothProgress) * 360f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2)
                )
                drawCircle(
                    color = if (isUrgentMyTimer) {
                        (if (urgentTimerFlashOn == true) timerRedLight else timerRedDark).copy(alpha = 0.9f)
                    } else {
                        Color.White.copy(alpha = 0.28f)
                    }, radius = radius - 1.dp.toPx(), style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
    // When showing the pie timer don't draw CircularProgressIndicator on top
    if (isActive && !isDealing && moveTimeRemaining == null) {
        CircularProgressIndicator(
            strokeWidth = 3.dp, modifier = Modifier.size(SeatSizes.SPINNER_DIAMETER)
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(0, 1, 2).forEach { _ ->
                Box(
                    modifier = Modifier
                        .size(SeatSizes.THINKING_DOT)
                        .drawBehind {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.81f), radius = 2.5.dp.toPx()
                            )
                        })
            }
        }
    }
}

/** Renders the dealer chip icon and winner crown + WINNER badge. */
@Composable
private fun BoxScope.AvatarDecorations(
    isDealer: Boolean,
    isWinner: Boolean,
) {
//    if (isDealer) {
//        Image(
//            painter = painterResource(id = R.drawable.d_icon),
//            contentDescription = "Dealer",
//            contentScale = ContentScale.Fit,
//            modifier = Modifier
//                .align(Alignment.BottomEnd)
//                .padding(2.dp)
//                .size(SeatSizes.DEALER_ICON)
//        )
//    }
    if (isWinner) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = Color(0xFF7B006B),
            border = BorderStroke(1.sdp, TeenPattiPalette.goldLight),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = SeatSizes.WINNER_BADGE_OFFSET)
        ) {
            Text(
                text = "WINNER",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Image(
            painter = painterResource(id = R.drawable.crown),
            contentDescription = "Winner",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(1.sdp)
                .size(SeatSizes.CROWN_ICON)
        )
    }
}

// ── SeatStatusBadge ───────────────────────────────────────────────────────────

/** Packed / Seen / Blind status badge; use over cards for me/you seat so it stays visible. */
@Composable
fun SeatStatusBadge(
    player: PlayerUi, modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .background(TeenPattiPalette.maroon.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = when {
                player.isPacked -> "Packed"
                player.isSeen -> "Seen"
                else -> "Blind"
            }, transitionSpec = {
                (fadeIn(animationSpec = tween(AnimationSpecs.durationMicro)) + slideInVertically { it / 4 }).togetherWith(
                    fadeOut(animationSpec = tween(AnimationSpecs.durationMicro)) + slideOutVertically { -it / 4 })
            }, label = "statusBanner"
        ) { status ->
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

// ── SeatNameplate ─────────────────────────────────────────────────────────────

@Composable
fun SeatNameplate(
    player: PlayerUi,
    isWinner: Boolean = false,
    bootValue: Long? = null,
    modifier: Modifier = Modifier
) {
    val nameplateShimmer by animateFloatAsState(
        targetValue = if (isWinner) 1f else 0f, label = "shimmer"
    )
    Surface(
        color = Color(0xAA000000),
        modifier = modifier
            .width(80.sdp)
            .clip(RoundedCornerShape(6.sdp))
            .then(if (isWinner) Modifier.drawWithContent {
                drawContent()
                if (nameplateShimmer > 0.01f) {
                    drawRect(TeenPattiPalette.goldLight.copy(alpha = 0.15f * nameplateShimmer))
                }
            } else Modifier)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1669CE))
                .border(1.sdp, Color(0xFFFFF000), RoundedCornerShape(6.sdp))
        ) {
            Text(
                text = player.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 10.ssp, fontFamily = montserrat, fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.sdp, vertical = 4.sdp),
                textAlign = TextAlign.Center
            )

            // ── Chip icon (PNG) + amount ─────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F45C2))
                    .padding(horizontal = 6.sdp, vertical = 4.sdp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_chip),
                    contentDescription = null,
                    modifier = Modifier.size(10.sdp)
                )
                Spacer(Modifier.width(3.sdp))
                Text(
                    text = formatChipAmount(player.chips),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.ssp,
                        fontFamily = montserrat
                    ),
                    color = Color.White
                )
            }

//            // ── Current bet label ────────────────────────────────
//            if (!player.isSeen && !player.isPacked && player.currentBet > 0L) {
//                val betLabel = when {
//                    bootValue != null && bootValue > 0L && player.currentBet == 2L * bootValue -> "2B ${
//                        formatChipAmount(
//                            player.currentBet
//                        )
//                    }"
//
//                    else -> "B ${formatChipAmount(player.currentBet)}"
//                }
//                Text(
//                    text = betLabel,
//                    style = MaterialTheme.typography.labelSmall,
//                    modifier = Modifier.padding(bottom = 4.dp),
//                    color = Color.White.copy(alpha = 0.9f)
//                )
//            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun avatarResForPlayer(userId: String, avatarKey: String?): Int {
    val parsedFromKey =
        avatarKey?.trim()?.takeIf { it.startsWith("avatar_index:", ignoreCase = true) }
            ?.substringAfter(':', "")?.toIntOrNull()?.coerceIn(0, 9)
    if (parsedFromKey != null) {
        return com.apnagames.teenpatti.data.TableVisualConfig.avatarResIdFor(parsedFromKey)
    }
    return PlayerIdentity.avatarResIdForUserId(userId)
}
