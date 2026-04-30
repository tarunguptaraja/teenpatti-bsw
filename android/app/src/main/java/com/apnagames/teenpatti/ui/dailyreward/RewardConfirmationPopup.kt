package com.apnagames.teenpatti.ui.dailyreward

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.presentation.dailyreward.RewardPopupPhase
import com.apnagames.teenpatti.presentation.dailyreward.RewardPopupState

private const val SCALE_ANIM_DURATION = 280
private const val DIM_ANIM_DURATION = 200
private const val CHIP_COUNT_DURATION = 800

@Composable
fun RewardConfirmationPopup(
    state: RewardPopupState,
    onContinue: () -> Unit,
    onNoThanks: () -> Unit,
    onWatchVideoForDouble: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = DailyRewardTokens
    val isMultiplierSuccess = state.phase == RewardPopupPhase.MultiplierSuccess
    val displayAmount = if (isMultiplierSuccess) state.doubledAmount else state.amount
    val showUpsell = state.phase == RewardPopupPhase.Base && state.canOfferMultiplier

    // Background dim fade
    var dimVisible by remember(state) { mutableStateOf(false) }
    val dimAlpha by animateFloatAsState(
        targetValue = if (dimVisible) t.popupDimAlpha else 0f,
        animationSpec = tween(DIM_ANIM_DURATION)
    )
    LaunchedEffect(state) {
        dimVisible = true
    }

    // Popup scale-in (0.9 → 1.0)
    val scale = remember { Animatable(t.popupScaleInStart) }
    LaunchedEffect(state) {
        scale.animateTo(
            targetValue = t.popupScaleInEnd,
            animationSpec = tween(SCALE_ANIM_DURATION, easing = LinearEasing)
        )
    }

    // Chip count increment animation
    val animatedAmount = remember { Animatable(0f) }
    LaunchedEffect(displayAmount) {
        animatedAmount.snapTo(0f)
        animatedAmount.animateTo(
            targetValue = displayAmount.toFloat(),
            animationSpec = tween(CHIP_COUNT_DURATION, easing = LinearEasing)
        )
    }

    // Soft gold flash (one-time fade out)
    val flashAlpha = remember { Animatable(0.2f) }
    LaunchedEffect(state) {
        flashAlpha.snapTo(0.2f)
        flashAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(400, easing = LinearEasing)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = dimAlpha)),
        contentAlignment = Alignment.Center
    ) {
        // Soft gold flash overlay (fades out)
        if (flashAlpha.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(t.popupTitleGold.copy(alpha = flashAlpha.value))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = t.popupPaddingHorizontal)
                .scale(scale.value)
                .shadow(
                    t.popupShadowElevation,
                    RoundedCornerShape(t.popupCornerRadius),
                    spotColor = t.popupShadowColor,
                    ambientColor = t.popupShadowColor
                )
                .clip(RoundedCornerShape(t.popupCornerRadius))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(t.popupBackgroundStart, t.popupBackgroundEnd)
                    )
                )
                .border(
                    t.popupBorderWidth,
                    t.popupBorderGold,
                    RoundedCornerShape(t.popupCornerRadius)
                )
                .padding(t.popupPaddingVertical),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(t.popupContentSpacing)
        ) {
            // ── Top: Congratulations (gold) ─────────────────────────────────
            Text(
                text = "Congratulations!",
                style = MaterialTheme.typography.headlineSmall,
                color = t.popupTitleGold,
                fontWeight = FontWeight.Bold
            )

            // ── Center: Large chip stack + glow + burst placeholder ───────────
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(t.popupChipStackSize)
            ) {
                // Soft glow behind chip
                Box(
                    modifier = Modifier
                        .size(t.popupChipStackSize + t.popupChipGlowRadius)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    t.popupGoldGlow,
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(999.dp)
                        )
                )
                Image(
                    painter = painterResource(R.drawable.coins),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(t.popupChipStackSize)
                )
            }

            // ── You received + bold amount with red chip icon ─────────────────
            Text(
                text = "You received",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.9f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(t.popupChipIconRed.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.coins),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "%,d".format(animatedAmount.value.toLong()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = t.popupAmountText,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Chips",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (isMultiplierSuccess) {
                Text(
                    text = "2X Bonus!",
                    fontSize = 15.sp,
                    color = t.popupTitleGold,
                    fontWeight = FontWeight.Bold
                )
            }

            // ── Streak text ──────────────────────────────────────────────────
            Text(
                text = "Day ${state.day} of 7 Complete",
                style = MaterialTheme.typography.bodyMedium,
                color = t.popupStreakText
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Buttons ─────────────────────────────────────────────────────
            when {
                showUpsell -> {
                    // Upsell: Primary "Watch & Get X", Secondary "No Thanks"
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PopupPrimaryButton(
                            text = "Watch & Get %,d".format(state.doubledAmount),
                            onClick = onWatchVideoForDouble,
                            isGreen = false
                        )
                        Text(
                            text = "No Thanks",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 15.sp,
                            modifier = Modifier
                                .clickable(onClick = onNoThanks)
                                .padding(vertical = 8.dp, horizontal = 16.dp)
                        )
                    }
                }
                else -> {
                    // Base or Multiplier success: green Continue
                    PopupPrimaryButton(
                        text = "Continue",
                        onClick = onContinue,
                        isGreen = true
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupPrimaryButton(
    text: String,
    onClick: () -> Unit,
    isGreen: Boolean,
    modifier: Modifier = Modifier
) {
    val t = DailyRewardTokens
    val (start, end, textColor) = if (isGreen) {
        Triple(t.popupButtonGreenStart, t.popupButtonGreenEnd, t.popupButtonGreenText)
    } else {
        Triple(t.popupUpsellPrimaryStart, t.popupUpsellPrimaryEnd, t.popupUpsellPrimaryText)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(t.popupButtonHeight)
            .clip(RoundedCornerShape(t.buttonCornerRadius))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(start, end)
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = textColor
        )
    }
}
