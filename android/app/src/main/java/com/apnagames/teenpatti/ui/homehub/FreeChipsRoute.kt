package com.apnagames.teenpatti.ui.homehub

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.AdMilestone
import com.apnagames.teenpatti.data.AdRewardLadderStore
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.data.ads.AdRewardManager
import com.apnagames.teenpatti.presentation.adrewardladder.AdRewardLadderUiState
import com.apnagames.teenpatti.presentation.adrewardladder.AdRewardLadderViewModel
import com.apnagames.teenpatti.presentation.adrewardladder.MilestoneDisplayState
import com.apnagames.teenpatti.presentation.adrewardladder.MilestoneRowState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.utils.ChipAnimationHelper
import com.apnagames.teenpatti.utils.formatChips
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

private val ScreenBackground = Color("#3D1044".toColorInt())

/** Active and locked milestones share the same card fill. */
private val CardBackground = Color("#1669CE".toColorInt())

/** Claimed — monochrome card (black/white/grey only). */
private val CardBackgroundClaimed = Color(0xFF282828)
private val CardBorderClaimed = Color(0xFFFFD400)
private val ClaimedStatusPillBg = Color(0xFF4D9DFF)

/** Desaturates claimed-row content so bitmaps and tints read monochrome. */
private val ClaimedGreyscaleMatrix = ColorMatrix().apply { setToSaturation(0f) }
private val ActionGreen = Color("#2ECD1D".toColorInt())
private val ProgressYellow = Color("#FFD700".toColorInt())

/** Inactive rail + locked step digits (pink/purple per design). */
private val RailInactive = Color(0xFF0E1760)
private val LockedStepNumberColor = Color(0xFF8ED9FF)

/** Connector above row [index] links row [index-1] to [index]; yellow when lower step (row index) is done and the tier above is active or done. */
private fun isConnectorSegmentHighlighted(
    reversedMilestones: List<MilestoneRowState>, index: Int
): Boolean {
    if (index <= 0) return false
    val lower = reversedMilestones[index]
    val upper = reversedMilestones[index - 1]
    return lower.state == MilestoneDisplayState.Claimed && (upper.state == MilestoneDisplayState.CurrentTarget || upper.state == MilestoneDisplayState.Claimed)
}

private fun formatCountdownHhMmSs(millis: Long): String {
    val totalSec = (millis / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

@Composable
fun FreeChipsRoute(onBack: () -> Unit) {
    val vm: AdRewardLadderViewModel = viewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val soundManager = remember { GameSoundManager(context) }
    var currentTargetCenter by remember { mutableStateOf(Offset.Zero) }

//    LaunchedEffect(Unit) { vm.loadState() }

    FreeChipsScreen(
        state = state,
        onBack = onBack,
        onWatchAd = {
            val activity = context as? Activity
            if (activity != null) {
                var pendingReward = false
                AdRewardManager.show(
                    activity = activity,
                    adContext = "free_chips",
                    onRewarded = {
                        pendingReward = true
                    },
                    onDismissed = {
                        if (pendingReward) {
                            vm.onAdCompleted()
                            WalletRepository.requestRefresh()
                            ChipAnimationHelper.playCollectAnimation(
                                context, currentTargetCenter.x, currentTargetCenter.y,
                                soundManager = soundManager
                            )
                        }
                    },
                    onNoAdReady = {
                        Toast.makeText(context, "Ad is not available right now", Toast.LENGTH_SHORT)
                            .show()
                        WalletRepository.requestRefresh()
                    },
                )
            } else {
                // No foreground Activity: skip rewarded-ad flow without incrementing "watched" counters.
                WalletRepository.requestRefresh()
            }
        },
        currentTargetCenter = { currentTargetCenter },
        onTargetPositionKnown = { currentTargetCenter = it })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FreeChipsScreen(
    state: AdRewardLadderUiState,
    onBack: () -> Unit,
    onWatchAd: () -> Unit,
    currentTargetCenter: () -> Offset = { Offset.Zero },
    onTargetPositionKnown: (Offset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var remainingMs by remember { mutableLongStateOf(AdRewardLadderStore.millisUntilReset()) }
    LaunchedEffect(Unit) {
        remainingMs = AdRewardLadderStore.millisUntilReset()
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            remainingMs = AdRewardLadderStore.millisUntilReset()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F)
                    )
                )
            )
    ) {
        // Header: back, "Free Chips", Resets in HH:MM:SS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E2C99))
                .padding(horizontal = 8.sdp, vertical = 8.sdp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onBack)
            ) {
                Image(
                    painter = painterResource(R.drawable.icon_arrow_left),
                    contentDescription = "Button Back",
                    modifier = Modifier.size(24.sdp)
                )
                Text(
                    text = "Free Chips",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.ssp,
                    fontFamily = montserrat
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.sdp))
                    .background(Color(0xFF0E1760))
                    .border(1.sdp, Color(0xFF8EC1FF), RoundedCornerShape(20.sdp))
                    .padding(horizontal = 12.sdp, vertical = 3.sdp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.icon_timer),
                    contentDescription = null,
                    modifier = Modifier.size(12.sdp)
                )
                Text(
                    text = "  Resets in: ",
                    color = Color.White,
                    fontSize = 8.ssp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = montserrat
                )
                Text(
                    text = "${formatCountdownHhMmSs(remainingMs)}",
                    color = ProgressYellow,
                    style = TextStyle(
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = montserrat,
                        fontFeatureSettings = "tnum" //fixes width jumping
                    )
                )
            }
        }

        HorizontalDivider(
            color = Color("#28ADF0".toColorInt()), thickness = 1.sdp
        )

        // Reward ladder (reverse so first milestone is at bottom)
        val reversedMilestones = state.milestones.reversed()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.sdp)
        ) {
            reversedMilestones.forEachIndexed { index, rowState ->
                val stepNumber = rowState.milestone.adsRequired
                val isFirst = index == 0
                val isMilestoneBig = rowState.milestone.isMileStoneBig

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (rowState.state == MilestoneDisplayState.CurrentTarget) {
                        Modifier.bringIntoViewRequester(bringIntoViewRequester)
                    } else Modifier
                ) {
                    // Left: progress line + step circle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(44.sdp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(8.sdp)
                                .height(if (isMilestoneBig) 34.sdp else 4.sdp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        if (isConnectorSegmentHighlighted(
                                                reversedMilestones, index
                                            )
                                        ) ProgressYellow
                                        else RailInactive
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.sdp)
                                    .background(Color(0xFF8EC1FF))
                                    .align(Alignment.CenterStart)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.sdp)
                                    .background(Color(0xFF8EC1FF))
                                    .align(Alignment.CenterEnd)
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center, modifier = Modifier.size(36.sdp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.icon_container),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.matchParentSize()
                            )
                            when (rowState.state) {
                                MilestoneDisplayState.Claimed -> {
                                    Image(
                                        painter = painterResource(R.drawable.icon_tick),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.sdp)
                                    )
                                }

                                MilestoneDisplayState.CurrentTarget -> {
                                    Text(
                                        text = stepNumber.toString(),
                                        color = ProgressYellow,
                                        fontSize = 14.ssp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = montserrat
                                    )
                                }

                                MilestoneDisplayState.Locked -> {
                                    Text(
                                        text = stepNumber.toString(),
                                        color = LockedStepNumberColor,
                                        fontSize = 14.ssp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = montserrat
                                    )
                                }
                            }
                        }

                        if (index != reversedMilestones.size - 1) {
                            Box(
                                modifier = Modifier
                                    .width(8.sdp)
                                    .height(if (isMilestoneBig) 16.sdp else 2.sdp)
                                    .background(Color.Black)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            if (isConnectorSegmentHighlighted(
                                                    reversedMilestones, index + 1
                                                )
                                            ) ProgressYellow
                                            else RailInactive
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(1.sdp)
                                        .background(Color(0xFF8EC1FF))
                                        .align(Alignment.CenterStart)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .width(1.sdp)
                                        .background(Color(0xFF8EC1FF))
                                        .align(Alignment.CenterEnd)
                                )
                            }
                        }
                    }

                    // Reward card
                    FreeChipsRewardCard(
                        rowState = rowState,
                        adsWatchedToday = state.adsWatchedToday,
                        isMilestoneBig = isMilestoneBig,
                        onWatchAd = {
                            onWatchAd()
                        },
                        onPositionKnown = {
                            if (rowState.state == MilestoneDisplayState.CurrentTarget) {
                                onTargetPositionKnown(it)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.sdp)
                    )
                }
            }
        }

        // Bottom button: Watch X/20
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.sdp, vertical = 16.sdp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.sdp)
                    .clip(RoundedCornerShape(8.sdp))
                    .border(
                        width = 1.sdp,
                        color = if (state.canWatchMore) Color(0xFF9BFF3A) else Color.Gray,
                        shape = RoundedCornerShape(8.sdp)
                    )
                    .background(
                        if (state.canWatchMore) ActionGreen
                        else Color.Gray.copy(alpha = 0.6f)
                    )
                    .then(
                        if (state.canWatchMore) Modifier.clickable(onClick = {
                            coroutineScope.launch {
                                bringIntoViewRequester.bringIntoView()
                                delay(100)
                                onWatchAd()
                            }
                        })
                        else Modifier
                    ), contentAlignment = Alignment.Center
            ) {
                OutlinedShadowText(
                    text = if (state.canWatchMore) "Watch ${state.adsWatchedToday}/${state.dailyCap}" else "Daily limit reached",
                    shadowColor = if (state.canWatchMore) Color(0xFF0F3D0F) else Color(0xFF2A2A2A),
                    fontSize = 16.ssp
                )
            }
        }

        if (false) {// Bottom Banner Ad Space Placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.sdp),
                contentAlignment = Alignment.Center
            ) {}
        }
    }
}

@Composable
private fun FreeChipsRewardCard(
    rowState: MilestoneRowState,
    adsWatchedToday: Int,
    isMilestoneBig: Boolean,
    onWatchAd: () -> Unit,
    onPositionKnown: (Offset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isClaimed = rowState.state == MilestoneDisplayState.Claimed
    val showCheck = isClaimed
    val showVideo = rowState.state == MilestoneDisplayState.CurrentTarget
    val showLock = rowState.state == MilestoneDisplayState.Locked

    val bgColor = if (isClaimed) CardBackgroundClaimed else CardBackground

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isMilestoneBig) 80.sdp else 36.sdp),
        shape = RoundedCornerShape(8.sdp),
        color = bgColor,
        border = BorderStroke(1.sdp, if (isClaimed) Color(0xFFA9A9A9) else CardBorderClaimed),
        tonalElevation = 0.sdp,
        shadowElevation = 0.sdp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isClaimed) {
                    Modifier.graphicsLayer {
                        colorFilter = ColorFilter.colorMatrix(ClaimedGreyscaleMatrix)
                    }
                } else {
                    Modifier
                })) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (isMilestoneBig) 10.sdp else 16.sdp)
                ) {
                    Image(
                        painter = painterResource(if (isMilestoneBig) R.drawable.img_chips_pot else R.drawable.img_chips),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (isMilestoneBig) 52.sdp else 36.sdp)
                            .onGloballyPositioned { coordinates ->
                                val position = coordinates.positionInWindow()
                                val size = coordinates.size
                                onPositionKnown(
                                    Offset(
                                        position.x + size.width / 2f, position.y + size.height / 2f
                                    )
                                )
                            })
                    Spacer(modifier = Modifier.size(if (isMilestoneBig) 8.sdp else 18.sdp))
                    OutlinedShadowText(
                        text = rowState.milestone.bonusChips.formatChips(),
                        shadowColor = Color(0xFF220F5E),
                        fontSize = if (isMilestoneBig) 20.ssp else 14.ssp
                    )
                }
                val statusBoxModifier = Modifier
                    .fillMaxHeight()
                    .width(46.sdp)
                    .background(
                        when {
                            showCheck -> Color(0xFF444444)
                            showVideo -> ActionGreen
                            else -> ClaimedStatusPillBg
                        }
                    )
                Box(
                    modifier = if (showVideo) statusBoxModifier.clickable(onClick = onWatchAd) else statusBoxModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = when {
                            showCheck -> {
                                painterResource(R.drawable.icon_tick)
                            }

                            showVideo -> {
                                painterResource(R.drawable.icon_watch_ad)
                            }

                            showLock -> {
                                painterResource(R.drawable.ic_lock)
                            }

                            else -> {
                                painterResource(R.drawable.ic_lock)
                            }
                        }, contentDescription = null, modifier = Modifier.size(20.sdp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Free Chips route", widthDp = 360, heightDp = 780)
@Composable
fun FreeChipsRoutePreview() {
    TeenpattiTheme {
        FreeChipsScreen(
            state = AdRewardLadderUiState(
            adsWatchedToday = 5, dailyCap = 20, milestones = listOf(
                MilestoneRowState(AdMilestone(2, 80_000L), MilestoneDisplayState.Claimed),
                MilestoneRowState(
                    AdMilestone(5, 100_000L, true), MilestoneDisplayState.Claimed
                ),
                MilestoneRowState(
                    AdMilestone(8, 120_000L), MilestoneDisplayState.CurrentTarget
                ),
                MilestoneRowState(AdMilestone(12, 140_000L), MilestoneDisplayState.Locked),
                MilestoneRowState(AdMilestone(20, 260_000L, true), MilestoneDisplayState.Locked)
            ), canWatchMore = true
        ), onBack = {}, onWatchAd = {})
    }
}
