package com.apnagames.teenpatti.ui.gullak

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.AdRewardLadderStore
import com.apnagames.teenpatti.presentation.gullak.BreakResult
import com.apnagames.teenpatti.presentation.gullak.GullakTierState
import com.apnagames.teenpatti.presentation.gullak.GullakUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.utils.formatChips
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.delay
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

// ─────────────────────────────────────────────────────────────────────────────
// Reward formatter
// ─────────────────────────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────────────────────────
// GullakScreen — main entry
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GullakScreen(
    state: GullakUiState,
    onBack: () -> Unit,
    onBreakTier: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismissBreakResult: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onRefresh() }

    val t = GullakTokens

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 12.sdp,
                ), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Header ────────────────────────────────────────────────────
            GullakHeader(state = state, onBack = onBack)

            Spacer(Modifier.height(10.sdp))

            // ── Subtitle ──────────────────────────────────────────────────
            Text(
                text = "Fill the safe with purchases.\nBreak it to collect rewards!",
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 18.ssp,
                fontFamily = montserrat,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(8.sdp))

            // ── Overall progress bar ───────────────────────────────────────
            if (!state.isLoading && state.tiers.isNotEmpty()) {
                GullakOverallProgress(state = state)
            }
            Spacer(Modifier.height(10.sdp))

            // ── Content: loading / error / empty / tiers ──────────────────
            when {
                state.isLoading -> GullakLoadingContent(t)
                state.error != null -> GullakErrorContent(
                    error = state.error, t = t, onRetry = onRefresh
                )

                state.tiers.isEmpty() -> GullakEmptyContent()
                else -> GullakTierList(state = state, onBreakTier = onBreakTier)
            }
        }

        // ── Success banner ────────────────────────────────────────────────
        state.lastBreakResult?.let { result ->
            LaunchedEffect(result) {
                delay(3000)
                onDismissBreakResult()
            }
            GullakSuccessBanner(
                result = result,
                t = t,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.sdp, start = 16.sdp, end = 16.sdp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Header
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GullakHeader(state: GullakUiState, onBack: () -> Unit) {
    var remainingMs by remember { mutableLongStateOf(AdRewardLadderStore.millisUntilReset()) }
    LaunchedEffect(Unit) {
        remainingMs = AdRewardLadderStore.millisUntilReset()
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            remainingMs = AdRewardLadderStore.millisUntilReset()
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.sdp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Back button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.sdp),
            modifier = Modifier
                .fillMaxHeight()
                .clickable(onClick = onBack)
        ) {
            Image(
                painter = painterResource(R.drawable.icon_arrow_left),
                contentDescription = "Back",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(26.sdp)
            )
            Text(
                text = "Gullak",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.ssp,
                fontFamily = montserrat
            )
        }

        // Countdown badge
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.sdp))
                .background(Color(0xFF0E1760))
                .border(1.sdp, Color(0xFF8EC1FF), RoundedCornerShape(20.sdp))
                .padding(horizontal = 10.sdp, vertical = 6.sdp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.icon_timer),
                contentDescription = "Timer",
                modifier = Modifier.size(18.sdp)
            )
            Text(
                text = " Limited Time Offer: ",
                color = Color.White,
                fontSize = 10.ssp,
                fontWeight = FontWeight.Medium,
                fontFamily = montserrat
            )
            Text(
                text = "${formatCountdownHhMmSs(remainingMs)}",
                color = Color(0xFFFFF000),
                fontSize = 10.ssp,
                fontFamily = montserrat,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun formatCountdownHhMmSs(millis: Long): String {
    val totalSec = (millis / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

// ─────────────────────────────────────────────────────────────────────────────
// Overall progress bar
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GullakOverallProgress(state: GullakUiState) {
    val totalRequired = state.tiers.sumOf { it.minIapCount }.coerceAtLeast(1)
    val current = state.iapCount
    val progress = (current.toFloat() / totalRequired).coerceIn(0f, 1f)
    val pct = (progress * 100).toInt()
    val progressText = "$current/$totalRequired Purchases"
    val progressFraction = current / totalRequired.toFloat()
    val cornerRadius = 8.sdp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.sdp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.sdp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color(0xFF0E1760))
                .border(1.dp, Color(0xFF8EC1FF), RoundedCornerShape(cornerRadius))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(
                        progressFraction.coerceIn(0f, 1f)
                    )
                    .fillMaxHeight()
                    .padding(2.sdp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF58FE3F), Color(0xFF4ED51E), Color(0xFF19920C)
                            )
                        )
                    )
                    .border(1.dp, Color(0xFF8EC1FF), RoundedCornerShape(cornerRadius))
            )
            OutlinedShadowText(
                text = progressText,
                shadowColor = Color(0xFF220F5E),
                fontSize = 8.ssp,
                boxModifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(2.sdp))
        Text(
            text = "Progress: $pct%",
            color = Color(0xFFb2c6e3),
            fontSize = 10.ssp,
            fontFamily = montserrat,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// State placeholders
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GullakLoadingContent(t: GullakTokens) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.sdp), contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.sdp)
        ) {
            CircularProgressIndicator(
                color = t.goldPrimary, strokeWidth = 3.sdp, modifier = Modifier.size(48.sdp)
            )
            Text(
                "Loading your Gullak...",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun GullakErrorContent(error: String, t: GullakTokens, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.sdp), contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.sdp),
            modifier = Modifier
                .clip(RoundedCornerShape(20.sdp))
                .background(Color(0xFF0A1A5C))
                .border(1.sdp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.sdp))
                .padding(horizontal = 24.sdp, vertical = 24.sdp)
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = Color(0xFFEF5350),
                modifier = Modifier.size(36.sdp)
            )
            Text(
                text = error,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.sdp))
                    .background(Brush.horizontalGradient(listOf(t.ctaGreenStart, t.ctaGreenEnd)))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 28.sdp, vertical = 12.sdp),
                contentAlignment = Alignment.Center
            ) {
                Text("Try Again", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GullakEmptyContent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.sdp), contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.sdp)
        ) {
            Text("🪙", fontSize = 56.ssp)
            Text(
                text = "No Gullak tiers available",
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Tier list — all cards full-width, no pyramid inset
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GullakTierList(state: GullakUiState, onBreakTier: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GullakTokens.cardSpacingVertical)) {
        state.tiers.forEach { tierState ->
            GullakTierCard(
                tierState = tierState,
                iapCount = state.iapCount,
                isBreaking = state.breakingTierId == tierState.tierId,
                onBreak = { onBreakTier(tierState.tierId) })
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Single tier card  (Row: left = pot image + reward | right = controls)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GullakTierCard(
    tierState: GullakTierState, iapCount: Int, isBreaking: Boolean, onBreak: () -> Unit
) {
    val t = GullakTokens

    val useGlowTint = if (tierState.tierId == "bronze") true else false
    val gullakIcon = when (tierState.tierId) {
        "gold" -> R.drawable.gullak_gold
        "silver" -> R.drawable.gullak_silver
        else -> R.drawable.gullak_bronze
    }
    val gullakGlow = when (tierState.tierId) {
        "gold" -> R.drawable.img_glow2
        "silver" -> R.drawable.img_glow2
        else -> R.drawable.img_glow3
    }
    val tierNameColor = when (tierState.tierId) {
        "gold" -> t.goldNameColor
        "silver" -> t.silverNameColor
        else -> t.bronzeNameColor
    }
    val tierNameShadow = when (tierState.tierId) {
        "gold" -> Color(0xFF5E0F0F)
        "silver" -> Color(0xFF220F5E)
        else -> Color(0xFF220F5E)
    }
    val borderColor = when (tierState.tierId) {
        "gold" -> t.goldBorderColor
        "silver" -> t.silverBorderColor
        else -> t.bronzeBorderColor
    }
    val cardBg = when (tierState.tierId) {
        "gold" -> Brush.verticalGradient(listOf(t.goldCardBgStart, t.goldCardBgEnd))
        "silver" -> Brush.verticalGradient(listOf(t.silverCardBgStart, t.silverCardBgEnd))
        else -> Brush.verticalGradient(listOf(t.bronzeCardBgStart, t.bronzeCardBgEnd))
    }
    val glowElevation = when (tierState.tierId) {
        "gold" -> t.goldGlowElevation
        "silver" -> t.silverGlowElevation
        else -> t.bronzeGlowElevation
    }
    val glowColor = when (tierState.tierId) {
        "gold" -> t.goldGlowStrong
        "silver" -> t.goldGlowModerate
        else -> t.goldGlowMinimal
    }

    // Pulse animation for gold
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_${tierState.tierId}")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.0f, targetValue = 0.08f, animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "alpha_${tierState.tierId}"
    )

    // Purchase progress inside card
    val purchaseProgress =
        (iapCount.toFloat() / tierState.minIapCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val purchaseDisplay = "${iapCount.coerceAtMost(tierState.minIapCount)}/${tierState.minIapCount}"

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val btnScale = if (isPressed) t.ctaPressedScale else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                glowElevation,
                RoundedCornerShape(12.sdp),
                spotColor = glowColor,
                ambientColor = glowColor
            )
            .clip(RoundedCornerShape(12.sdp))
            .background(Color(0xFF1669CE))
            .border(
                width = if (tierState.tierId == "gold") t.goldBorderWidth else t.tierBorderWidth,
                color = borderColor,
                shape = RoundedCornerShape(12.sdp)
            )
    ) {
        // Gold pulse overlay
        if (tierState.tierId == "gold") {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(t.goldPrimary.copy(alpha = pulseAlpha))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Left: pot image + reward label ────────────────────────────
            Box(
                modifier = Modifier.weight(0.4f)
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = gullakGlow),
                        contentDescription = null,
                        colorFilter = if (useGlowTint) ColorFilter.tint(Color(0xFFB820FF)) else null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(1f)
                            .padding(6.sdp)
                    )
                    Image(
                        painter = painterResource(id = gullakIcon),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.sdp)
                            .aspectRatio(1f)
                    )
                    OutlinedShadowText(
                        text = tierState.maxStoredChips.formatChips(),
                        shadowColor = Color(0xFF220F5E),
                        fontSize = 18.ssp,
                        boxModifier = Modifier.offset(y = 4.sdp)
                    )
                }
            }

            // ── Right: tier name + purchase bar + action ───────────────────
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.size(8.sdp))
                // Tier name
                OutlinedShadowText(
                    text = tierState.displayName, shadowColor = tierNameShadow, fontSize = 16.ssp,
                    gradientList = when (tierState.tierId) {
                        "gold" -> listOf(Color(0xFFFFFFFF), Color(0xFFFFF841), Color(0xFFE99700))
                        "silver" -> listOf(Color(0xFFFFFFFF), Color(0xFFCEEDFD), Color(0xFF8AA0B2))
                        else -> listOf(Color(0xFFFFBF10), Color(0xFFDD6B19))
                    },
                )
                Spacer(modifier = Modifier.size(8.sdp))

                // Purchase progress bar with label overlay
                Box(
                    modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val cornerRadius = 8.sdp
                        Box(
                            modifier = Modifier
                                .width(100.sdp)
                                .height(14.sdp)
                                .clip(RoundedCornerShape(cornerRadius))
                                .background(Color(0xFF132c4a))
                                .border(1.dp, Color(0xFF400073), RoundedCornerShape(cornerRadius))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(
                                        purchaseProgress.coerceIn(0f, 1f)
                                    )
                                    .fillMaxHeight()
                                    .padding(2.sdp)
                                    .clip(RoundedCornerShape(cornerRadius))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF58FE3F),
                                                Color(0xFF4ED51E),
                                                Color(0xFF19920C)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp, Color(0xFF8EC1FF), RoundedCornerShape(cornerRadius)
                                    )
                            )
                            OutlinedShadowText(
                                text = purchaseDisplay,
                                shadowColor = Color(0xFF220F5E),
                                fontSize = 8.ssp,
                                boxModifier = Modifier.fillMaxSize()
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.gullak_progress),
                            contentDescription = "progress",
                            modifier = Modifier
                                .size(18.sdp)
                                .offset(x = (-8).sdp)
                        )
                    }
                }
                Spacer(modifier = Modifier.size(2.sdp))

                // Lock badge OR break button
                if (!tierState.isUnlocked) {
                    // Locked — show grey badge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.sdp)
                            .padding(horizontal = 12.sdp, vertical = 8.sdp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(Modifier.graphicsLayer {
                                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
                                        setToSaturation(0f)
                                    })
                                })
                                .clip(RoundedCornerShape(6.sdp))
                                .background(Color(0xFF2ECD1D))
                                .border(
                                    width = 1.sdp,
                                    color = Color(0xFF9BFF3A),
                                    shape = RoundedCornerShape(6.sdp)
                                )
                        ) {
                            OutlinedShadowText(
                                text = "${tierState.minIapCount} Purchases Needed",
                                shadowColor = Color(0xFF000000),
                                fontSize = 10.ssp,
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.icon_lock),
                            contentDescription = "Locked",
                            modifier = Modifier
                                .size(20.sdp)
                                .align(Alignment.TopEnd)
                                .offset(x = 8.sdp, y = (-6).sdp)
                        )
                    }
                } else {
                    // Unlocked — show break button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.sdp)
                            .padding(horizontal = 12.sdp, vertical = 8.sdp)
                            .scale(btnScale)
                            .clip(RoundedCornerShape(6.sdp))
                            .border(
                                width = 1.sdp,
                                color = Color(0xFF9BFF3A),
                                shape = RoundedCornerShape(6.sdp)
                            )
                            .background(
                                if (!isBreaking) Color(0xFF2ECD1D)
                                else Color(0xFF2ECD1D).copy(0.45f)
                            )
                            .clickable(
                                enabled = !isBreaking,
                                onClick = onBreak,
                                interactionSource = interactionSource,
                                indication = null
                            ), contentAlignment = Alignment.Center
                    ) {
                        if (isBreaking) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.sdp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFF0E4104),
                                    strokeWidth = 2.sdp,
                                    modifier = Modifier.size(16.sdp)
                                )
                                OutlinedShadowText(
                                    text = "Processing...",
                                    shadowColor = Color(0xFF0E4104),
                                    fontSize = 12.ssp
                                )
                            }
                        } else {
                            OutlinedShadowText(
                                text = "Break Now",
                                shadowColor = Color(0xFF0E4104),
                                fontSize = 12.ssp
                            )
                        }
                    }
                }
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Drawable resolver helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun rememberBackButtonRes(): Int? {
    val context = LocalContext.current
    return remember {
        resolveDrawable(context, "back_button", "icon_arrow_left", "ic_back", "arrow_back")
    }
}

@Composable
private fun rememberTimerIconRes(): Int? {
    val context = LocalContext.current
    return remember {
        resolveDrawable(context, "icon_timer", "timer_icon", "ic_timer")
    }
}

@Composable
private fun rememberGullakTierArtRes(tierId: String): Int? {
    val context = LocalContext.current
    val normalized = tierId.trim().lowercase()
    return remember(normalized) {
        when (normalized) {
            "gold" -> resolveDrawable(
                context, "coin_pile_03", "chip_stack", "coins"
            )

            "silver" -> resolveDrawable(
                context, "coin_pile_02", "coin_pile_01", "coins"
            )

            else -> resolveDrawable(
                context, "coin_pile_00", "coin_pile_01", "coins"
            )
        }
    }
}

private fun resolveDrawable(context: android.content.Context, vararg names: String): Int? {
    names.forEach { name ->
        val resId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (resId != 0) return resId
    }
    return null
}

// ─────────────────────────────────────────────────────────────────────────────
// Success banner (floating, auto-dismissed after 3 s)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun GullakSuccessBanner(
    result: BreakResult, t: GullakTokens, modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.sdp))
            .background(Color(0xFF1B5E20))
            .border(1.sdp, t.goldPrimary.copy(alpha = 0.6f), RoundedCornerShape(16.sdp))
            .padding(horizontal = 20.sdp, vertical = 14.sdp),
        horizontalArrangement = Arrangement.spacedBy(12.sdp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = t.goldPrimary,
            modifier = Modifier.size(26.sdp)
        )
        Column {
            Text(
                "Gullak Broken! 🎉",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "${result.claimedChips.formatChips()} chips added to your wallet",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview
// ─────────────────────────────────────────────────────────────────────────────

@Preview(showBackground = true, backgroundColor = 0xFF061870)
@Composable
private fun GullakScreenPreview() {
    val sampleTiers = listOf(
        GullakTierState(
            tierId = "gold",
            displayName = "Gold Pot",
            isUnlocked = true,
            storedChips = 10_000_000,
            maxStoredChips = 15_000_000,
            accumulationPerMinute = 1000,
            breakPriceRupees = 50,
            minIapCount = 5,
            progress = 0.8f
        ), GullakTierState(
            tierId = "silver",
            displayName = "Silver Pot",
            isUnlocked = false,
            storedChips = 5_000_000,
            maxStoredChips = 8_000_000,
            accumulationPerMinute = 600,
            breakPriceRupees = 30,
            minIapCount = 3,
            progress = 0.5f
        ), GullakTierState(
            tierId = "bronze",
            displayName = "Bronze Pot",
            isUnlocked = true,
            storedChips = 2_000_000,
            maxStoredChips = 4_000_000,
            accumulationPerMinute = 300,
            breakPriceRupees = 10,
            minIapCount = 1,
            progress = 0.2f
        )
    )

    GullakScreen(
        state = GullakUiState(
        isLoading = false, tiers = sampleTiers, iapCount = 4
    ), onBack = {}, onBreakTier = {}, onRefresh = {}, onDismissBreakResult = {})
}
