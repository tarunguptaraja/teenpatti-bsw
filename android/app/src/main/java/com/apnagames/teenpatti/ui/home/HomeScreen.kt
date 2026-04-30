package com.apnagames.teenpatti.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.data.MvpProfile
import com.apnagames.teenpatti.domain.bot.BotDifficulty
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.model.TableTierId
import com.apnagames.teenpatti.presentation.home.HomeUiAction
import com.apnagames.teenpatti.presentation.home.HomeUiState
import com.apnagames.teenpatti.presentation.home.PlayerChipInfo
import com.apnagames.teenpatti.presentation.home.TierDisplayItem

// ── Avatar emoji mapping ─────────────────────────────────────────────────────

private val PLAYER_AVATARS = mapOf(
    "You"    to "🧑",
    "Ravi"   to "🧔",
    "Ayesha" to "👩",
    "Vikram" to "🧑‍💼",
    "Sana"   to "👩‍🦱"
)

// ── Fallback tier definitions (used when server tiers haven't loaded yet) ─────

/**
 * Hardcoded tiers shown before [TableTierApi] responds (or when the server is offline).
 * Once the server returns data, [HomeUiState.tiers] takes over.
 */
private val FALLBACK_TIERS = listOf(
    TierDisplayItem(TableTierId.BEGINNER,    "Beginner",    "₹100",      0L),
    TierDisplayItem(TableTierId.REGULAR,     "Regular",     "₹500",      1_000L),
    TierDisplayItem(TableTierId.PRO,         "Pro",         "₹2,000",    5_000L),
    TierDisplayItem(TableTierId.HIGH_STAKES, "High Stakes", "₹5,000",    15_000L),
    TierDisplayItem(TableTierId.PREMIUM,     "Premium",     "₹20,000",   50_000L),
    TierDisplayItem(TableTierId.VIP,         "VIP",         "₹1,00,000", 3_00_000L)
)

// ── Chip formatting ───────────────────────────────────────────────────────────

private fun Long.formatChips(): String = when {
    this >= 1_000_000L -> "%.1fM".format(this / 1_000_000.0).replace(".0M", "M")
    this >= 1_000L     -> "%.1fK".format(this / 1_000.0).replace(".0K", "K")
    else               -> this.toString()
}

// ── Main Composable ───────────────────────────────────────────────────────────

@Composable
fun HomeScreen(
    state: HomeUiState,
    onPlayTier: (TableTierId, BotDifficulty) -> Unit,
    onAutoMatch: (BotDifficulty) -> Unit = {},
    onAutoMatchVariation: (GameVariation, BotDifficulty) -> Unit = { _, _ -> },
    onLastResults: () -> Unit,
    onOpenShop: () -> Unit,
    onPrivateTable: () -> Unit = {},
    onSelectVariation: (GameVariation) -> Unit = {},
    onAction: (HomeUiAction) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showServerDialog by remember { mutableStateOf(false) }
    var serverInput by remember { mutableStateOf(state.serverUrl) }
    val latestServer by rememberUpdatedState(state.serverUrl)

    LaunchedEffect(latestServer) {
        if (!showServerDialog) {
            serverInput = latestServer
        }
    }

    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("Backend Server URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Use 10.0.2.2 for emulator or LAN IP for real devices.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = serverInput,
                        onValueChange = { serverInput = it },
                        singleLine = true,
                        label = { Text("http://host:port") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAction(HomeUiAction.SetServerUrl(serverInput))
                        showServerDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showServerDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (!state.lastMatchResultTitle.isNullOrBlank() && !state.lastMatchResultMessage.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { onAction(HomeUiAction.DismissLastMatchResultDialog) },
            title = { Text(state.lastMatchResultTitle) },
            text = { Text(state.lastMatchResultMessage) },
            confirmButton = {
                Button(onClick = { onAction(HomeUiAction.DismissLastMatchResultDialog) }) {
                    Text("OK")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFF0A1628)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Header ────────────────────────────────────────────────────────
            HomeHeader(onLastResults = onLastResults)

            OutlinedButton(
                onClick = onOpenShop,
                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Shop")
            }

            ServerConfigBar(
                serverUrl = state.serverUrl,
                isTesting = state.isTestingConnection,
                connectionOk = state.connectionCheckOk,
                connectionMessage = state.connectionCheckMessage,
                onEdit = { showServerDialog = true },
                onTest = { onAction(HomeUiAction.TestServerConnection) }
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            // ── Quick match button — server auto-picks the best tier ──────────
            Button(
                onClick = { onAutoMatch(state.selectedDifficulty) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF277A),
                    contentColor   = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quick Match", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            // ── Private Table button ──────────────────────────────────────────
            OutlinedButton(
                onClick = onPrivateTable,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF9C27B0).copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCE93D8))
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Private Table", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            // ── Table tier grid ───────────────────────────────────────────────
            Text(
                text = "Or Choose Table",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.6f)
            )

            val humanChips = state.players.firstOrNull { it.isHuman }?.chips ?: 0L
            val allTiers   = state.tiers.ifEmpty { FALLBACK_TIERS }

            // Determine which mode cards to show based on available tiers.
            val availableModes = buildList {
                if (allTiers.any { it.variation == GameVariation.CLASSIC }) add(GameVariation.CLASSIC)
                if (allTiers.any { it.variation == GameVariation.AK47 })    add(GameVariation.AK47)
                if (allTiers.any { it.variation == GameVariation.MUFLIS })  add(GameVariation.MUFLIS)
            }.ifEmpty { listOf(GameVariation.CLASSIC) }

            // Mode cards — one per available variation; tap to auto-join best room in that mode.
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                availableModes.forEach { variation ->
                    // Show minimum balance required (lowest tier in this mode) as a hint.
                    val modeTiers = allTiers.filter { it.variation == variation }
                    val minBalance = modeTiers.minOfOrNull { it.minBalanceRequired } ?: 0L
                    val canPlay = humanChips >= minBalance
                    VariationModeCard(
                        variation  = variation,
                        canPlay    = canPlay,
                        chipHint   = if (minBalance > 0) "Min ₹${minBalance.formatChips()}" else "Free to join",
                        onClick    = {
                            if (canPlay) onAutoMatchVariation(variation, state.selectedDifficulty)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerConfigBar(
    serverUrl: String,
    isTesting: Boolean,
    connectionOk: Boolean?,
    connectionMessage: String?,
    onEdit: () -> Unit,
    onTest: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onEdit,
                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Server: ${serverUrl.ifBlank { "not set" }}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onTest,
                enabled = !isTesting,
                border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF81C784))
            ) {
                Text(if (isTesting) "Testing..." else "Test")
            }
        }

        connectionMessage?.let { msg ->
            val color = when (connectionOk) {
                true -> Color(0xFF81C784)
                false -> Color(0xFFEF9A9A)
                null -> Color.White.copy(alpha = 0.65f)
            }
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

// ── Header ────────────────────────────────────────────────────────────────────

@Composable
private fun HomeHeader(onLastResults: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Teen Patti",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFFFD700)
            )
            Text(
                text = "Play PvP online (backend powered)",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f)
            )
        }
        OutlinedButton(
            onClick = onLastResults,
            border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Last Results", style = MaterialTheme.typography.labelSmall)
        }
    }
}

// ── Player avatar row ─────────────────────────────────────────────────────────

@Composable
private fun PlayerAvatarRow(
    players: List<PlayerChipInfo>,
    onLongPress: (PlayerChipInfo) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Long-press avatar to reset chips",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            players.forEach { player ->
                PlayerAvatar(
                    player = player,
                    onLongPress = { onLongPress(player) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerAvatar(
    player: PlayerChipInfo,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = tween(120),
        label = "avatar_scale_${player.name}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(scale)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pressed = true
                    onLongPress()
                    pressed = false
                }
            )
            .padding(vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(
                    if (player.isHuman)
                        Brush.radialGradient(listOf(Color(0xFF4CAF50), Color(0xFF1B5E20)))
                    else
                        Brush.radialGradient(listOf(Color(0xFF3A4A6B), Color(0xFF1A2540)))
                )
                .border(
                    width = if (player.isHuman) 2.dp else 1.dp,
                    color = if (player.isHuman) Color(0xFF81C784) else Color.White.copy(alpha = 0.2f),
                    shape = CircleShape
                )
        ) {
            Text(
                text = PLAYER_AVATARS[player.name] ?: "👤",
                fontSize = 20.sp
            )
        }

        Spacer(Modifier.height(3.dp))

        Text(
            text = player.name,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (player.isHuman) Color(0xFF81C784) else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "🪙 ${player.chips.formatChips()}",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFFD700).copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// ── Variation mode card ───────────────────────────────────────────────────────

@Composable
private fun VariationModeCard(
    variation: GameVariation,
    canPlay: Boolean,
    chipHint: String,
    onClick: () -> Unit
) {
    val accentColor = when (variation) {
        GameVariation.AK47   -> Color(0xFFFFB300)
        GameVariation.MUFLIS -> Color(0xFF66BB6A)
        else                 -> Color(0xFF4A6FA5)
    }
    val bgColor   = if (canPlay) Color(0xFF1B2F50) else Color(0xFF111827)
    val textAlpha = if (canPlay) 1f else 0.35f
    val emoji = when (variation) {
        GameVariation.AK47   -> "\uD83C\uDCCF"
        GameVariation.MUFLIS -> "\u2B07\uFE0F"
        else                 -> "\uD83C\uDFB4"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clickable(enabled = canPlay, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.5.dp, if (canPlay) accentColor else Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = variation.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = textAlpha)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = variation.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = accentColor.copy(alpha = textAlpha * 0.85f)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (canPlay) "PLAY" else "LOCKED",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (canPlay) accentColor else Color.White.copy(alpha = 0.3f)
                )
                Text(
                    text = chipHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = textAlpha * 0.6f)
                )
            }
        }
    }
}

// ── Tier button ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TierButton(
    tier: TierDisplayItem,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val isAk47      = tier.variation == GameVariation.AK47
    val bgColor     = if (canAfford) Color(0xFF1B2F50) else Color(0xFF111827)
    val borderColor = when {
        !canAfford -> Color.White.copy(alpha = 0.1f)
        isAk47 -> Color(0xFFFFB300)
        else -> Color(0xFF4A6FA5)
    }
    val textAlpha   = if (canAfford) 1f else 0.35f
    val cardHeight  = if (isAk47) 80.dp else 68.dp

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .combinedClickable(onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = bgColor),
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = tier.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = textAlpha)
                    )
                    Text(
                        text = "Blind ${tier.bootFormatted}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFD700).copy(alpha = textAlpha * 0.85f)
                    )
                    if (isAk47) {
                        Text(
                            text = "A, K, 4, 7 are Jokers",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFB300).copy(alpha = textAlpha * 0.9f)
                        )
                    }
                }
                if (!canAfford) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = "Insufficient chips",
                        tint = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (tier.badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .background(Color(0xFFFF6B00), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(tier.badge, style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}
