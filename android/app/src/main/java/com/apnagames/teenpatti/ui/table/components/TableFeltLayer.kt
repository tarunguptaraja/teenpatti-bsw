package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette

/**
 * Overlay on top of [TableBackground]: dynamic felt shading, vignette,
 * spotlight at pot, ambient idle motion, optional dust near pot.
 */
@Composable
fun TableFeltLayer(
    modifier: Modifier = Modifier,
    potCenterFraction: Offset = Offset(0.5f, 0.22f)
) {
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val infiniteTransition = rememberInfiniteTransition(label = "feltIdle")
    val idleOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = AnimationSpecs.durationIdleLoop,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle"
    )
    val dustAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dust"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sizePx = it }
    ) {
        if (sizePx != IntSize.Zero) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val maxR = maxOf(w, h) * 0.8f
                val centerX = w / 2f
                val centerY = h / 2f
                val shift = 0.03f * maxR
                val ambientX = centerX + (idleOffset - 0.5f) * 2f * shift
                val ambientY = centerY + (idleOffset - 0.5f) * 2f * shift

                // 1. Dynamic felt shading: darker edges, lighter center
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            TeenPattiPalette.feltDark.copy(alpha = 0.35f)
                        ),
                        center = Offset(ambientX, ambientY),
                        radius = maxR
                    )
                )

                // 2. Vignette: transparent center, dark corners
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            TeenPattiPalette.vignette
                        ),
                        center = Offset(centerX, centerY),
                        radius = maxR * 0.7f
                    )
                )

                // 3. Spotlight on pot
                val potX = w * potCenterFraction.x
                val potY = h * potCenterFraction.y
                val spotR = maxOf(w, h) * 0.35f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TeenPattiPalette.spotlightCenter,
                            Color.Transparent
                        ),
                        center = Offset(potX, potY),
                        radius = spotR
                    )
                )

                // 4. Dust/glow near pot (capped, subtle)
                drawDustNearPot(Offset(potX, potY), dustAlpha)
            }
        }
    }
}

private fun DrawScope.drawDustNearPot(center: Offset, alpha: Float) {
    val c = TeenPattiPalette.goldLight.copy(alpha = alpha * 0.2f)
    val r = 24f
    drawCircle(color = c, radius = r, center = center + Offset(-40f, 20f))
    drawCircle(color = c, radius = r * 0.7f, center = center + Offset(35f, -15f))
}
