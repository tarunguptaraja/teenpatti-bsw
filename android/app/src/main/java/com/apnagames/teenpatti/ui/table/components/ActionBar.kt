package com.apnagames.teenpatti.ui.table.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.ui.theme.TeenPattiPalette
import com.apnagames.teenpatti.presentation.table.TableUiAction
import com.apnagames.teenpatti.presentation.table.TableUiState
import com.apnagames.teenpatti.ui.theme.AnimationSpecs

@Composable
fun ActionBar(
    state: TableUiState,
    onAction: (TableUiAction) -> Unit,
    onRaise: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionButton(
            text = "Call",
            enabled = state.canCall,
            onClick = { onAction(TableUiAction.CallClicked) },
            modifier = Modifier.weight(1f)
        )

        ActionButton(
            text = "Raise",
            enabled = state.canRaise,
            onClick = onRaise,
            modifier = Modifier.weight(1f)
        )

        ActionButton(
            text = "Pack",
            enabled = state.canPack,
            onClick = { onAction(TableUiAction.PackClicked) },
            modifier = Modifier.weight(1f)
        )

        ActionButton(
            text = "See",
            enabled = state.canSee,
            onClick = { onAction(TableUiAction.SeeClicked) },
            modifier = Modifier.weight(1f)
        )

        ActionButton(
            text = "Show",
            enabled = state.canShow,
            onClick = { onAction(TableUiAction.ShowClicked) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.5f
    val shape = RoundedCornerShape(28.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val pressScale = remember { Animatable(1f) }
    LaunchedEffect(isPressed) {
        pressScale.animateTo(if (isPressed) 0.96f else 1f, tween(durationMillis = 90, easing = AnimationSpecs.standardEasing))
    }
    val glowAlpha = if (enabled && isHovered) 0.7f else 0f

    Box(
        modifier = modifier
            .height(44.dp)
            .hoverable(interactionSource = interactionSource)
            .graphicsLayer(
                alpha = alpha,
                scaleX = pressScale.value,
                scaleY = pressScale.value
            )
            .border(
                width = if (enabled) 3.dp else 0.dp,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = shape
            )
            .then(
                if (glowAlpha > 0f) Modifier.border(2.dp, TeenPattiPalette.goldLight.copy(alpha = glowAlpha), shape)
                else Modifier
            )
            .clickable(enabled = enabled, onClick = onClick, interactionSource = interactionSource, indication = null),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.button),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}
