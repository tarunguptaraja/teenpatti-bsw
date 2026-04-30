package com.apnagames.teenpatti.ui.referral

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.presentation.referral.ReferralTimelineSlotUi
import com.apnagames.teenpatti.presentation.referral.ReferralUiState
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.utils.formatChips
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

// ─────────────────────────────────────────────────────────────────────────────
// Top-level screen
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralScreen(
    state: ReferralUiState, onBack: () -> Unit, onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF15266F), Color(0xFF1661C4), Color(0xFF15266F)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.sdp)
                    .padding(start = 8.sdp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                        text = "Refer & Earn",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.ssp,
                        fontFamily = montserrat
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.sdp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.sdp, vertical = 8.sdp
                    )
                ) {
                    item {
                        HeroCard(
                            code = state.code,
                            rewardPerFriendChips = state.rewardPerFriendChips,
                            isEnabled = state.isEnabled,
                            error = state.error
                        )
                    }

                    item {
                        ProgressCard(state = state)
                    }

                    item {
                        HowItWorksSection(rewardPerFriendChips = state.rewardPerFriendChips)
                    }

                    item {
                        FriendsCard(
                            slots = state.timeline,
                            stageSize = state.stageSize,
                            currentStageStart = state.currentStageStart
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Hero Card — code + share
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HeroCard(
    code: String, rewardPerFriendChips: Long, isEnabled: Boolean, error: String?
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val cardGradient = Brush.verticalGradient(
        listOf(Color(0xFFDF1C7A), Color(0xFF820248))
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.sdp))
            .background(cardGradient)
            .border(
                1.sdp, Brush.horizontalGradient(
                    listOf(Color(0xFFFEF73F), Color(0xFFFECA0F), Color(0xFFD08100))
                ), RoundedCornerShape(10.sdp)
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Icon + title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(
                    top = 12.sdp, start = 12.sdp, end = 6.sdp, bottom = 6.sdp
                )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.referral_box),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.weight(0.35f)
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.sdp),
                    modifier = Modifier.weight(0.65f)
                ) {
                    OutlinedShadowText(
                        text = "Invite Friends",
                        fontSize = 20.ssp,
                        shadowColor = Color(0xFF5E0F0F),
                        gradientList = listOf(
                            Color(0xFFFFFFFF), Color(0xFFFFF841), Color(0xFFE99700)
                        )
                    )
                    OutlinedShadowText(
                        text = if (rewardPerFriendChips > 0) "Earn ${rewardPerFriendChips.formatChips()} chips for every friend who joins!" else "Share your code — both of you earn bonus chips!",
                        fontSize = 10.ssp,
                        maxLines = 3,
                        shadowColor = Color(0xFF220F5E),
                        boxModifier = Modifier.padding(horizontal = 10.sdp)
                    )
                }
            }
            HorizontalDivider(
                color = Color(0xffe381be), modifier = Modifier.fillMaxWidth()
            )
            Column(
                modifier = Modifier
                    .background(Color(0xFF900945))
                    .padding(
                        bottom = 12.sdp, start = 12.sdp, end = 6.sdp
                    )
            ) {
                // Referral code pill
                if (code.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.sdp, vertical = 10.sdp)
                            .drawBehind {
                                val stroke = (2.dp).toPx()
                                val pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(10f, 10f), 0f
                                )

                                drawRoundRect(
                                    color = Color(0xFFFFD900),
                                    size = size,
                                    cornerRadius = CornerRadius((8.dp).toPx()),
                                    style = Stroke(
                                        width = stroke, pathEffect = pathEffect
                                    )
                                )
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF5b0e2f))) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.sdp, vertical = 6.sdp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Your Code :  ",
                                fontSize = 10.ssp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFamily = montserrat
                            )
                            Text(
                                text = code,
                                fontFamily = montserrat,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.ssp,
                                style = TextStyle(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color(0xFFFFFFFF), Color(0xFFFFF841), Color(0xFFE99700)
                                        )
                                    )
                                ),
                                letterSpacing = 2.ssp
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clickable(onClick = {
                                        clipboardManager.setText(
                                            AnnotatedString(code)
                                        )
                                        Toast.makeText(
                                            context,
                                            "Referral code $code copied to clipboard!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    })
                                    .size(18.sdp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF121212))
                                    .border(1.sdp, Color(0xFFc7afba), CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.file_copy),
                                    contentDescription = "copy",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(8.sdp)
                                        .align(Alignment.Center)
                                        .aspectRatio(1f)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 30.sdp, vertical = 4.sdp)
                            .height(32.sdp)
                            .clickable(onClick = {
                                val shareText =
                                    "Join me on Teen Patti! 🃏\nUse my referral code $code to get bonus chips when you sign up!"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        intent, "Share referral code"
                                    )
                                )
                            }), contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.sdp))
                                .background(Color(0xFF2ECD1D))
                                .border(
                                    width = 1.sdp,
                                    color = Color(0xFF9BFF3A),
                                    shape = RoundedCornerShape(6.sdp)
                                )
                        ) {
                            OutlinedShadowText(
                                text = "Share with Friends",
                                shadowColor = Color(0xFF0E4104),
                                fontSize = 12.ssp,
                            )
                        }
                    }
                } else {
                    // Not connected / no code yet
                    Text(
                        text = error ?: "Connect to the server to get your referral code.",
                        fontSize = 13.ssp,
                        color = Color(0xFF3E2000).copy(alpha = 0.7f),
                        lineHeight = 18.ssp
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Progress Card — stage + dot track
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProgressCard(state: ReferralUiState) {
    val remaining = (state.stageSize - state.currentStageProgress).coerceAtLeast(0)
    val slots = state.timeline.ifEmpty {
        (0 until state.stageSize).map { i ->
            ReferralTimelineSlotUi(
                slotNumber = state.currentStageStart + i, filled = i < state.currentStageProgress
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.sdp))
            .background(Color(0xFF1669CE))
            .border(
                1.sdp, Color(0xFFFEF73F), RoundedCornerShape(10.sdp)
            )
            .padding(
                top = 8.sdp, start = 8.sdp, end = 8.sdp, bottom = 8.sdp
            ), verticalArrangement = Arrangement.Center
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.sdp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your Progress",
                fontWeight = FontWeight.Bold,
                fontSize = 10.ssp,
                color = Color(0xFFF5F5F5),
                fontFamily = montserrat
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.sdp))
                    .background(Color(0x4D121212))
                    .border(1.dp, Color(0xFF287DE4), RoundedCornerShape(20.sdp))
                    .padding(horizontal = 10.sdp, vertical = 2.sdp)
            ) {
                Text(
                    text = "Stage ${state.currentStage}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.ssp,
                    fontFamily = montserrat,
                    color = Color(0xFFFFF000)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.sdp))

        // Dot track
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.sdp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            slots.forEachIndexed { index, slot ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.sdp)
                        .clip(RoundedCornerShape(8.sdp))
                        .background(
                            if (slot.filled) Brush.verticalGradient(
                                listOf(Color(0xFF58FE3F), Color(0xFF4ED51E), Color(0xFF19920C))
                            )
                            else Brush.verticalGradient(
                                listOf(Color(0xFF132c4a), Color(0xFF132c4a))
                            )
                        )
                        .border(1.sdp, Color(0xFF132c4a), RoundedCornerShape(8.sdp))
                )
            }
        }

        Spacer(modifier = Modifier.height(4.sdp))

        // Count text
        Text(
            text = "${state.currentStageProgress}/${state.stageSize} friends referred",
            fontSize = 10.ssp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFb2cbe9),
            fontFamily = montserrat,
            modifier = Modifier.padding(horizontal = 4.sdp)
        )

        Spacer(modifier = Modifier.height(12.sdp))

        // Motivational line
        if (remaining > 0 && state.rewardPerFriendChips > 0) {
            val chipsToEarn = state.rewardPerFriendChips * remaining
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.sdp)
            ) {
                Text(
                    text = "Invite $remaining more ${if (remaining == 1) "friend" else "friends"} ~ ",
                    fontSize = 10.ssp,
                    color = Color(0xFFF5F5F5),
                    fontWeight = FontWeight.Bold,
                    fontFamily = montserrat
                )
                Text(
                    text = "Earn ${chipsToEarn.formatChips()} chips!",
                    fontSize = 10.ssp,
                    color = Color(0xFFFFF000),
                    fontWeight = FontWeight.Bold,
                    fontFamily = montserrat
                )
            }
        } else if (remaining == 0) {
            Text(
                text = "🎉 Stage complete! Great job!",
                fontSize = 10.ssp,
                color = Color(0xFFFFF000),
                fontWeight = FontWeight.Bold,
                fontFamily = montserrat
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// How It Works — 3 numbered steps
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HowItWorksSection(rewardPerFriendChips: Long) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.sdp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.sdp)
    ) {
        Box(
            modifier = Modifier
                .height(1.sdp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0x00FFFFFF), Color(0xFFb2cbe9))
                    )
                )
                .weight(1f)
        )

        Text(
            text = "How It Works",
            fontFamily = montserrat,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFb2cbe9),
            fontSize = 10.ssp
        )

        Box(
            modifier = Modifier
                .height(1.sdp)
                .weight(1f)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFb2cbe9), Color(0x00FFFFFF))
                    )
                )
        )
    }
    Spacer(modifier = Modifier.height(6.sdp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.sdp))
            .background(Color(0xFF1669CE))
            .border(1.sdp, Color(0xFFFEF73F), RoundedCornerShape(10.sdp))
            .padding(
                top = 8.sdp, start = 8.sdp, end = 8.sdp, bottom = 8.sdp
            ), verticalArrangement = Arrangement.Center
    ) {
        StepRow(
            number = "1", text = "Share your unique code with friends"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFf8ab4e6), Color.Transparent
                        )
                    )
                )
        )
        StepRow(
            number = "2", text = "They download the app and enter your code at sign-up"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFf8ab4e6), Color.Transparent
                        )
                    )
                )
        )
        StepRow(
            number = "3",
            text = if (rewardPerFriendChips > 0) "You earn ${rewardPerFriendChips.formatChips()} chips instantly for each friend who joins!"
            else "You both earn bonus chips instantly when they join!"
        )
    }
}

@Composable
private fun StepRow(number: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.sdp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.sdp)
    ) {
        Box(
            modifier = Modifier
                .size(16.sdp)
                .clip(CircleShape)
                .background(Color(0xFF072E8E))
                .border(1.dp, Color(0xFF8EC1FF), CircleShape), contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = Color(0xFF8ED9FF),
                fontWeight = FontWeight.SemiBold,
                fontSize = 8.ssp,
                fontFamily = montserrat,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    )
                ),
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Text(
            text = text,
            fontSize = 9.ssp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                platformStyle = PlatformTextStyle(
                    includeFontPadding = true
                )
            ),
            fontFamily = montserrat
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Friends Card — timeline slots
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FriendsCard(
    slots: List<ReferralTimelineSlotUi>, stageSize: Int, currentStageStart: Int
) {
    val displaySlots = slots.ifEmpty {
        (0 until stageSize).map { i ->
            ReferralTimelineSlotUi(slotNumber = currentStageStart + i, filled = false)
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.sdp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.sdp)
    ) {
        Box(
            modifier = Modifier
                .height(1.sdp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0x00FFFFFF), Color(0xFFb2cbe9))
                    )
                )
                .weight(1f)
        )

        Text(
            text = "Friends You’ve Referred",
            fontFamily = montserrat,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFb2cbe9),
            fontSize = 10.ssp
        )

        Box(
            modifier = Modifier
                .height(1.sdp)
                .weight(1f)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFb2cbe9), Color(0x00FFFFFF))
                    )
                )
        )
    }
    Spacer(modifier = Modifier.height(6.sdp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.sdp))
            .background(Color(0xFF1669CE))
            .border(1.sdp, Color(0xFFFEF73F), RoundedCornerShape(10.sdp))
            .padding(
                top = 8.sdp, start = 8.sdp, end = 8.sdp, bottom = 8.sdp
            ), verticalArrangement = Arrangement.Center
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displaySlots.forEach { slot ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.sdp))
                        .background(Color(0xFF1669CE))
                        .border(
                            1.sdp, Color(0xFF41C0FF), RoundedCornerShape(6.sdp)
                        )
                        .padding(horizontal = 4.sdp, vertical = 4.sdp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.sdp)
                            .clip(CircleShape)
                            .background(Color(0xFF1669CE))
                            .border(1.dp, Color(0xFF41C0FF), CircleShape)
                    ) {
                        Image(
                            painter = painterResource(
                                if (slot.filled) {
                                    if (slot.avatarId != 0) slot.avatarId else R.drawable.avatar1
                                } else R.drawable.person_add
                            ),
                            contentDescription = "Referral slot",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .padding(if (slot.filled) 1.dp else 6.sdp)
                        )
                    }
                    Spacer(Modifier.height(2.sdp))
                    Text(text = if (slot.filled) slot.friendUserId.ifBlank { "Joined" } else "Pending",
                        color = Color(0xFFBDDAFF),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = montserrat,
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.Bold)
                }
            }
        }/*Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.sdp))
                .background(Color(0xFF1A2A57))
                .border(1.sdp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.sdp))
                .padding(vertical = 8.sdp), verticalArrangement = Arrangement.spacedBy(0.sdp)
        ) {
            if (displaySlots.all { !it.filled }) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.sdp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Share your code to see your friends here 👋",
                        fontSize = 13.ssp,
                        color = Color.White.copy(alpha = 0.45f),
                        lineHeight = 18.ssp
                    )
                }
            } else {
                displaySlots.forEachIndexed { index, slot ->
                    FriendSlotRow(slot = slot)
                    if (index < displaySlots.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.sdp)
                                .background(Color.White.copy(alpha = 0.06f))
                        )
                    }
                }
            }
        }*/
    }
}

@Composable
private fun FriendSlotRow(slot: ReferralTimelineSlotUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.sdp, vertical = 10.sdp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.sdp)
    ) {
        // Status dot
        Box(
            modifier = Modifier
                .size(10.sdp)
                .clip(CircleShape)
                .background(
                    if (slot.filled) Color(0xFF4EE3A8)
                    else Color.White.copy(alpha = 0.2f)
                )
        )

        if (slot.filled) {
            // Friend tag
            Text(
                text = if (slot.friendTag.isNotBlank()) slot.friendTag else "Friend #${slot.slotNumber}",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.ssp,
                color = Color.White,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Joined date (first 10 chars of ISO string "YYYY-MM-DD")
            val dateDisplay = formatJoinedDate(slot.joinedAt)
            if (dateDisplay.isNotBlank()) {
                Text(
                    text = dateDisplay, fontSize = 11.ssp, color = Color.White.copy(alpha = 0.45f)
                )
            }
            // Reward chip
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.sdp))
                    .background(Color(0xFF4EE3A8).copy(alpha = 0.18f))
                    .padding(horizontal = 8.sdp, vertical = 2.sdp)
            ) {
                Text(
                    text = "✓ Joined",
                    fontSize = 10.ssp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4EE3A8)
                )
            }
        } else {
            Text(
                text = "Waiting for friend #${slot.slotNumber}…",
                fontSize = 13.ssp,
                color = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Converts an ISO-8601 date string (e.g. "2026-03-05T14:22:00Z") to a short
 * display string like "Mar 5". Falls back to the raw string on parse failure.
 */
private fun formatJoinedDate(isoDate: String): String {
    if (isoDate.isBlank()) return ""
    return try {
        val datePart = isoDate.take(10) // "YYYY-MM-DD"
        val parts = datePart.split("-")
        if (parts.size < 3) return isoDate
        val month = parts[1].toInt()
        val day = parts[2].toInt()
        val months = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        "${months.getOrElse(month - 1) { "?" }} $day"
    } catch (_: Exception) {
        isoDate
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0527)
@Composable
fun ReferralScreenPreview() {
    val mockSlots = listOf(
        ReferralTimelineSlotUi(
            slotNumber = 6,
            filled = true,
            friendTag = "AKASH#77FX",
            joinedAt = "2026-03-01T12:00:00Z"
        ),
        ReferralTimelineSlotUi(
            slotNumber = 7,
            filled = true,
            friendTag = "RISHAV#12XY",
            joinedAt = "2026-03-05T15:30:00Z"
        ),
        ReferralTimelineSlotUi(
            slotNumber = 8,
            filled = true,
            friendTag = "AMIT#99ZZ",
            joinedAt = "2026-03-10T09:15:00Z"
        ),
        ReferralTimelineSlotUi(slotNumber = 9, filled = false),
        ReferralTimelineSlotUi(slotNumber = 10, filled = false)
    )

    val state = ReferralUiState(
        isLoading = false,
        code = "TP777JET",
        rewardPerFriendChips = 50000L,
        stageSize = 5,
        currentStage = 2,
        currentStageProgress = 3,
        currentStageStart = 6,
        currentStageEnd = 10,
        timeline = mockSlots
    )

    ReferralScreen(state = state, onBack = {}, onRefresh = {})
}
