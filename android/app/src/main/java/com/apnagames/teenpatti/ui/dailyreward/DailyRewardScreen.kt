package com.apnagames.teenpatti.ui.dailyreward

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.ImageView
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.presentation.dailyreward.DayCardState
import com.apnagames.teenpatti.presentation.dailyreward.DayCardStatus
import kotlinx.coroutines.delay

@Composable
fun DailyRewardScreen(
    state: com.apnagames.teenpatti.presentation.dailyreward.DailyRewardUiState,
    onBack: () -> Unit,
    onClaim: () -> Unit,
    onClearClaimSuccess: () -> Unit,
    onPopupContinue: () -> Unit = {},
    onPopupNoThanks: () -> Unit = {},
    onWatchVideoForDouble: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val t = DailyRewardTokens

    LaunchedEffect(state.activeDayIndex, state.dayCards.size) {
        if (state.dayCards.isNotEmpty() && state.activeDayIndex in state.dayCards.indices) {
            listState.animateScrollToItem(state.activeDayIndex)
        }
    }

    LaunchedEffect(state.claimSuccess) {
        if (state.claimSuccess) {
            delay(1800)
            onClearClaimSuccess()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(t.backgroundTop, t.backgroundMid, t.backgroundBottom)
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: back left, title and subtitle centered
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = t.screenMarginHorizontal, vertical = t.headerPaddingVertical)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Daily Rewards",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Login every day to unlock rewards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Streak indicator badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = t.screenMarginHorizontal),
                contentAlignment = Alignment.Center
            ) {
                StreakBadge(currentDay = state.streakDay)
            }
            Spacer(modifier = Modifier.height(t.contentPaddingVertical * 2))

            // Vertically scrollable reward ladder — 24px side margins
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(t.cardSpacingVertical),
                contentPadding = PaddingValues(
                    horizontal = t.screenMarginHorizontal,
                    vertical = t.contentPaddingVertical
                )
            ) {
                items(
                    items = state.dayCards,
                    key = { it.day }
                ) { card ->
                    DayRewardCard(
                        card = card,
                        onCollect = if (card.state == DayCardStatus.ACTIVE) onClaim else null
                    )
                }
            }
        }

        // Chip burst / claim success overlay (after popup closed)
        if (state.claimSuccess) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "✓ Collected!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DailyRewardTokens.goldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Chips added to your balance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Reward confirmation popup (transparent overlay + dialog)
        state.rewardPopup?.let { popup ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(0.dp)
            ) {
                RewardConfirmationPopup(
                    state = popup,
                    onContinue = onPopupContinue,
                    onNoThanks = onPopupNoThanks,
                    onWatchVideoForDouble = onWatchVideoForDouble,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun StreakBadge(
    currentDay: Int,
    modifier: Modifier = Modifier
) {
    val t = DailyRewardTokens
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(t.streakBadgeCornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        t.goldGradientStart.copy(alpha = 0.35f),
                        t.goldGradientEnd.copy(alpha = 0.25f)
                    )
                )
            )
            .border(
                1.dp,
                t.goldLight.copy(alpha = 0.5f),
                RoundedCornerShape(t.streakBadgeCornerRadius)
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Day $currentDay of 7",
            color = t.goldLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.width(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(7) { index ->
                val filled = (index + 1) <= currentDay
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (filled) t.goldLight else Color.White.copy(alpha = 0.25f)
                        )
                )
            }
        }
    }
}

@Composable
private fun DayRewardCard(
    card: DayCardState,
    onCollect: (() -> Unit)?
) {
    val t = DailyRewardTokens
    val isActive = card.state == DayCardStatus.ACTIVE
    val isClaimed = card.state == DayCardStatus.CLAIMED
    val isLocked = card.state == DayCardStatus.LOCKED
    val isPremium = card.reward.isChest

    val cardHeight = if (isPremium) t.cardHeightPremium else t.cardHeightDefault

    val backgroundColor = when {
        isActive -> Brush.linearGradient(
            colors = listOf(
                t.cardActiveGradientStart,
                t.cardActiveGradientMid,
                t.cardActiveGradientEnd
            )
        )
        isLocked -> Brush.linearGradient(
            colors = listOf(t.cardLockedBackgroundStart, t.cardLockedBackgroundEnd)
        )
        else -> Brush.linearGradient(
            colors = listOf(t.cardClaimedBackgroundStart, t.cardClaimedBackgroundEnd)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "premiumGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .then(
                if (isActive) Modifier.shadow(
                    t.cardGlowElevation,
                    RoundedCornerShape(t.cardCornerRadius),
                    spotColor = t.goldGlow,
                    ambientColor = t.goldGlow
                ) else Modifier.shadow(
                    t.cardShadowElevation,
                    RoundedCornerShape(t.cardCornerRadius),
                    spotColor = Color.Black.copy(alpha = 0.5f),
                    ambientColor = Color.Black.copy(alpha = 0.3f)
                )
            )
            .scale(if (isActive) t.activeCardScale else 1f)
            .clip(RoundedCornerShape(t.cardCornerRadius))
            .background(backgroundColor)
            .then(
                if (isActive) Modifier.border(
                    3.dp,
                    t.goldLight.copy(alpha = 0.9f),
                    RoundedCornerShape(t.cardCornerRadius)
                ) else Modifier
            )
            .padding(t.cardPaddingInternal)
    ) {
        if (isPremium && isActive) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(t.cardCornerRadius))
                    .background(t.premiumChestGlow.copy(alpha = glowAlpha))
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Day ${card.day}",
                    color = if (isActive) Color.White else Color.White.copy(alpha = if (isLocked) 0.6f else 0.85f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                when {
                    isClaimed -> Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(28.dp)
                    )
                    isLocked -> Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(28.dp)
                    )
                    else -> { }
                }
            }

            // Reward artwork centered — chips drawable
            val artworkSize = if (isPremium) t.rewardArtworkSizePremium else t.rewardArtworkSize
            Box(
                modifier = Modifier
                    .size(artworkSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isLocked) Color.White.copy(alpha = 0.08f)
                        else Color.White.copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.coins),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(artworkSize * 0.85f)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (card.reward.isChest) "Premium Chest" else "%,d".format(card.reward.amount),
                    color = if (isActive) t.goldLight else Color.White.copy(alpha = if (isLocked) 0.5f else 0.8f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
                if (card.reward.isChest && !isLocked) {
                    Text(
                        text = "%,d chips".format(card.reward.amount),
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp
                    )
                }

                if (isActive && onCollect != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(t.collectButtonHeight)
                            .clip(RoundedCornerShape(t.buttonCornerRadius))
                            .clickable(onClick = onCollect),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            modifier = Modifier.matchParentSize(),
                            factory = { context ->
                                ImageView(context).apply {
                                    scaleType = ImageView.ScaleType.FIT_XY
                                }
                            },
                            update = { view ->
                                view.setImageResource(R.drawable.yellow_button_active)
                            }
                        )
                        Text(
                            text = "Collect",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = t.collectButtonContent
                        )
                    }
                }
            }
        }
    }
}
