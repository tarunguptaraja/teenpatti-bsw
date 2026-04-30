package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.ui.theme.AnimationSpecs
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import kotlinx.coroutines.delay

/**
 * Animates a chip image and amount label from [startDp] to [endDp].
 * Duration is tuned so the user can see and read the amount (e.g. boot collection after settlement).
 * [startDelayMs] staggers multiple flies so each amount is readable.
 */
@Composable
fun CoinCollectionFly(
    startDp: Offset,
    endDp: Offset,
    amount: Long,
    coinSize: Dp = 40.dp,
    durationMs: Int = 2_400,
    startDelayMs: Int = 0,
    onArrival: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(startDelayMs.toLong())
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            tween(durationMillis = durationMs, easing = AnimationSpecs.standardEasing)
        )
        onArrival()
    }

    val x = startDp.x + (endDp.x - startDp.x) * progress.value
    val y = startDp.y + (endDp.y - startDp.y) * progress.value
    val amountText = "%,d".format(amount)
    val boxSize = coinSize * 1.8f
    val halfBox = boxSize / 2

    Box(
        modifier = modifier
            .offset((x - halfBox.value).dp, (y - halfBox.value).dp)
            .size(boxSize),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.coins),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(coinSize)
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelMedium,
                color = TeenPattiPalette.goldLight
            )
        }
    }
}
