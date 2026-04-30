package com.apnagames.teenpatti.ui.persona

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Palette ───────────────────────────────────────────────────────────────────
private val BgDeep    = Color(0xFF0A0B1E)
private val BgCard    = Color(0xFF13152E)
private val Accent    = Color(0xFFFFD700)
private val AccentSub = Color(0xFFBDB7E7)

private fun tierColor(tier: PersonaTier): Color = when (tier) {
    PersonaTier.BRONZE  -> Color(0xFFCD7F32)
    PersonaTier.SILVER  -> Color(0xFFC0C0C0)
    PersonaTier.GOLD    -> Color(0xFFFFD700)
    PersonaTier.DIAMOND -> Color(0xFF64B5F6)
}

private fun tierLabel(tier: PersonaTier): String = tier.name

private fun tierIcon(tier: PersonaTier): ImageVector = when (tier) {
    PersonaTier.BRONZE  -> Icons.Default.Star
    PersonaTier.SILVER  -> Icons.Default.EmojiEvents
    PersonaTier.GOLD    -> Icons.Default.EmojiEvents
    PersonaTier.DIAMOND -> Icons.Default.Diamond
}

private fun triggerLabel(raw: String): String = when (raw) {
    "first_purchase"   -> "First Purchase"
    "level_threshold"  -> "Level Threshold"
    "admin_override"   -> "Admin Override"
    else               -> raw.replace('_', ' ').trim()
}

// ═════════════════════════════════════════════════════════════════════════════
// PersonaScreen
// ═════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonaScreen(
    state: PersonaUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Persona", color = Accent, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AccentSub)
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = AccentSub)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0D0F24))
            )
        },
        containerColor = BgDeep
    ) { padding ->
        when {
            state.isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }
            }
            state.errorMessage != null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text(state.errorMessage, color = Color(0xFFEF5350), textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TierHeroCard(state)
                    if (state.config != null) MultipliersCard(state.config)
                    if (state.pendingTransition != null) PendingTransitionCard(state.pendingTransition)
                    HowPersonasWorkCard()
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

// ── Tier hero ─────────────────────────────────────────────────────────────────

@Composable
private fun TierHeroCard(state: PersonaUiState) {
    val color = tierColor(state.currentTier)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(color.copy(alpha = 0.18f), BgCard)),
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Tier badge circle
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f))
                    .border(2.dp, color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tierIcon(state.currentTier),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                tierLabel(state.currentTier),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text("Persona Tier", fontSize = 13.sp, color = AccentSub)
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = color.copy(alpha = 0.2f))
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem("Level", state.playerLevel.toString(), AccentSub)
                StatItem("Assigned", state.assignedAt.ifBlank { "—" }, AccentSub)
                StatItem("Transitions", state.appliedTransitionCount.toString(), AccentSub)
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, color = valueColor, fontSize = 15.sp)
        Text(label, fontSize = 11.sp, color = AccentSub.copy(alpha = 0.7f))
    }
}

// ── Multipliers ───────────────────────────────────────────────────────────────

@Composable
private fun MultipliersCard(config: PersonaConfigUi) {
    val color = tierColor(config.tier)
    SectionCard(title = "Reward Multipliers") {
        MultiplierRow(Icons.AutoMirrored.Filled.TrendingUp, "Reward",    config.rewardMultiplier,    color)
        MultiplierRow(Icons.Default.Star,                   "Welcome",   config.welcomeMultiplier,   color)
        MultiplierRow(Icons.Default.LocalFireDepartment,    "Streak",    config.streakMultiplier,    color)
        MultiplierRow(Icons.Default.Savings,                "Goolak",    config.piggyBankMultiplier, color)
        if (config.levelMin > 0 || config.levelMax > 0) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Level Range", fontSize = 12.sp, color = AccentSub)
                Text("${config.levelMin} – ${if (config.levelMax == 0) "∞" else config.levelMax.toString()}",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
        if (config.effectiveAt.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Config Since", fontSize = 12.sp, color = AccentSub)
                Text(config.effectiveAt, fontSize = 12.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun MultiplierRow(icon: ImageVector, label: String, multiplier: Double, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 13.sp, color = AccentSub, modifier = Modifier.weight(1f))
        val fmt = if (multiplier == multiplier.toLong().toDouble()) "${multiplier.toLong()}×" else "%.1f×".format(multiplier)
        val isBoost = multiplier > 1.0
        Text(fmt, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            color = if (isBoost) color else Color.White.copy(alpha = 0.5f))
    }
}

// ── Pending transition ────────────────────────────────────────────────────────

@Composable
private fun PendingTransitionCard(tx: PendingTransitionUi) {
    val toColor = tierColor(tx.toTier)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFF9800).copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Pending, contentDescription = null,
                    tint = Color(0xFFFF9800), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pending Tier Change", fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFF9800), fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TierChip(tx.fromTier)
                Text("  →  ", color = AccentSub, fontSize = 14.sp)
                TierChip(tx.toTier)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LabelValue("Trigger",   triggerLabel(tx.triggeredBy))
                LabelValue("Effective", tx.effectiveAt.ifBlank { "—" })
            }
            if (tx.applyMode == "DEFERRED") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null,
                        tint = AccentSub, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Will apply at game-end on effective date", fontSize = 11.sp, color = AccentSub)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null,
                        tint = toColor, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Immediate — takes effect now", fontSize = 11.sp, color = toColor)
                }
            }
        }
    }
}

@Composable
private fun TierChip(tier: PersonaTier) {
    val c = tierColor(tier)
    Box(
        modifier = Modifier
            .background(c.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
            .border(1.dp, c.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(tier.name, color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LabelValue(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = AccentSub.copy(alpha = 0.7f))
        Text(value, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
    }
}

// ── How it works ──────────────────────────────────────────────────────────────

@Composable
private fun HowPersonasWorkCard() {
    SectionCard(title = "How Personas Work") {
        val items = listOf(
            "🥉" to "Bronze — Starting tier for all players",
            "🥈" to "Silver — Unlocked by reaching level threshold",
            "🥇" to "Gold — Unlocked after first purchase or higher level",
            "💎" to "Diamond — Premium tier with highest multipliers",
            "⏳" to "Tier changes are deferred to the next game session",
            "🎁" to "Higher tiers multiply chips earned from rewards"
        )
        items.forEach { (emoji, text) ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Text(emoji, fontSize = 14.sp, modifier = Modifier.width(24.dp))
                Text(text, fontSize = 12.sp, color = AccentSub, modifier = Modifier.weight(1f))
            }
        }
    }
}

// ── Shared section card ───────────────────────────────────────────────────────

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = AccentSub, modifier = Modifier.padding(bottom = 10.dp))
        content()
    }
}
