package com.apnagames.teenpatti.ui.leaderboard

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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.LEADERBOARD_TOP10_REWARDS
import com.apnagames.teenpatti.data.LeaderboardEntry
import com.apnagames.teenpatti.presentation.leaderboard.LeaderboardUiState
import com.apnagames.teenpatti.utils.formatChips
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp

private fun formatCountdown(ms: Long): String {
    val totalSec = (ms / 1000).toInt()
    val d = totalSec / 86400
    val h = (totalSec % 86400) / 3600
    val m = (totalSec % 3600) / 60
    return when {
        d > 0 -> "${d}d ${h}h"
        h > 0 -> "${h}h ${m}m"
        else -> "${m}m"
    }
}

@Composable
fun LeaderboardScreen(
    state: LeaderboardUiState, onBack: () -> Unit, modifier: Modifier = Modifier
) {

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
                .fillMaxSize()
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
                        text = "Leaderboard",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.ssp,
                        fontFamily = montserrat
                    )
                }

                // Countdown badge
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
                        text = "${formatCountdown(state.countdownMillis)}",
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

            Spacer(modifier = Modifier.height(12.sdp))

            var selectedTabIndex by remember { mutableIntStateOf(0) }

            Row(
                modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(22.sdp)
                        .clip(RoundedCornerShape(18.sdp))
                        .background(Color(0x800E1760))
                        .border(1.sdp, Color(0xFF4D9DFF), RoundedCornerShape(18.sdp))
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.sdp))
                                .background(if (selectedTabIndex == 0) Color(0xFF4D9DFF) else Color.Transparent)
                                .clickable { selectedTabIndex = 0 },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Current Week",
                                color = if (selectedTabIndex == 0) Color.White else Color(0xFF7e91c1),
                                fontSize = 9.ssp,
                                fontFamily = montserrat,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.sdp))
                                .background(if (selectedTabIndex == 1) Color(0xFF4D9DFF) else Color.Transparent)
                                .clickable { selectedTabIndex = 1 },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Last Week",
                                color = if (selectedTabIndex == 1) Color.White else Color(0xFF7e91c1),
                                fontSize = 9.ssp,
                                fontFamily = montserrat,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.sdp))

            val entriesToShow = if (selectedTabIndex == 0) state.entries else state.lastWeekEntries

            if (entriesToShow.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🏆", fontSize = 48.ssp)
                        Spacer(modifier = Modifier.height(12.sdp))
                        Text(
                            text = "No leaderboard data yet",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.ssp,
                            fontFamily = montserrat,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.sdp))
                        Text(
                            text = "Play games to climb the ranks",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.ssp,
                            fontFamily = montserrat
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.sdp)
                ) {
                    Text(
                        text = "Rank".uppercase(),
                        color = Color.White,
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(0.12f)
                    )
                    Text(
                        text = "Players".uppercase(),
                        color = Color.White,
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.47f)
                    )
                    Text(
                        text = "Games".uppercase(),
                        color = Color.White,
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.21f)
                    )
                    Text(
                        text = "Prize".uppercase(),
                        color = Color.White,
                        fontSize = 8.ssp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.2f)
                    )
                }
                Spacer(modifier = Modifier.height(2.sdp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.sdp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = entriesToShow, key = { "${it.rank}-${it.name}" }) { entry ->
                        LeaderboardRow(entry = entry)
                    }
                }
            }

            if (selectedTabIndex == 0 && state.yourRank > 0) {
                Spacer(modifier = Modifier.height(8.sdp))
                LeaderboardRow(LeaderboardEntry(state.yourRank, "You", state.yourChips, true))
                Spacer(modifier = Modifier.height(8.sdp))
            }
        }
    }
}

@Composable
private fun LeaderboardRow(entry: LeaderboardEntry) {
    val rankColor = when (entry.rank) {
        1 -> Color(0xFFFFCA09)
        2 -> Color(0xFFC5DFFF)
        else -> Color(0xFFB0714D)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(6.sdp))
            .background(if (entry.isYou) Color(0xFF1669CE) else Color(0xFF072E8E))
            .border(
                1.sdp,
                if (entry.isYou) Color(0xFFFFF600) else Color(0xFF1F5AEC),
                RoundedCornerShape(6.sdp)
            )
            .padding(horizontal = 4.sdp, vertical = 6.sdp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier.weight(0.12f)
            ) {
                if (entry.rank < 4) {
                    Image(
                        painter = painterResource(R.drawable.ic_crown),
                        contentDescription = "crown",
                        colorFilter = ColorFilter.tint(rankColor),
                        modifier = Modifier.size(10.sdp)
                    )
                } else {
                    Spacer(modifier = Modifier.size(10.sdp))
                }
                Spacer(modifier = Modifier.size(2.sdp))
                Box(
                    modifier = Modifier
                        .size(16.sdp)
                        .clip(CircleShape)
                        .background(if (entry.isYou) Color(0xFF072E8E) else Color(0xFF1669CE))
                        .border(1.sdp, Color(0xFF8EC1FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${entry.rank}",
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
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier.weight(0.47f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.sdp)
                        .clip(CircleShape)
                        .background(Color(0xFF121212))
                        .border(1.dp, Color(0xFF121212), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(if (entry.avatarId != 0) entry.avatarId else R.drawable.avatar10),
                        contentDescription = "avatar",
                        modifier = Modifier.size(26.sdp),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.size(4.sdp))

                Box(
                    modifier = Modifier
                        .width(14.sdp)
                        .background(Color(0xFF121212))
                        .border(1.dp, Color(0xFF121212)), contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(if (entry.flagId != 0) entry.flagId else R.drawable.india),
                        contentDescription = "avatar",
                        modifier = Modifier
                            .width(14.sdp)
                            .aspectRatio(3f / 2),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.size(2.sdp))
                Text(
                    text = entry.name,
                    color = if (entry.isYou) Color(0xFFFFF000) else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.ssp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = montserrat,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.weight(0.21f)
            ) {
                Text(
                    text = "${entry.games}",
                    color = Color(0xFF7e91c1),
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.ssp,
                    fontFamily = montserrat
                )
                Spacer(modifier = Modifier.size(2.sdp))
                Image(
                    painter = painterResource(R.drawable.playing_cards),
                    contentDescription = "games",
                    modifier = Modifier.size(16.sdp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.weight(0.2f)
            ) {
                Text(
                    text = entry.chipsWon.formatChips(),
                    color = Color(0xFFFFF000),
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.ssp,
                    fontFamily = montserrat
                )
                Spacer(modifier = Modifier.size(2.sdp))
                Image(
                    painter = painterResource(R.drawable.img_chip2),
                    contentDescription = "chips",
                    modifier = Modifier.size(16.sdp)
                )
                Spacer(modifier = Modifier.size(4.sdp))
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D1117)
@Composable
fun LeaderboardScreenPreview() {
    val mockEntries = listOf(
        LeaderboardEntry(rank = 1, name = "Ravi Kumar", chipsWon = 15_000_000L),
        LeaderboardEntry(rank = 2, name = "Ayesha Khnanna", chipsWon = 12_500_000L),
        LeaderboardEntry(rank = 3, name = "Vikram", chipsWon = 10_000_000L),
        LeaderboardEntry(rank = 4, name = "You", chipsWon = 8_250_000L, isYou = true),
        LeaderboardEntry(rank = 5, name = "Sana", chipsWon = 7_000_000L),
        LeaderboardEntry(rank = 6, name = "Arjun", chipsWon = 5_500_000L)
    )

    val state = LeaderboardUiState(
        entries = mockEntries,
        yourRank = 4,
        yourChips = 8_250_000L,
        countdownMillis = 2 * 86400 * 1000L + 5 * 3600 * 1000L, // 2d 5h
        lastWeekEntries = mockEntries.take(3),
        lastWeekEpoch = 2814L,
        prizes = LEADERBOARD_TOP10_REWARDS
    )

    LeaderboardScreen(
        state = state, onBack = {})
}
