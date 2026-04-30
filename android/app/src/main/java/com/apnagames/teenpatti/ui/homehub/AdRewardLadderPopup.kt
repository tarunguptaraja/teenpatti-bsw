package com.apnagames.teenpatti.ui.homehub

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.ui.dailyreward.DailyRewardTokens
import com.apnagames.teenpatti.presentation.adrewardladder.AdRewardLadderUiState
import com.apnagames.teenpatti.presentation.adrewardladder.MilestoneDisplayState
import com.apnagames.teenpatti.presentation.adrewardladder.MilestoneRowState

private fun formatBonusChips(chips: Long): String {
    return when {
        chips >= 1_000_000 -> "%.1fL".format(chips / 1_000_000.0)
        chips >= 100_000 -> "%.1fL".format(chips / 100_000.0)
        chips >= 1_000 -> "${chips / 1_000}K"
        else -> chips.toString()
    }
}

private fun formatChipsWithCommas(chips: Long): String = "%,d".format(chips)

@Composable
fun AdRewardLadderPopup(
    state: AdRewardLadderUiState,
    onClose: () -> Unit,
    onWatchAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = DailyRewardTokens

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = t.popupDimAlpha)),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val config = LocalConfiguration.current
            val isPortrait = config.screenHeightDp > config.screenWidthDp
            val modalMaxWidth = if (isPortrait) maxWidth else (maxWidth * 0.5f).coerceAtMost(400.dp)
            val maxModalHeight = maxHeight * 0.88f
            Column(
                modifier = Modifier
                    .widthIn(max = modalMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(max = maxModalHeight)
                    .verticalScroll(rememberScrollState())
                    .shadow(
                        t.popupShadowElevation,
                        RoundedCornerShape(t.popupCornerRadius),
                        spotColor = t.popupShadowColor,
                        ambientColor = t.popupShadowColor
                    )
                    .clip(RoundedCornerShape(t.popupCornerRadius))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(t.popupBackgroundStart, t.popupBackgroundEnd)
                        )
                    )
                    .border(
                        t.popupBorderWidth,
                        t.popupBorderGold,
                        RoundedCornerShape(t.popupCornerRadius)
                    )
                    .padding(t.popupPaddingVertical)
            ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Watch & Earn",
                    style = MaterialTheme.typography.titleMedium,
                    color = t.popupTitleGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }

            if (state.lastRewardChips != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFB71C1C)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "You Won ${formatChipsWithCommas(state.lastRewardChips!!)} Chips",
                        style = MaterialTheme.typography.titleMedium,
                        color = t.popupTitleGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = "Thanks for watching the Ad",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.padding(bottom = 12.dp, top = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.coins),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Watch ads to get ${state.totalPossibleDisplay} FREE daily",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.95f),
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "Reset in ${state.resetCountdownText}",
                style = MaterialTheme.typography.bodySmall,
                color = t.popupStreakText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                textAlign = TextAlign.Center
            )
            if (state.rushEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                val rushText = if (state.rushActive) {
                    val tier = state.rushTierName?.takeIf { it.isNotBlank() } ?: "Rush"
                    "$tier live • ${"%.1f".format(state.rushMultiplier)}x"
                } else {
                    "Rush inactive"
                }
                val rushColor = if (state.rushActive) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.75f)
                Text(
                    text = rushText,
                    style = MaterialTheme.typography.bodySmall,
                    color = rushColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                if (state.rushNextChangeText.isNotBlank()) {
                    Text(
                        text = state.rushNextChangeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.milestones.forEach { row ->
                    MilestoneRow(row = row, adsWatchedToday = state.adsWatchedToday)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Progress: ${state.adsWatchedToday} / ${state.dailyCap} Ads",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { state.adsWatchedToday.toFloat() / state.dailyCap.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = t.popupTitleGold,
                trackColor = Color.White.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(t.popupButtonHeight)
                    .clip(RoundedCornerShape(t.buttonCornerRadius))
                    .background(
                        Brush.horizontalGradient(
                            colors = if (state.canWatchMore) listOf(t.popupUpsellPrimaryStart, t.popupUpsellPrimaryEnd)
                            else listOf(Color.Gray.copy(alpha = 0.6f), Color.Gray.copy(alpha = 0.4f))
                        )
                    )
                    .then(
                        if (state.canWatchMore) Modifier.clickable(onClick = onWatchAd)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.canWatchMore) "▶  Watch Ad & Get ${formatBonusChips(state.effectiveRewardChips)}" else "Daily limit reached",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (state.canWatchMore) t.popupUpsellPrimaryText else Color.White.copy(alpha = 0.9f)
                )
            }
            }
        }
    }
}

@Composable
private fun MilestoneRow(
    row: MilestoneRowState,
    adsWatchedToday: Int = 0,
    modifier: Modifier = Modifier
) {
    val t = DailyRewardTokens
    val (bgColor, contentColor, status, showLock) = when (row.state) {
        MilestoneDisplayState.Locked -> Quad(
            Color.White.copy(alpha = 0.06f),
            Color.White.copy(alpha = 0.5f),
            "Locked",
            true
        )
        MilestoneDisplayState.CurrentTarget -> Quad(
            t.popupTitleGold.copy(alpha = 0.15f),
            t.popupTitleGold,
            "Progress: $adsWatchedToday/${row.milestone.adsRequired}",
            false
        )
        MilestoneDisplayState.Claimed -> Quad(
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.85f),
            "✓",
            false
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Bonus ${formatBonusChips(row.milestone.bonusChips)}",
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showLock) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = t.popupTitleGold.copy(alpha = 0.9f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = status,
                color = contentColor.copy(alpha = if (row.state == MilestoneDisplayState.Claimed) 0.9f else 0.8f),
                fontSize = 12.sp
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
