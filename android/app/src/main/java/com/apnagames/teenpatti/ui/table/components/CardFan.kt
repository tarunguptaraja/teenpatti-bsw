package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette

@Composable
fun CardFan(
    faceUp: Boolean,
    labels: List<String>,
    tilt: Float,
    size: Dp,
    spread: Float = 1f,
    botFanStyle: Boolean = false,
    /** When true, no scale animation on flip so closed and open cards keep identical position/size (e.g. index 0). */
    skipFlipScaleAnimation: Boolean = false,
    /** Set of card ranks (numeric) that are wild jokers in AK47 variation. Empty = no overlay. */
    wildJokerRanks: Set<Int> = emptySet()
) {
    // Only show card faces when both faceUp is true AND actual card data is available.
    // Without this guard, an empty labels list causes the "?" placeholder to render face-up,
    // which is visible for ~350ms after reconnect while private cards are being re-fetched.
    val hasLabels = labels.size >= 3
    val effectiveFaceUp = faceUp && hasLabels
    val labelSet = if (hasLabels) labels.take(3) else listOf("?", "?", "?")
    // Bot fan (indices 1–4): identical for all bot seats, no flipping/mirroring by position. All relative to center.
    // Center card: anchor (0 offset, 0°). Left: -25.dp, -15°. Right: +25.dp, +15°.
    val offsets = if (botFanStyle) listOf((-25).dp, 0.dp, 25.dp) else listOf((-12).dp, 0.dp, 12.dp)
    val rotations = if (botFanStyle) listOf(-15f, 0f, 15f) else listOf(-10f, 0f, 10f)
    // Bots: no seat-based tilt. Me: face-up slant 6° or closed use placement tilt.
    val targetTilt = if (botFanStyle) 0f else if (effectiveFaceUp) 6f else tilt

    val effectiveTilt = remember { Animatable(targetTilt + 5f) }
    LaunchedEffect(targetTilt) {
        effectiveTilt.animateTo(targetTilt, tween(durationMillis = 100, easing = AnimationSpecs.standardEasing))
    }

    val revealScale = remember { Animatable(1f) }
    val flipGlow = remember { Animatable(0f) }
    LaunchedEffect(effectiveFaceUp, skipFlipScaleAnimation) {
        if (effectiveFaceUp) {
            flipGlow.snapTo(1f)
            if (!skipFlipScaleAnimation) {
                revealScale.snapTo(0.92f)
                revealScale.animateTo(1f, tween(durationMillis = AnimationSpecs.durationCardFlip, easing = AnimationSpecs.standardEasing))
            }
            flipGlow.animateTo(0f, tween(durationMillis = 80, easing = AnimationSpecs.standardEasing))
        } else {
            flipGlow.snapTo(0f)
            revealScale.snapTo(1f)
        }
    }

    Box {
        for (i in 0..2) {
            // Bot: rotation from center only (left -15°, center 0°, right +15°). Me: arc + base tilt, center 0°.
            val rot = if (botFanStyle) rotations[i] * spread else (rotations[i] * spread) + if (i == 1) 0f else effectiveTilt.value
            val tx = offsets[i] * spread
            val ty = if (botFanStyle && i != 1) 5.dp else 0.dp
            val flipModifier = Modifier
                .graphicsLayer(
                    scaleX = revealScale.value,
                    scaleY = revealScale.value
                )
                .then(
                    if (flipGlow.value > 0.01f) Modifier.drawWithContent {
                        drawContent()
                        drawRect(TeenPattiPalette.goldAccent.copy(alpha = 0.2f * flipGlow.value))
                    } else Modifier
                )
            val cardLabel = labelSet[i]
            val cardRank = labelToRank(cardLabel)
            val isWildJoker = wildJokerRanks.isNotEmpty() && cardRank != null && cardRank in wildJokerRanks
            if (effectiveFaceUp) {
                Box(
                    modifier = Modifier
                        .size(size * 0.72f, size)
                        .offset(x = tx, y = ty)
                        .graphicsLayer(rotationZ = rot)
                        .zIndex(i.toFloat())
                ) {
                    CardFaceImage(
                        label = cardLabel,
                        modifier = Modifier
                            .matchParentSize()
                            .then(flipModifier)
                    )
                    if (isWildJoker) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                                .size(14.dp)
                                .background(Color(0xFFFFB300), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "J",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                CardBack(
                    modifier = Modifier
                        .size(size * 0.72f, size)
                        .offset(x = tx, y = ty)
                        .then(flipModifier)
                        .graphicsLayer(rotationZ = rot)
                        .zIndex(i.toFloat())
                )
            }
        }
    }
}

/** Parses the numeric rank from a card label like "A♠" → 14, "K♥" → 13, "4♦" → 4, "J♣" → 11. */
private fun labelToRank(label: String): Int? {
    if (label.isBlank() || label == "?") return null
    val rankText = if (label.length > 1) label.dropLast(1) else label
    return when (rankText) {
        "A" -> 14
        "K" -> 13
        "Q" -> 12
        "J" -> 11
        else -> rankText.toIntOrNull()
    }
}

@Composable
private fun CardFaceImage(
    label: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = remember(label) { resolveCardResId(context, label) }

    if (resId != null) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        // Text-based fallback: shows rank + suit when the drawable is missing.
        CardTextFallback(label = label, modifier = modifier)
    }
}

/**
 * Text-based card face shown when the drawable resource for a card is not available.
 * Renders a white card with the rank on top and suit symbol in the centre.
 */
@Composable
private fun CardTextFallback(label: String, modifier: Modifier = Modifier) {
    val suitSymbol = label.lastOrNull()?.toString() ?: "?"
    val rankText   = if (label.length > 1) label.dropLast(1) else label
    val isRed      = suitSymbol == "♥" || suitSymbol == "♦"
    val suitColor  = if (isRed) Color(0xFFD32F2F) else Color(0xFF212121)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFBBBBBB), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = rankText,
                color = suitColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = suitSymbol,
                color = suitColor,
                fontSize = 16.sp
            )
        }
    }
}

private fun resolveCardResId(context: android.content.Context, label: String): Int? {
    if (label.isBlank()) return null

    val suitSymbol = label.lastOrNull() ?: return null
    val suit = when (suitSymbol) {
        '♠' -> "spades"
        '♥' -> "hearts"
        '♦' -> "diamonds"
        '♣' -> "clubs"
        else -> return null
    }

    val rankText = label.dropLast(1)
    val rank = when (rankText) {
        "A" -> 1
        "J" -> 11
        "Q" -> 12
        "K" -> 13
        else -> rankText.toIntOrNull() ?: return null
    }

    val name = "card_${suit}_${rank}"
    val id = context.resources.getIdentifier(name, "drawable", context.packageName)
    return if (id != 0) id else null
}
