package com.apnagames.teenpatti.ui.luckycards

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.apnagames.teenpatti.domain.model.Card
import com.apnagames.teenpatti.ui.table.components.CardBack

@Composable
fun LuckyCardFace(
    card: Card?,
    modifier: Modifier = Modifier,
    sizeW: Dp = LuckyCardsTokens.cardSizeW,
    sizeH: Dp = LuckyCardsTokens.cardSizeH
) {
    val context = LocalContext.current
    if (card == null) {
        CardBack(modifier = modifier.size(sizeW, sizeH))
        return
    }
    val label = card.shortLabel()
    val resId = remember(label) { resolveCardResId(context, label) }
    if (resId != null) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(sizeW, sizeH)
        )
    } else {
        CardBack(modifier = modifier.size(sizeW, sizeH))
    }
}

private fun resolveCardResId(context: Context, label: String): Int? {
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
