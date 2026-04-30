package com.apnagames.teenpatti.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.domain.model.MatchRecord
import com.apnagames.teenpatti.domain.model.PlayerMatchRecord

// ── Avatar emoji mapping ─────────────────────────────────────────────────────

private val RESULT_AVATARS = mapOf(
    "You"    to "🧑",
    "Ravi"   to "🧔",
    "Ayesha" to "👩",
    "Vikram" to "🧑‍💼",
    "Sana"   to "👩‍🦱"
)

// ── Screen ────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LastResultsScreen(onBack: () -> Unit) {
    val history by GameRepository.historyFlow.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Last Results",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFFD700)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFFFD700)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A1628))
            )
        },
        containerColor = Color(0xFF0A1628)
    ) { padding ->

        if (history.isEmpty()) {
            // Empty state
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🃏", fontSize = 48.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "No games played yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        "Complete a round to see results here",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.3f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(history) { index, record ->
                MatchCard(record = record, matchIndex = index)
            }
        }
    }
}

// ── Match card ────────────────────────────────────────────────────────────────

@Composable
private fun MatchCard(record: MatchRecord, matchIndex: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2040)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A4070))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // ── Card header ───────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Match #${matchIndex + 1}  •  Round ${record.roundNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.55f)
                )
                if (record.winnerAmount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Pot: ${record.winnerAmount.formatResultChips()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD700)
                        )
                    }
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // ── Player rows ───────────────────────────────────────────────
            record.players.forEachIndexed { playerIndex, player ->
                PlayerResultRow(
                    player = player,
                    isWinner = playerIndex == record.winnerIndex
                )
                if (playerIndex < record.players.lastIndex) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

// ── Player result row ─────────────────────────────────────────────────────────

@Composable
private fun PlayerResultRow(
    player: PlayerMatchRecord,
    isWinner: Boolean
) {
    val nameColor = when {
        isWinner          -> Color(0xFFFFD700)
        player.isPacked   -> Color.White.copy(alpha = 0.35f)
        else              -> Color.White
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Avatar circle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isWinner) Color(0xFF4CAF50).copy(alpha = 0.35f)
                    else Color.White.copy(alpha = 0.07f)
                )
        ) {
            Text(
                text = RESULT_AVATARS[player.name] ?: "👤",
                fontSize = 14.sp
            )
        }

        // Name + status badges
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isWinner) {
                    Spacer(Modifier.width(4.dp))
                    StatusBadge(label = "WIN", bgColor = Color(0xFF1B5E20), textColor = Color(0xFF81C784))
                }
                if (player.isPacked) {
                    Spacer(Modifier.width(4.dp))
                    StatusBadge(label = "PACK", bgColor = Color(0xFF3B1F1F), textColor = Color(0xFFEF9A9A))
                }
                if (!player.isPacked && !isWinner && player.wasSeen) {
                    Spacer(Modifier.width(4.dp))
                    StatusBadge(label = "SEEN", bgColor = Color(0xFF1A3050), textColor = Color(0xFF90CAF9))
                }
                if (!player.isPacked && !isWinner && !player.wasSeen) {
                    Spacer(Modifier.width(4.dp))
                    StatusBadge(label = "BLIND", bgColor = Color(0xFF2A2040), textColor = Color(0xFFCE93D8))
                }
            }

            // Cards row
            if (player.cardLabels.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    player.cardLabels.forEach { label ->
                        CardChip(label = label)
                    }
                }
            }
        }

        // Bet amount
        Text(
            text = "🪙 ${player.totalBet.formatResultChips()}",
            style = MaterialTheme.typography.labelSmall,
            color = if (player.isPacked && !isWinner)
                Color.White.copy(alpha = 0.3f)
            else
                Color(0xFFFFD700).copy(alpha = 0.85f)
        )
    }
}

// ── Small components ──────────────────────────────────────────────────────────

@Composable
private fun StatusBadge(label: String, bgColor: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = textColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CardChip(label: String) {
    // Color the chip based on suit symbol
    val isRed = label.contains("♥") || label.contains("♦")
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1A2D50))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (isRed) Color(0xFFEF5350) else Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

// ── Chip formatting (local extension) ────────────────────────────────────────

private fun Long.formatResultChips(): String = when {
    this >= 1_000_000L -> "%.1fM".format(this / 1_000_000.0).replace(".0M", "M")
    this >= 1_000L     -> "%.1fK".format(this / 1_000.0).replace(".0K", "K")
    else               -> this.toString()
}
