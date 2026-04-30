package com.apnagames.teenpatti.ui.luckycards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.apnagames.teenpatti.data.LUCKY_CARDS_PRIZE_BREAKDOWN
import com.apnagames.teenpatti.domain.model.Card
import com.apnagames.teenpatti.presentation.luckycards.LuckyCardsUiState

private fun formatChips(chips: Long): String {
    return when {
        chips >= 1_000_000 -> "%.2f Cr".format(chips / 1_000_000.0)
        chips >= 100_000 -> "%.0fL".format(chips / 100_000.0)
        chips >= 1_000 -> "${chips / 1_000}K"
        else -> chips.toString()
    }
}

private fun displayHandLabel(rankLabel: String): String {
    if (rankLabel == "Trail (A)") return "Trail of Aces"
    return rankLabel
}

private fun formatCountdown(ms: Long): String {
    val totalSec = (ms / 1000).toInt()
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    return "${h}h ${m}m"
}

@Composable
fun LuckyCardsScreen(
    state: LuckyCardsUiState,
    onBack: () -> Unit,
    onReveal: () -> Unit,
    onClaim: () -> Unit,
    onDoubleViaAd: () -> Unit,
    onSendCards: () -> Unit,
    onTogglePrizeBreakdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LuckyCardsTokens
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(t.feltTop, t.feltMid, t.feltBottom)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = t.screenPaddingH, vertical = t.screenPaddingV)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lucky Cards",
                        style = MaterialTheme.typography.titleLarge,
                        color = t.headerTitle,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Win up to 6 Cr Chips",
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.headerSubtitle
                    )
                }
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Card area – three cards in fan
            Text(
                text = "Cards: ${state.cardsCount} / 3",
                style = MaterialTheme.typography.labelLarge,
                color = t.headerSubtitle,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            LuckyCardFan(
                cards = state.revealedCards,
                canReveal = state.canReveal,
                onReveal = onReveal
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Prize breakdown (expandable)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(t.cornerRadius))
                    .background(t.prizeRowBg)
                    .clickable(onClick = onTogglePrizeBreakdown)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Prize breakdown",
                        color = t.headerSubtitle,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (state.prizeBreakdownExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = t.goldPrimary
                    )
                }
            }
            AnimatedVisibility(
                visible = state.prizeBreakdownExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LUCKY_CARDS_PRIZE_BREAKDOWN.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = row.handLabel, color = t.headerSubtitle, fontSize = 13.sp)
                            Text(
                                text = formatChips(row.rewardChips),
                                color = t.goldPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Social section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(t.cornerRadius))
                    .background(t.resultCardBg.copy(alpha = 0.6f))
                    .padding(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Send Lucky Cards to Friends",
                        color = t.headerSubtitle,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(t.buttonRadius))
                            .background(Brush.horizontalGradient(listOf(t.doubleButtonStart, t.doubleButtonEnd)))
                            .clickable(onClick = onSendCards)
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = t.buttonTextOnGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "Send Cards",
                                color = t.buttonTextOnGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "1 card per friend per day",
                        style = MaterialTheme.typography.bodySmall,
                        color = t.headerSubtitle.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Footer countdown
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(t.cornerRadius))
                    .background(t.countdownBg)
                    .padding(12.dp)
            ) {
                Text(
                    text = "Resets in ${formatCountdown(state.countdownMillis)}",
                    color = t.goldPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Result popup
        if (state.showResultPopup && state.handRank != null) {
            ResultPopup(
                handLabel = state.handRank!!.label,
                rewardChips = state.rewardChips,
                doubled = state.doubled,
                canClaim = state.canClaim,
                canDouble = state.canDouble,
                onClaim = onClaim,
                onDoubleViaAd = onDoubleViaAd,
                onDismiss = { /* keep open until claim or wire onDismiss */ }
            )
        }
    }
}

@Composable
private fun LuckyCardFan(
    cards: List<Card>?,
    canReveal: Boolean,
    onReveal: () -> Unit
) {
    val t = LuckyCardsTokens
    val offsets = listOf(-28.dp, 0.dp, 28.dp)
    val rotations = listOf(-12f, 0f, 12f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        contentAlignment = Alignment.Center
    ) {
        listOf(0, 1, 2).forEach { i ->
            val card = cards?.getOrNull(i)
            Box(
                modifier = Modifier
                    .offset(x = offsets[i])
                    .size(t.cardSizeW, t.cardSizeH)
                    .graphicsLayer(rotationZ = rotations[i])
            ) {
                LuckyCardFace(
                    card = card,
                    sizeW = t.cardSizeW,
                    sizeH = t.cardSizeH
                )
            }
        }
    }
    if (canReveal) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(t.buttonHeight)
                .clip(RoundedCornerShape(t.buttonRadius))
                .background(Brush.horizontalGradient(listOf(t.claimButtonStart, t.claimButtonEnd)))
                .clickable(onClick = onReveal),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Reveal Cards",
                color = t.buttonTextOnGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ResultPopup(
    handLabel: String,
    rewardChips: Long,
    doubled: Boolean,
    canClaim: Boolean,
    canDouble: Boolean,
    onClaim: () -> Unit,
    onDoubleViaAd: () -> Unit,
    onDismiss: () -> Unit
) {
    val t = LuckyCardsTokens
    val infiniteTransition = rememberInfiniteTransition(label = "doubleGlow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(enabled = false) {}
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(t.resultCardBg)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "You Got ${displayHandLabel(handLabel)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = t.goldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You Won ${formatChips(rewardChips)}${if (doubled) " (2X)" else ""} Chips",
                        style = MaterialTheme.typography.titleMedium,
                        color = t.rewardAmountColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    if (canClaim) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(t.buttonHeight)
                                .clip(RoundedCornerShape(t.buttonRadius))
                                .background(Brush.horizontalGradient(listOf(t.claimButtonStart, t.claimButtonEnd)))
                                .clickable(onClick = onClaim),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Claim", color = t.buttonTextOnGreen, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    if (canDouble) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(t.buttonHeight)
                                .scale(pulse)
                                .clip(RoundedCornerShape(t.buttonRadius))
                                .background(Brush.horizontalGradient(listOf(t.doubleButtonStart, t.doubleButtonEnd)))
                                .clickable(onClick = onDoubleViaAd),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Double via Ad",
                                color = t.buttonTextOnGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
