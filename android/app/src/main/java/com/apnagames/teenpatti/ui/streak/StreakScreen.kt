package com.apnagames.teenpatti.ui.streak

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// ── Colours ────────────────────────────────────────────────────────────────────

private val BgDeep       = Color(0xFF1A0A0A)
private val BgCard       = Color(0xFF2A0F0F)
private val BarFilled    = Color(0xFFFFCC00)
private val BarEmpty     = Color(0xFF4A2020)
private val TextPrimary  = Color.White
private val TextSub      = Color(0xFFCCAAAA)

private val TierBronze  = Color(0xFFCD7F32)
private val TierSilver  = Color(0xFFC0C0C0)
private val TierGold    = Color(0xFFFFD700)
private val TierDiamond = Color(0xFFB9F2FF)

private fun tierColor(tier: MilestoneTier) = when (tier) {
    MilestoneTier.BRONZE  -> TierBronze
    MilestoneTier.SILVER  -> TierSilver
    MilestoneTier.GOLD    -> TierGold
    MilestoneTier.DIAMOND -> TierDiamond
}

// ── Internal list item model ───────────────────────────────────────────────────

private sealed interface StreakListItem {
    data object Anchor : StreakListItem
    data class CurrentPos(val day: Int) : StreakListItem
    data class Milestone(val item: MilestoneUiItem) : StreakListItem
}

// ── Main screen ────────────────────────────────────────────────────────────────

@Composable
fun StreakScreen(
    state: StreakUiState,
    onBack: () -> Unit,
    onClaimMilestone: (dayNo: Int, tier: MilestoneTier) -> Unit,
    onClearSuccess: () -> Unit,
    onRefresh: () -> Unit
) {
    var showInfo by remember { mutableStateOf(false) }

    // Build the ordered item list (bottom to top):
    // [Anchor, ...milestones below current..., CurrentPos, ...milestones above..., ...]
    val listItems = remember(state.milestones, state.currentStreakDay) {
        buildList {
            add(StreakListItem.Anchor)
            var currentPosInserted = false
            state.milestones.forEach { m ->
                if (!currentPosInserted && m.dayNo > state.currentStreakDay) {
                    add(StreakListItem.CurrentPos(state.currentStreakDay))
                    currentPosInserted = true
                }
                add(StreakListItem.Milestone(m))
            }
            if (!currentPosInserted) {
                add(StreakListItem.CurrentPos(state.currentStreakDay))
            }
        }
    }

    // The LazyColumn uses reverseLayout=true so index 0 (Anchor) appears at the bottom.
    // Initial scroll: bring the current-position item into view.
    val listState = rememberLazyListState()
    val currentPosIndex = remember(listItems) {
        listItems.indexOfFirst { it is StreakListItem.CurrentPos }
    }
    LaunchedEffect(currentPosIndex) {
        if (currentPosIndex >= 0) {
            // Scroll so the current-position badge is roughly in the centre of the screen.
            listState.scrollToItem(
                index = maxOf(0, currentPosIndex - 2),
                scrollOffset = 0
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ──────────────────────────────────────────────────────
            TopBar(
                onBack    = onBack,
                onInfo    = { showInfo = true },
            )

            // ── Hero ─────────────────────────────────────────────────────────
            HeroSection(
                streakDay = state.currentStreakDay,
                daysUntilNext = state.daysUntilNextMilestone,
                hasClaimable  = state.hasClaimable
            )

            // ── Timeline ─────────────────────────────────────────────────────
            LazyColumn(
                state         = listState,
                reverseLayout = true,
                modifier      = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start  = 16.dp,
                    end    = 16.dp,
                    top    = 16.dp,
                    bottom = 24.dp
                )
            ) {
                items(
                    items = listItems,
                    key   = { item ->
                        when (item) {
                            is StreakListItem.Anchor     -> "anchor"
                            is StreakListItem.CurrentPos -> "current"
                            is StreakListItem.Milestone  -> "m_${item.item.dayNo}"
                        }
                    }
                ) { item ->
                    val isTopItem   = item == listItems.last()
                    val isBottomItem = item == listItems.first()

                    when (item) {
                        is StreakListItem.Anchor -> {
                            AnchorItem(filledAbove = state.currentStreakDay > 0)
                        }
                        is StreakListItem.CurrentPos -> {
                            CurrentPositionItem(
                                day         = item.day,
                                filledBelow = true,
                                filledAbove = false
                            )
                        }
                        is StreakListItem.Milestone -> {
                            val m = item.item
                            val filledBelow = m.dayNo <= state.currentStreakDay
                            val filledAbove = run {
                                val idx = listItems.indexOf(item)
                                val above = listItems.getOrNull(idx + 1)
                                when (above) {
                                    is StreakListItem.Milestone   -> above.item.dayNo <= state.currentStreakDay
                                    is StreakListItem.CurrentPos  -> false
                                    else                          -> false
                                }
                            }
                            MilestoneRow(
                                milestone   = m,
                                filledBelow = filledBelow,
                                filledAbove = filledAbove,
                                isTop       = isTopItem,
                                onClaim     = { onClaimMilestone(m.dayNo, m.tier) }
                            )
                        }
                    }
                }
            }
        }

        // ── Claim success overlay ────────────────────────────────────────────
        state.claimSuccess?.let { success ->
            ClaimSuccessOverlay(
                data     = success,
                onDismiss = onClearSuccess
            )
        }
    }

    // ── Info dialog ──────────────────────────────────────────────────────────
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            containerColor   = Color(0xFF2A0F0F),
            title = {
                Text("How Streaks Work", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Log in every day to build your streak. When you reach a milestone " +
                            "day (3, 7, 14, 30…), tap CLAIM to collect your chip reward.\n\n" +
                            "Miss a day and your streak resets to 0 — but claimed milestone " +
                            "rewards are yours to keep!",
                    color    = TextSub,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) {
                    Text("Got it", color = TierGold, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

// ── Top bar ────────────────────────────────────────────────────────────────────

@Composable
private fun TopBar(
    onBack: () -> Unit,
    onInfo: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2A0000))
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
        }
        Text(
            text       = "STREAKS",
            color      = TierGold,
            fontWeight = FontWeight.ExtraBold,
            fontSize   = 18.sp,
            letterSpacing = 2.sp,
            modifier   = Modifier.align(Alignment.Center)
        )
        Row(modifier = Modifier.align(Alignment.CenterEnd)) {
            IconButton(onClick = onInfo) {
                Icon(Icons.Default.Info, contentDescription = "Info", tint = TextSub)
            }
        }
    }
}

// ── Hero section ───────────────────────────────────────────────────────────────

@Composable
private fun HeroSection(
    streakDay: Int,
    daysUntilNext: Int,
    hasClaimable: Boolean
) {
    Column(
        modifier            = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3D0000), Color(0xFF1A0A0A))
                )
            )
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Flame badge
        Box(
            modifier         = Modifier
                .size(80.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFFCC00), Color(0xFFFF6600))),
                    CircleShape
                )
                .border(3.dp, TierGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector        = Icons.Default.LocalFireDepartment,
                contentDescription = null,
                tint               = Color.White,
                modifier           = Modifier.size(44.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text       = if (streakDay > 0) "$streakDay Day${if (streakDay > 1) "s" else ""}" else "Start Your Streak!",
            color      = TextPrimary,
            fontWeight = FontWeight.ExtraBold,
            fontSize   = 26.sp
        )

        Text(
            text      = when {
                streakDay == 0      -> "Log in daily to earn milestone rewards."
                hasClaimable        -> "You have rewards ready to claim!"
                daysUntilNext == 1  -> "One more day until your next reward!"
                daysUntilNext > 1   -> "$daysUntilNext more days until your next reward."
                else                -> "Congratulations for $streakDay days of streaks!"
            },
            color     = TextSub,
            fontSize  = 13.sp,
            textAlign = TextAlign.Center,
            modifier  = Modifier.padding(horizontal = 24.dp)
        )
    }
}

// ── Timeline items ─────────────────────────────────────────────────────────────

/** Bottom anchor — "Start From Here >>" with the Day 0 label. */
@Composable
private fun AnchorItem(filledAbove: Boolean) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .height(72.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: label
        Text(
            text       = "Start From Here  >>",
            color      = TextSub,
            fontSize   = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier   = Modifier.weight(1f)
        )
        // Right: bar end + day 0 label
        BarColumn(
            filledBelow  = false,
            filledAbove  = filledAbove,
            isAnchor     = true,
            dayLabel     = "0",
            barHeightTop = 0.5f,
            barHeightBot = 0f
        )
    }
}

/** Floating "Day X" badge marking the current position between milestones. */
@Composable
private fun CurrentPositionItem(
    day: Int,
    filledBelow: Boolean,
    filledAbove: Boolean
) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Day badge
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF8B2020))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text       = "Day $day",
                    color      = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 13.sp
                )
                if (day > 0) {
                    Icon(
                        imageVector        = Icons.Default.Check,
                        contentDescription = null,
                        tint               = Color(0xFF4CAF50),
                        modifier           = Modifier.size(14.dp)
                    )
                }
            }
        }
        // Right: bar (transition point — filled below, empty above)
        BarColumn(
            filledBelow  = filledBelow,
            filledAbove  = filledAbove,
            isAnchor     = false,
            dayLabel     = null,
            barHeightTop = 0.5f,
            barHeightBot = 0.5f
        )
    }
}

/** One milestone card row. */
@Composable
private fun MilestoneRow(
    milestone: MilestoneUiItem,
    filledBelow: Boolean,
    filledAbove: Boolean,
    isTop: Boolean,
    onClaim: () -> Unit
) {
    val color = tierColor(milestone.tier)

    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ── Left: gift card ────────────────────────────────────────────────
        GiftCard(
            milestone = milestone,
            color     = color,
            onClaim   = onClaim,
            modifier  = Modifier.weight(1f)
        )

        Spacer(Modifier.width(8.dp))

        // ── Right: bar + milestone marker ──────────────────────────────────
        BarColumn(
            filledBelow  = filledBelow,
            filledAbove  = filledAbove,
            isAnchor     = false,
            dayLabel     = milestone.dayNo.toString(),
            barHeightTop = if (isTop) 0.5f else 1f,
            barHeightBot = 0.5f,
            markerColor  = color,
            showChipIcon = true
        )
    }
}

/** The gift box card on the left side of each milestone row. */
@Composable
private fun GiftCard(
    milestone: MilestoneUiItem,
    color: Color,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha = if (milestone.status == MilestoneStatus.LOCKED) 0.45f else 1f

    Box(
        modifier = modifier
            .height(110.dp)
            .clip(RoundedCornerShape(14.dp))
            .alpha(alpha)
            .background(
                Brush.linearGradient(
                    listOf(color.copy(alpha = 0.25f), Color(0xFF1A0A0A))
                )
            )
            .then(
                if (milestone.status == MilestoneStatus.CLAIMABLE)
                    Modifier.border(
                        width  = 1.5.dp,
                        brush  = Brush.linearGradient(listOf(color, color.copy(alpha = 0.3f))),
                        shape  = RoundedCornerShape(14.dp)
                    )
                else Modifier
            )
            .padding(12.dp)
    ) {
        Column(
            modifier            = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Label + tier badge
            Row(
                modifier            = Modifier.fillMaxWidth(),
                verticalAlignment   = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text       = milestone.label,
                    color      = color,
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 11.sp,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
                Text(
                    text       = milestone.tier.name,
                    color      = color.copy(alpha = 0.7f),
                    fontSize   = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Gift icon with status overlay
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector        = Icons.Default.CardGiftcard,
                    contentDescription = null,
                    tint               = color,
                    modifier           = Modifier.size(36.dp)
                )
                if (milestone.status == MilestoneStatus.CLAIMED) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(Color(0xFF4CAF50), CircleShape)
                            .align(Alignment.BottomEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint     = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
                if (milestone.status == MilestoneStatus.LOCKED) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(Color(0x99000000), CircleShape)
                            .align(Alignment.BottomEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint     = TextSub,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }

            // Chip reward amount
            Text(
                text       = formatChips(milestone.rewardChips),
                color      = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize   = 12.sp
            )

            // CLAIM button (only when claimable)
            if (milestone.status == MilestoneStatus.CLAIMABLE) {
                Button(
                    onClick  = onClaim,
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = color),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        text       = "CLAIM",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize   = 11.sp,
                        color      = Color.Black
                    )
                }
            }
        }
    }
}

// ── Bar column ─────────────────────────────────────────────────────────────────

/**
 * The vertical bar segment on the right side of each timeline row.
 * [filledBelow] / [filledAbove] determine which half is gold vs dark.
 * [dayLabel] is shown to the right of the milestone marker.
 */
@Composable
private fun BarColumn(
    filledBelow: Boolean,
    filledAbove: Boolean,
    isAnchor: Boolean,
    dayLabel: String?,
    barHeightTop: Float = 1f,
    barHeightBot: Float = 1f,
    markerColor: Color = BarFilled,
    showChipIcon: Boolean = false
) {
    val barWidth = 4.dp
    val markerSize = 10.dp

    Box(
        modifier          = Modifier
            .width(72.dp)
            .height(110.dp),
        contentAlignment  = Alignment.Center
    ) {
        // ── Vertical bar ──────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .width(barWidth)
                .fillMaxSize()
                .align(Alignment.Center)
                .drawBehind {
                    val totalH = size.height
                    val midY   = totalH / 2f
                    val w      = size.width

                    // Lower half
                    if (barHeightBot > 0f) {
                        drawLine(
                            color      = if (filledBelow) BarFilled else BarEmpty,
                            start      = Offset(w / 2, midY),
                            end        = Offset(w / 2, totalH * (1f - (1f - barHeightBot) / 2f)),
                            strokeWidth = w,
                            cap        = StrokeCap.Round
                        )
                    }
                    // Upper half
                    if (barHeightTop > 0f) {
                        drawLine(
                            color      = if (filledAbove) BarFilled else BarEmpty,
                            start      = Offset(w / 2, midY),
                            end        = Offset(w / 2, totalH * ((1f - barHeightTop) / 2f)),
                            strokeWidth = w,
                            cap        = StrokeCap.Round
                        )
                    }
                }
        )

        // ── Milestone marker + label ───────────────────────────────────────
        if (dayLabel != null) {
            Row(
                modifier          = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // The dot / chip icon on the bar
                Box(
                    modifier = Modifier
                        .size(if (showChipIcon) 22.dp else markerSize)
                        .background(
                            if (filledBelow) markerColor else BarEmpty,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (showChipIcon) {
                        Icon(
                            imageVector        = Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint               = if (filledBelow) Color.Black else TextSub,
                            modifier           = Modifier.size(12.dp)
                        )
                    }
                }

                // Day number
                Text(
                    text       = dayLabel,
                    color      = if (filledBelow) BarFilled else TextSub,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 12.sp
                )
            }
        }
    }
}

// ── Claim success overlay ──────────────────────────────────────────────────────

@Composable
private fun ClaimSuccessOverlay(
    data: ClaimSuccessData,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties       = DialogProperties(dismissOnClickOutside = true)
    ) {
        Surface(
            shape           = RoundedCornerShape(24.dp),
            color           = Color(0xFF1A0A0A),
            tonalElevation  = 0.dp,
            shadowElevation = 0.dp,
            modifier        = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val color = tierColor(data.tier)

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(color.copy(alpha = 0.2f), CircleShape)
                        .border(2.dp, color, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector        = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint               = color,
                        modifier           = Modifier.size(40.dp)
                    )
                }

                Text(
                    text       = "Milestone Claimed!",
                    color      = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize   = 22.sp
                )

                Text(
                    text      = "Day ${data.dayNo} milestone reward",
                    color     = TextSub,
                    fontSize  = 13.sp
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.copy(alpha = 0.15f))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        text       = "+${formatChips(data.chipsAwarded)} chips",
                        color      = color,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize   = 20.sp
                    )
                }

                // Persona multiplier badge — only when > 1.0
                if (data.personaMultiplier > 1.0) {
                    val tierName = data.tier.name.lowercase()
                        .replaceFirstChar { it.uppercase() }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(color.copy(alpha = 0.12f))
                            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text      = "%.2g× $tierName persona bonus applied".format(data.personaMultiplier),
                            color     = color,
                            fontSize  = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick  = onDismiss,
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = color),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Awesome!", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ── Helpers ────────────────────────────────────────────────────────────────────

private fun formatChips(chips: Long): String = when {
    chips >= 1_000_000 -> "${chips / 1_000_000}M"
    chips >= 1_000     -> "${chips / 1_000}K"
    else               -> chips.toString()
}
