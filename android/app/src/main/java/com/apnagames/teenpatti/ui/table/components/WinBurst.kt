package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import kotlin.math.cos
import kotlin.math.sin

private const val WinBurstChipCount = 8

/**
 * Chips burst from [potCenterDp] toward [winnerCenterDp], then [onComplete].
 * Capped particle count for performance.
 */
@Composable
fun WinBurst(
    potCenterDp: Offset,
    winnerCenterDp: Offset,
    chipSize: Dp,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            tween(
                durationMillis = AnimationSpecs.durationDramatic,
                easing = AnimationSpecs.standardEasing
            )
        )
        onComplete()
    }

    Box(modifier = modifier.fillMaxSize()) {
        for (i in 0 until WinBurstChipCount) {
            val angleRad = (i * 360f / WinBurstChipCount) * (Math.PI / 180f).toFloat()
            val spread = 24f * (i % 2 + 1)
            val startX = potCenterDp.x + cos(angleRad) * spread
            val startY = potCenterDp.y + sin(angleRad) * spread
            val endX = winnerCenterDp.x + cos(angleRad) * 8f
            val endY = winnerCenterDp.y + sin(angleRad) * 8f
            val x = startX + (endX - startX) * progress.value
            val y = startY + (endY - startY) * progress.value
            Box(
                modifier = Modifier
                    .offset(x.dp, y.dp)
                    .size(chipSize)
            ) {
                Chip(modifier = Modifier.size(chipSize))
            }
        }
    }
}
