package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Animates a chip from [startDp] to [endDp] along an easing curve. Calls [onArrival] when done.
 */
@Composable
fun BetChipFly(
    startDp: Offset,
    endDp: Offset,
    chipSize: Dp,
    amount: Long? = null,
    durationMs: Int = AnimationSpecs.durationAction,
    onArrival: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(
            1f, tween(durationMillis = durationMs, easing = AnimationSpecs.standardEasing)
        )
        onArrival()
    }

    val t = progress.value
    val midX = (startDp.x + endDp.x) / 2f
    val midY = (startDp.y + endDp.y) / 2f
    val distance = hypot(endDp.x - startDp.x, endDp.y - startDp.y)
    val arcLift = (distance * 0.12f).coerceIn(22f, 80f)
    val control = Offset(midX, minOf(startDp.y, endDp.y, midY) - arcLift)
    val oneMinusT = 1f - t
    val x = oneMinusT * oneMinusT * startDp.x + 2 * oneMinusT * t * control.x + t * t * endDp.x
    val y = oneMinusT * oneMinusT * startDp.y + 2 * oneMinusT * t * control.y + t * t * endDp.y
    val scale = when {
        t < 0.75f -> 0.95f + 0.12f * (1f - abs(t - 0.35f) / 0.35f).coerceIn(0f, 1f)
        t < 0.92f -> 1.0f + ((t - 0.75f) / 0.17f) * 0.10f
        else -> 1.10f - ((t - 0.92f) / 0.08f) * 0.10f
    }.coerceIn(0.95f, 1.10f)
    val tilt = ((endDp.x - startDp.x).coerceIn(
        -260f, 260f
    ) / 260f) * 8f * (1f - abs(t - 0.5f) * 2f).coerceIn(0f, 1f)

    Box(
        modifier = modifier.offset(x.dp, y.dp), contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = tilt
                alpha = if (t < 0.08f) 0.65f + (t / 0.08f) * 0.35f else 1f
            }, contentAlignment = Alignment.Center
        ) {
            if (amount != null) {
                val pillShape = RoundedCornerShape(50)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.sdp),
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xAA121212), Color(0xAA121212))
                            ), shape = pillShape
                        )
                        .border(
                            width = 1.sdp, brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFD08100)
                                )
                            ), shape = pillShape
                        )
                        .padding(horizontal = 10.sdp, vertical = 4.sdp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_chip),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.sdp)
                    )
                    OutlinedShadowText(
                        text = "%,d".format(amount),
                        shadowColor = Color("#121212".toColorInt()),
                        fontSize = 14.ssp
                    )
                }
            } else {
                Chip(modifier = Modifier.size(chipSize))
            }
        }
    }
}
