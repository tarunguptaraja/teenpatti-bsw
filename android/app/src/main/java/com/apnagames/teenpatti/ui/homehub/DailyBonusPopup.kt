package com.apnagames.teenpatti.ui.homehub

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.DailyRewardStore
import com.apnagames.teenpatti.data.DayReward
import com.apnagames.teenpatti.data.ads.AdRewardManager
import com.apnagames.teenpatti.presentation.dailyreward.DailyRewardUiState
import com.apnagames.teenpatti.presentation.dailyreward.DailyRewardViewModel
import com.apnagames.teenpatti.presentation.dailyreward.DayCardState
import com.apnagames.teenpatti.presentation.dailyreward.DayCardStatus
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.dailyreward.DailyRewardTokens
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.utils.ChipAnimationHelper
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

@Composable
fun DailyBonusPopup(
    onDismiss: () -> Unit,
    onWalletRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    vm: DailyRewardViewModel = viewModel(),
) {
    val state: DailyRewardUiState by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soundManager = remember { GameSoundManager(context) }

    var isProcessing by remember { mutableStateOf(false) }
    var activeCardCenter by remember { mutableStateOf<Offset?>(null) }

    val multiplierAvailable =
        state.canClaimToday && state.videoDoubleEnabled && !DailyRewardStore.isMultiplierUsedToday()

    BackHandler(enabled = !isProcessing) {
        onDismiss()
    }

    // Close popup after successful claim.
    LaunchedEffect(state.claimSuccess) {
        if (!state.claimSuccess) return@LaunchedEffect
        vm.clearClaimSuccess()
        onWalletRefresh()
        delay(1000L)
        onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = DailyRewardTokens.popupDimAlpha))
            .clickable(enabled = !isProcessing) { onDismiss() }, contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .wrapContentHeight()
                .widthIn(max = 380.sdp)
                .padding(horizontal = 16.sdp)
                .clickable(enabled = !isProcessing) { /* Consume outside clicks */ }) {
            // Title pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.sdp, bottom = 8.sdp)
                    .zIndex(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.sdp))
                        .background(Color(0xFF1E58D7))
                        .border(2.sdp, Color(0xFFF9EA6E), RoundedCornerShape(10.sdp))
                        .padding(horizontal = 22.sdp, vertical = 8.sdp),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedShadowText(
                        text = "Daily Bonus", shadowColor = Color(0xFF220F5E), fontSize = 20.ssp
                    )
                }
            }
            PopupContent(
                state = state,
                multiplierAvailable = multiplierAvailable,
                isProcessing = isProcessing,
                onActiveCardCenter = { center -> activeCardCenter = center },
                onCollect = {
                    if (isProcessing) return@PopupContent
                    isProcessing = true

                    activeCardCenter?.let { center ->
                        ChipAnimationHelper.playCollectAnimation(
                            context = context, startX = center.x, startY = center.y,
                            soundManager = soundManager
                        )
                    }

                    scope.launch {
                        vm.onCollectClicked()
                        val popup = awaitRewardPopup(vm, predicate = { true })
                        if (popup != null) {
                            vm.onPopupContinue()
                        } else {
                            isProcessing = false
                        }
                    }
                },
                onCollect2x = {
                    if (isProcessing || !multiplierAvailable) return@PopupContent
                    isProcessing = true
                    scope.launch {
                        vm.onCollectClicked()
                        val popup = awaitRewardPopup(vm, predicate = { it.canOfferMultiplier })
                        if (popup == null) {
                            isProcessing = false
                            return@launch
                        }

                        val activity = context as? Activity
                        if (activity == null) {
                            // Should not happen, but avoid deadlocking the UI.
                            vm.onMultiplierVideoCompleted()
                            vm.onPopupContinue()
                            return@launch
                        }

                        var pendingReward = false
                        AdRewardManager.show(
                            activity = activity,
                            adContext = "daily_reward",
                            onRewarded = {
                                pendingReward = true
                            },
                            onDismissed = {
                                if (pendingReward) {
                                    activeCardCenter?.let { center ->
                                        ChipAnimationHelper.playCollectAnimation(
                                            context = context, startX = center.x, startY = center.y,
                                            soundManager = soundManager
                                        )
                                    }
                                    vm.onMultiplierVideoCompleted()
                                }
                                vm.onPopupContinue()
                                isProcessing = false
                            },
                            onNoAdReady = {
                                Toast.makeText(
                                    context, "Ad is not available right now", Toast.LENGTH_SHORT
                                ).show()
                                vm.onMultiplierVideoCompleted()
                                vm.onPopupContinue()
                                isProcessing = false
                            },
                        )
                    }
                })
        }
    }
}

private suspend fun awaitRewardPopup(
    vm: DailyRewardViewModel,
    predicate: (com.apnagames.teenpatti.presentation.dailyreward.RewardPopupState) -> Boolean,
    timeoutMs: Long = 4_000L,
): com.apnagames.teenpatti.presentation.dailyreward.RewardPopupState? =
    withTimeoutOrNull(timeoutMs) {
        snapshotFlow { vm.uiState.value.rewardPopup }.filterNotNull().first { predicate(it) }
    }

@Composable
private fun PopupContent(
    state: DailyRewardUiState,
    multiplierAvailable: Boolean,
    isProcessing: Boolean,
    onActiveCardCenter: (Offset) -> Unit,
    onCollect: () -> Unit,
    onCollect2x: () -> Unit,
) {
    val context = LocalContext.current
    val cardCenters = remember { mutableStateMapOf<Int, Offset>() }
    BoxWithConstraints(
        modifier = Modifier
            .offset(y = 28.sdp)
            .widthIn(min = 300.sdp)
            .clip(RoundedCornerShape(12.sdp))
            .border(
                width = DailyRewardTokens.popupBorderWidth,
                color = Color(0xFFF9EA6E),
                shape = RoundedCornerShape(12.sdp)
            )
            .background(Color(0xFF0D1D82))
            .padding(start = 16.sdp, end = 16.sdp, top = 34.sdp, bottom = 16.sdp)
    ) {
        val panelWidth = this.maxWidth
        Column(
            modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.dayCards.isEmpty()) {
                Spacer(modifier = Modifier.height(16.sdp))
                CircularProgressIndicator(color = DailyRewardTokens.popupBorderGold)
                Spacer(modifier = Modifier.height(16.sdp))
            } else {
                val cardsByDay = state.dayCards.associateBy { it.day }
                val activeDay = state.streakDay

                val getModifierForDay: (Int) -> Modifier = { day ->
                    Modifier.onGloballyPositioned { coordinates ->
                        val size = coordinates.size
                        val position = coordinates.positionInWindow()
                        val center = Offset(
                            position.x + size.width / 2f, position.y + size.height / 2f
                        )
                        cardCenters[day] = center

                        if (day == activeDay && cardsByDay[day]?.state == DayCardStatus.ACTIVE) {
                            onActiveCardCenter(center)
                        }
                    }
                }

                val panelWidth = panelWidth
                val gap = 6.sdp
                val cardWidth = ((panelWidth - 2 * gap) / 3).coerceAtLeast(70.sdp)
                val cardTopHeight = 64.sdp
                val cardBottomHeight = 24.sdp
                val cardCorner = 10.sdp

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DaySmallCard(
                        day = 1,
                        card = cardsByDay[1],
                        activeDay = activeDay,
                        cardWidth = cardWidth,
                        topHeight = cardTopHeight,
                        bottomHeight = cardBottomHeight,
                        corner = cardCorner,
                        modifier = getModifierForDay(1)
                    )
                    DaySmallCard(
                        day = 2,
                        card = cardsByDay[2],
                        activeDay = activeDay,
                        cardWidth = cardWidth,
                        topHeight = cardTopHeight,
                        bottomHeight = cardBottomHeight,
                        corner = cardCorner,
                        modifier = getModifierForDay(2)
                    )
                    DaySmallCard(
                        day = 3,
                        card = cardsByDay[3],
                        activeDay = activeDay,
                        cardWidth = cardWidth,
                        topHeight = cardTopHeight,
                        bottomHeight = cardBottomHeight,
                        corner = cardCorner,
                        modifier = getModifierForDay(3)
                    )
                }

                Spacer(modifier = Modifier.height(8.sdp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DaySmallCard(
                        day = 4,
                        card = cardsByDay[4],
                        activeDay = activeDay,
                        cardWidth = cardWidth,
                        topHeight = cardTopHeight,
                        bottomHeight = cardBottomHeight,
                        corner = cardCorner,
                        modifier = getModifierForDay(4)
                    )
                    DaySmallCard(
                        day = 5,
                        card = cardsByDay[5],
                        activeDay = activeDay,
                        cardWidth = cardWidth,
                        topHeight = cardTopHeight,
                        bottomHeight = cardBottomHeight,
                        corner = cardCorner,
                        modifier = getModifierForDay(5)
                    )
                    DaySmallCard(
                        day = 6,
                        card = cardsByDay[6],
                        activeDay = activeDay,
                        cardWidth = cardWidth,
                        topHeight = cardTopHeight,
                        bottomHeight = cardBottomHeight,
                        corner = cardCorner,
                        modifier = getModifierForDay(6)
                    )
                }

                Spacer(modifier = Modifier.height(8.sdp))

                val day7 = cardsByDay[7]
                DayWideCard(
                    card = day7,
                    activeDay = activeDay,
                    width = panelWidth,
                    topHeight = 84.sdp,
                    bottomHeight = 28.sdp,
                    corner = cardCorner,
                    modifier = getModifierForDay(7)
                )

                Spacer(modifier = Modifier.height(10.sdp))

                Text(
                    text = "Come daily for New Rewards!",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.ssp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.sdp),
                    fontFamily = montserrat
                )

                if (state.canClaimToday) {
                    Spacer(modifier = Modifier.height(12.sdp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.sdp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RewardButton(
                            text = "Collect",
                            enabled = state.canClaimToday && !isProcessing,
                            isPrimary = true,
                            modifier = Modifier.weight(1f)
                        ) {
                            onCollect()
                        }

                        RewardButton(
                            text = "Collect 2x",
                            enabled = multiplierAvailable && !isProcessing,
                            isPrimary = false,
                            trailingIcon = {
                                Image(
                                    painter = painterResource(R.drawable.icon_watch_ad),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.sdp)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            onCollect2x()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySmallCard(
    day: Int,
    card: DayCardState?,
    activeDay: Int,
    cardWidth: Dp,
    topHeight: Dp,
    bottomHeight: Dp,
    corner: Dp,
    modifier: Modifier = Modifier
) {
    val status = card?.state ?: DayCardStatus.LOCKED
    val amount = card?.reward?.amount ?: 0L
    val isToday = day == activeDay && status == DayCardStatus.ACTIVE
    val (topBrush, bottomColor, borderColor) = when (status) {
        DayCardStatus.ACTIVE -> Triple(
            Color(0xFF2B9315), Color(0xFF2ECD1D), Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFFFE587), Color(0xFFF38B14)
                )
            )
        )

        DayCardStatus.CLAIMED -> Triple(
            Color(0xFF1669CE), Color(0xFF2ECD1D), Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFFFE587), Color(0xFFF38B14)
                )
            )
        )

        DayCardStatus.LOCKED -> Triple(
            Color(0xFF1669CE), Color(0xFF2ECD1D), Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFFFE587), Color(0xFFF38B14)
                )
            )
        )
    }

    Box(
        modifier = modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(corner))
            .border(1.sdp, borderColor, RoundedCornerShape(corner))
            .background(Color.Transparent)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topHeight)
                    .background(topBrush),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = 6.sdp)
                ) {
                    OutlinedShadowText(
                        text = if (isToday) "Today" else "Day $day",
                        shadowColor = Color(0xFF220F5E),
                        fontSize = 12.ssp
                    )

                    Box(
                        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                    ) {
                        if (card?.state == DayCardStatus.ACTIVE) {
                            Image(
                                painter = painterResource(id = R.drawable.img_rays),
                                contentDescription = null,
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.img_chip_daily_bonus),
                            contentDescription = null,
                            modifier = Modifier
                                .size(38.sdp)
                                .padding(top = 6.sdp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bottomHeight)
                    .background(bottomColor),
                contentAlignment = Alignment.Center
            ) {
                OutlinedShadowText(
                    text = "%,d".format(amount),
                    shadowColor = Color(0xFF7edd73),
                    textColor = Color(0xFF0A4404),
                    fontSize = 12.ssp,
                    useStroke = false
                )
            }
        }
        if (status == DayCardStatus.CLAIMED) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topHeight + bottomHeight)
                    .background(Color(0xFF121212).copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = "claimed",
                    modifier = Modifier.size(38.sdp)
                )
            }
        }
    }
}

@Composable
private fun DayWideCard(
    card: DayCardState?,
    activeDay: Int,
    width: Dp,
    topHeight: Dp,
    bottomHeight: Dp,
    corner: Dp,
    modifier: Modifier = Modifier
) {
    val day = card?.day ?: 7
    val status = card?.state ?: DayCardStatus.LOCKED
    val amount = card?.reward?.amount ?: 0L
    val isToday = day == activeDay && status == DayCardStatus.ACTIVE

    val (topColor, bottomColor, borderColor) = when (status) {
        DayCardStatus.ACTIVE -> Triple(
            Color(0xFF9BFF3A), Color(0xFF2ECD1D), Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFFFE587), Color(0xFFF38B14)
                )
            )
        )

        DayCardStatus.CLAIMED -> Triple(
            Color(0xFF1669CE), Color(0xFF2ECD1D), Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFFFE587), Color(0xFFF38B14)
                )
            )
        )

        DayCardStatus.LOCKED -> Triple(
            Color(0xFF1669CE), Color(0xFF2ECD1D), Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFFFE587), Color(0xFFF38B14)
                )
            )
        )
    }

    Box(
        modifier = modifier
            .width(width)
            .clip(RoundedCornerShape(corner))
            .border(1.sdp, borderColor, RoundedCornerShape(corner))
            .background(Color.Transparent)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topHeight)
                    .background(topColor)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_chips_pot),
                        contentDescription = null,
                        modifier = Modifier
                            .size(70.sdp)
                            .offset(y = 6.sdp)
                    )
                }
                OutlinedShadowText(
                    text = if (isToday) "Today" else "Day $day",
                    shadowColor = Color(0xFF220F5E),
                    fontSize = 14.ssp,
                    boxModifier = Modifier.padding(top = 6.sdp, start = 10.sdp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bottomHeight)
                    .background(bottomColor),
                contentAlignment = Alignment.Center
            ) {
                OutlinedShadowText(
                    text = "%,d".format(amount),
                    shadowColor = Color(0xFF7edd73),
                    textColor = Color(0xFF10320C),
                    fontSize = 16.ssp,
                    useStroke = false
                )
            }
        }
    }
}

@Composable
private fun RewardButton(
    text: String,
    enabled: Boolean,
    isPrimary: Boolean,
    trailingIcon: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val (bgColor, borderColor, shadowColor) = if (isPrimary) {
        Triple(
            Color(0xFF1DBBCD), Color(0xFF3AFFFF), Color(0xFF220F5E)
        )
    } else {
        Triple(
            Color(0xFF2ECD1D), Color(0xFF9BFF3A), Color(0xFF0E4104)
        )
    }

    Box(
        modifier = modifier
            .height(48.sdp)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.sdp))
                .background(bgColor)
                .border(
                    width = 1.sdp, color = borderColor, shape = RoundedCornerShape(10.sdp)
                )
        ) {
            OutlinedShadowText(
                text = text,
                shadowColor = shadowColor,
                fontSize = 16.ssp,
            )
        }
        if (trailingIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.sdp, y = (-6).sdp)
            ) {
                trailingIcon()
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun DailyBonusPopupPreview() {

    val mockCards = (1..7).map { day ->
        DayCardState(
            day = day, reward = DayReward(
                day = day, amount = day * 10000L, isChest = day == 7 // optional: last day chest
            ), state = when {
                day < 3 -> DayCardStatus.CLAIMED
                day == 3 -> DayCardStatus.ACTIVE
                else -> DayCardStatus.LOCKED
            }
        )
    }

    val mockState = DailyRewardUiState(
        streakDay = 3,
        canClaimToday = true,
        alreadyClaimedToday = false,
        dayCards = mockCards,
        claimSuccess = false,
        activeDayIndex = 2,
        rewardPopup = null,
        tierLabel = "Gold",
        playerLevel = 5,
        videoDoubleEnabled = true
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101010)),
        contentAlignment = Alignment.Center
    ) {
        PopupContent(
            state = mockState,
            multiplierAvailable = true,
            isProcessing = false,
            onActiveCardCenter = {},
            onCollect = {},
            onCollect2x = {})
    }
}