package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.apnagames.teenpatti.ui.theme.AnimationSpecs

@Composable
fun ChipStack(
    count: Int,
    modifier: Modifier = Modifier
) {
    val wobble = remember { Animatable(0f) }
    LaunchedEffect(count) {
        wobble.snapTo(2f)
        wobble.animateTo(0f, tween(durationMillis = AnimationSpecs.durationMicro, easing = AnimationSpecs.standardEasing))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "chipIdle")
    val idleRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(AnimationSpecs.durationIdleLoop, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle"
    )

    Box(
        modifier = modifier
            .graphicsLayer(rotationZ = wobble.value)
    ) {
        val safeCount = count.coerceIn(1, 6)
        for (i in 0 until safeCount) {
            val chipRotation = idleRotation * (if (i % 2 == 0) 1f else -1f) + (i * 0.5f)
            Chip(
                modifier = Modifier
                    .size(64.dp)
                    .offset(y = (-6 * i).dp)
                    .graphicsLayer(rotationZ = chipRotation)
                    .zIndex(i.toFloat())
            )
        }
    }
}
