package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Animates a card from [startDp] to [endDp] along a curved path (quadratic Bezier),
 * with a soft landing. Calls [onArrival] when done.
 */
@Composable
fun DealCardFly(
    startDp: Offset,
    endDp: Offset,
    cardWidth: Dp,
    cardHeight: Dp,
    onArrival: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            tween(
                durationMillis = AnimationSpecs.durationAction + 120,
                easing = AnimationSpecs.standardEasing
            )
        )
        onArrival()
    }

    // Quadratic Bezier: B(t) = (1-t)^2 P0 + 2(1-t)t P1 + t^2 P2
    // Control point P1 above the midpoint for an arc
    val midX = (startDp.x + endDp.x) / 2f
    val midY = (startDp.y + endDp.y) / 2f
    val travelDistance = hypot(endDp.x - startDp.x, endDp.y - startDp.y)
    val arcHeight = (travelDistance * 0.18f).coerceIn(70f, 140f)
    val controlY = minOf(startDp.y, endDp.y) - arcHeight
    val control = Offset(midX, controlY)

    val t = progress.value
    val oneMinusT = 1f - t
    val x = oneMinusT * oneMinusT * startDp.x + 2 * oneMinusT * t * control.x + t * t * endDp.x
    val y = oneMinusT * oneMinusT * startDp.y + 2 * oneMinusT * t * control.y + t * t * endDp.y

    Box(
        modifier = modifier
            .offset(x.dp, y.dp)
            .size(cardWidth, cardHeight)
            .graphicsLayer {
                val growScale = when {
                    t < 0.7f -> 0.72f + (t / 0.7f) * 0.26f      // 0.72 -> 0.98
                    t < 0.9f -> 0.98f + ((t - 0.7f) / 0.2f) * 0.14f // 0.98 -> 1.12
                    else -> 1.12f - ((t - 0.9f) / 0.1f) * 0.12f // 1.12 -> 1.00
                }.coerceIn(0.72f, 1.12f)
                val heading = (endDp.x - startDp.x).coerceIn(-220f, 220f) / 220f
                val tiltEnvelope = (1f - abs(t - 0.55f) * 1.8f).coerceIn(0f, 1f)
                scaleX = growScale
                scaleY = growScale
                rotationZ = heading * 10f * tiltEnvelope
                alpha = if (t < 0.1f) 0.7f + (t / 0.1f) * 0.3f else 1f
            }
    ) {
        CardBack(modifier = Modifier.size(cardWidth, cardHeight))
    }
}
