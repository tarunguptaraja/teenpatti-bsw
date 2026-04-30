package com.apnagames.teenpatti.ui.table.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.ui.theme.AnimationSpecs

private val ChaalRed = Color(0xFFC62828)
private val ChaalGreen = Color(0xFF2E7D32)
private val ChaalGreenBorder = Color(0xFF66BB6A)

@Composable
fun ChaalControl(
    amount: Long,
    minRaise: Long,
    maxRaise: Long,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.5f
    val amountText = formatChaalAmount(amount)
    val chaalInteractionSource = remember { MutableInteractionSource() }
    val chaalPressed by chaalInteractionSource.collectIsPressedAsState()
    val chaalPressScale = remember { Animatable(1f) }
    LaunchedEffect(chaalPressed) {
        chaalPressScale.animateTo(if (chaalPressed) 0.96f else 1f, tween(durationMillis = 90, easing = AnimationSpecs.standardEasing))
    }

    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .shadow(6.dp, RoundedCornerShape(12.dp)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ChaalGreen.copy(alpha = alpha))
                .border(2.dp, ChaalGreenBorder.copy(alpha = alpha), CircleShape)
                .clickable(enabled = enabled) { onDecrement() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Remove,
                contentDescription = "Decrease",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer(scaleX = chaalPressScale.value, scaleY = chaalPressScale.value)
                .clip(RoundedCornerShape(12.dp))
                .background(ChaalRed.copy(alpha = alpha))
                .border(1.dp, Color(0xFFFFD54F).copy(alpha = alpha), RoundedCornerShape(12.dp))
                .clickable(enabled = enabled, onClick = onConfirm, interactionSource = chaalInteractionSource, indication = null)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Chaal",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "  ",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ChaalGreen.copy(alpha = alpha))
                .border(2.dp, ChaalGreenBorder.copy(alpha = alpha), CircleShape)
                .clickable(enabled = enabled) { onIncrement() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
        }
    }
}

private fun formatChaalAmount(amount: Long): String {
    return when {
        amount >= 1_00_000 -> {
            val lakh = amount / 1_00_000
            val thousand = (amount % 1_00_000) / 1_000
            val rest = amount % 1_000
            "₹ $lakh,${thousand.toString().padStart(2, '0')},${rest.toString().padStart(3, '0')}"
        }
        amount >= 1_000 -> "₹ ${amount / 1_000},${amount % 1_000}"
        else -> "₹ $amount"
    }
}
