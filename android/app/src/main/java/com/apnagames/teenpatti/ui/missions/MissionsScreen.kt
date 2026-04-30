package com.apnagames.teenpatti.ui.missions

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.AdRewardLadderStore
import com.apnagames.teenpatti.presentation.dailychallenges.DailyChallengesUiState
import com.apnagames.teenpatti.presentation.dailychallenges.DailyTaskState
import com.apnagames.teenpatti.presentation.dailychallenges.TaskCtaType
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.utils.montserrat
import kotlinx.coroutines.delay
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.toSize
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import com.apnagames.teenpatti.utils.ChipAnimationHelper

private fun formatCountdownHhMmSs(millis: Long): String {
    val totalSec = (millis / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

@Composable
fun MissionsScreen(
    state: DailyChallengesUiState,
    onBack: () -> Unit,
    onTaskCta: (DailyTaskState) -> Unit,
    modifier: Modifier = Modifier
) {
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.sdp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.sdp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.sdp),
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable(onClick = onBack)
                ) {
                    Image(
                        painter = painterResource(R.drawable.icon_arrow_left),
                        contentDescription = "Back",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.sdp)
                    )
                    Text(
                        text = "Missions",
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
                        .padding(horizontal = 10.sdp, vertical = 3.sdp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.icon_timer),
                        contentDescription = "Timer",
                        modifier = Modifier.size(12.sdp)
                    )
                    Text(
                        text = "  Resets In: ",
                        color = Color.White,
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = montserrat
                    )
                    Text(
                        text = "${formatCountdownHhMmSs(remainingMs)}",
                        color = Color(0xFFFFF000),
                        style = TextStyle(
                            fontSize = 8.ssp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = montserrat,
                            fontFeatureSettings = "tnum" //fixes width jumping
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.sdp))
            MegaChestFooter(
                state, allCompleted = state.allCompleted, modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.sdp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                state.tasks.sortedBy { it.rewardChips }.forEach { task ->
                    MissionTaskCard(
                        task = task,
                        onCta = { onTaskCta(task) },
                        modifier = Modifier.padding(bottom = 6.sdp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionTaskCard(
    task: DailyTaskState, onCta: () -> Unit, modifier: Modifier = Modifier
) {
    val t = MissionsTokens
    val context = LocalContext.current
    val soundManager = remember { GameSoundManager(context) }
    var iconCenter by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.sdp))
            .background(Color(0xFF1669CE))
            .border(1.sdp, Color(0xFFFEF73F), RoundedCornerShape(8.sdp))
            .padding(vertical = 4.sdp, horizontal = 4.sdp)
    ) {
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(80.sdp)
                    .aspectRatio(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mission_icon_glow),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Image(
                    painter = painterResource(id = R.drawable.mission_icon),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.sdp)
                        .onGloballyPositioned { coordinates ->
                            val size = coordinates.size.toSize()
                            val position = coordinates.positionInRoot()
                            iconCenter = Offset(position.x + size.width / 2f, position.y + size.height / 2f)
                        }
                )
                OutlinedShadowText(
                    text = "%,d".format(task.rewardChips),
                    fontSize = 16.ssp,
                    useStroke = true,
                    boxModifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.sdp)
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.sdp), modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = montserrat,
                        fontSize = 12.ssp
                    )
                }
                Box(
                    modifier = Modifier
                        .height(12.sdp)
                        .clip(RoundedCornerShape(6.sdp))
                        .background(Color(0xFF2C2C2C))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(
                                task.progressFraction.coerceIn(
                                    0f, 1f
                                )
                            )
                            .fillMaxHeight()
                            .padding(1.sdp)
                            .clip(RoundedCornerShape(6.sdp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFD08100)
                                    )
                                )
                            )
                    )
                    OutlinedShadowText(
                        text = "${task.progress}/${task.target}",
                        shadowColor = Color(0xFF121212),
                        fontSize = 6.ssp,
                        boxModifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.sdp))
            val (text, isCollect) = when (task.ctaType) {
                TaskCtaType.COLLECT -> "Collect" to true
                TaskCtaType.PLAY -> "Play" to false
                TaskCtaType.WATCH -> "Watch" to false
            }
            val enabled = task.canCollect || !isCollect
            if (!task.claimed) {
                Box(
                    modifier = modifier
                        .width(70.sdp)
                        .height(36.sdp)
                        .clickable(enabled = enabled, onClick = {
                            if (isCollect) {
                                ChipAnimationHelper.playCollectAnimation(
                                    context = context,
                                    startX = iconCenter.x,
                                    startY = iconCenter.y,
                                    soundManager = soundManager
                                )
                            }
                            onCta()
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.sdp))
                            .background(if (isCollect) Color(0xFF2ECD1D) else Color(0xFF2ECD1D))
                            .border(
                                width = 1.sdp,
                                color = Color(0xFF9BFF3A),
                                shape = RoundedCornerShape(8.sdp)
                            )
                    ) {
                        OutlinedShadowText(
                            text = text,
                            shadowColor = Color(0xFF0E4104),
                            fontSize = 12.ssp,
                        )
                    }
                }
            } else {
                Box(
                    modifier = modifier
                        .width(70.sdp)
                        .height(36.sdp)
                        .clickable(enabled = enabled, onClick = onCta),
                    contentAlignment = Alignment.Center
                ) {}
            }
            Spacer(modifier = Modifier.width(4.sdp))
        }
    }
}

@Composable
private fun MegaChestFooter(
    state: DailyChallengesUiState, allCompleted: Boolean, modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "chest")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.9f, targetValue = 1.08f, animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing), repeatMode = RepeatMode.Reverse
        ), label = "pulse"
    )
    val progressText = "${state.completedCount} / ${state.totalTasks}"
    val progressFraction: Float = state.completedCount.toFloat() / state.totalTasks

    Box(
        modifier = modifier
            .padding(horizontal = 12.sdp)
            .clip(RoundedCornerShape(8.sdp))
            .background(Color(0xFF392BFF))
            .border(1.sdp, Color(0xFFFEF73F), RoundedCornerShape(8.sdp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF3175FF)),
                contentAlignment = Alignment.TopStart
            ) {
                OutlinedShadowText(
                    text = "Daily Progress",
                    shadowColor = Color(0xFF220F5E),
                    fontSize = 12.ssp,
                    boxModifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.sdp, top = 5.sdp, bottom = 4.sdp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(start = 12.sdp, end = 4.sdp)
            ) {
                Box(
                    modifier = Modifier
                        .height(12.sdp)
                        .padding(start = 16.sdp, end = 56.sdp)
                        .clip(RoundedCornerShape(6.sdp))
                        .background(Color(0xFF2C2C2C))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(
                                progressFraction.coerceIn(
                                    0f, 1f
                                )
                            )
                            .fillMaxHeight()
                            .padding(1.sdp)
                            .clip(RoundedCornerShape(6.sdp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF58FE3F), Color(0xFF4ED51E), Color(0xFF19920C)
                                    )
                                )
                            )
                    )
                    OutlinedShadowText(
                        text = progressText,
                        shadowColor = Color(0xFF121212),
                        fontSize = 6.ssp,
                        boxModifier = Modifier.fillMaxSize()
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.icon_tick_missions),
                    contentDescription = "",
                    modifier = Modifier
                        .size(26.sdp)
                        .align(Alignment.CenterStart)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.missions_chest_glow),
                        contentDescription = "",
                        modifier = Modifier.size(80.sdp)
                    )
                    Image(
                        painter = painterResource(id = R.drawable.master_chest),
                        contentDescription = "",
                        modifier = Modifier
                            .size(50.sdp)
                            .scale(if (allCompleted) pulse else 1f)
                    )
                }
            }
            Text(
                text = if (allCompleted) "Mega Chest Unlocked!" else "Reward Chest Unlock at ${state.totalTasks}/${state.totalTasks}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = montserrat,
                color = Color(0xFFF5F5F5),
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 6.sdp)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D1117)
@Composable
fun MissionsScreenPreview() {
    val mockTasks = listOf(
        DailyTaskState(
            id = "1",
            title = "Win 3 Rounds of Teen Patti",
            progress = 2,
            target = 3,
            rewardChips = 10_000L,
            claimed = false,
            ctaType = TaskCtaType.PLAY
        ), DailyTaskState(
            id = "2",
            title = "Play with 5 Different Players",
            progress = 5,
            target = 5,
            rewardChips = 25_000L,
            claimed = false,
            ctaType = TaskCtaType.COLLECT
        ), DailyTaskState(
            id = "3",
            title = "Watch a Quick Ad",
            progress = 0,
            target = 1,
            rewardChips = 5_000L,
            claimed = false,
            ctaType = TaskCtaType.WATCH
        ), DailyTaskState(
            id = "4",
            title = "Daily Login Reward",
            progress = 1,
            target = 1,
            rewardChips = 2_000L,
            claimed = true,
            ctaType = TaskCtaType.COLLECT
        )
    )

    val state = DailyChallengesUiState(
        completedCount = 2, totalTasks = 4, tasks = mockTasks, allCompleted = false
    )

    MissionsScreen(state = state, onBack = {}, onTaskCta = {})
}
