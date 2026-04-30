package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette

private const val PARTICLE_COUNT = 12

/**
 * Gold confetti particles, short lifetime; no physics, simple arcs. Cap &lt;30.
 */
@Composable
fun ConfettiOverlay(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = AnimationSpecs.durationDramatic, easing = AnimationSpecs.standardEasing))
        onComplete()
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val w = size.width
        val h = size.height
        val cx = w / 2
        val cy = h * 0.3f
        val gold = TeenPattiPalette.goldLight
        for (i in 0 until PARTICLE_COUNT) {
            val angleDeg = (i * 37) % 360
            val angleRad = angleDeg * PI.toFloat() / 180f
            val dist = 80f + (i * 23) % 120
            val dx = cos(angleRad.toDouble()).toFloat() * dist * t
            val dy = -40f * t - (i % 3) * 30f * t * t
            val x = cx + dx * (1f + (i % 5) * 0.3f)
            val y = cy + dy * 2f
            val alpha = (1f - t).coerceIn(0f, 1f) * 0.9f
            rotate(angleDeg * t) {
                drawRect(
                    color = gold.copy(alpha = alpha),
                    topLeft = Offset(x - 4, y - 4),
                    size = Size(8f, 8f)
                )
            }
        }
    }
}
