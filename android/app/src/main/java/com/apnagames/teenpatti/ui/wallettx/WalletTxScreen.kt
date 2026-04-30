package com.apnagames.teenpatti.ui.wallettx

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.WalletApi
import com.apnagames.teenpatti.presentation.wallettx.WalletTxUiState

@Composable
fun WalletTxScreen(
    state: WalletTxUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2A1971), Color(0xFF180C47))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Top bar ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Transaction History",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color(0xFF8D6BFF))
                }
            }

            // ── Content ───────────────────────────────────────────────────────
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFFFA300))
                    }
                }

                state.error != null && state.transactions.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.error,
                                color = Color(0xFFFF6B6B),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                            TextButton(onClick = onRefresh) {
                                Text("Retry", color = Color(0xFFFFA300))
                            }
                        }
                    }
                }

                state.isEmpty -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No transactions yet.",
                            color = Color(0xFF9E9EC8),
                            fontSize = 14.sp
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Last ${state.transactions.size} transactions",
                                color = Color(0xFF9E9EC8),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        items(state.transactions, key = { it.id }) { txn ->
                            TransactionRow(txn)
                        }
                        if (state.loadMoreError != null) {
                            item {
                                Text(
                                    text = state.loadMoreError,
                                    color = Color(0xFFFF6B6B),
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (state.hasMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TextButton(
                                        onClick = onLoadMore,
                                        enabled = !state.isLoadingMore
                                    ) {
                                        if (state.isLoadingMore) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color(0xFFFFA300)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = if (state.isLoadingMore) "Loading..." else "Load more",
                                            color = Color(0xFFFFA300)
                                        )
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(txn: WalletApi.WalletTransaction) {
    val isCredit = txn.txnType == "credit"
    val amountColor = if (isCredit) Color(0xFF00E676) else Color(0xFFFF6B6B)
    val amountPrefix = if (isCredit) "+" else "-"
    val iconColor = if (isCredit) Color(0xFF00E676) else Color(0xFFFF6B6B)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF2C1D77).copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Direction icon
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Source label + timestamp
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = friendlySourceType(txn.sourceType),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = friendlyDate(txn.createdAt),
                color = Color(0xFF9E9EC8),
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Amount + currency
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isChipCurrency(txn.currencyCode)) {
                    Image(
                        painter = painterResource(id = R.drawable.coins),
                        contentDescription = "Chips",
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "$amountPrefix${formatChips(txn.amount)} ${friendlyCurrencyCode(txn.currencyCode)}",
                    color = amountColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "→ ${formatChips(txn.balanceAfter)}",
                color = Color(0xFF9E9EC8),
                fontSize = 11.sp
            )
        }
    }
}

private fun friendlySourceType(raw: String): String = when (raw) {
    "iap_purchase"       -> "💎 Gem / Chip Pack"
    "daily_reward"       -> "🎁 Daily Reward"
    "gullak_break"       -> "🐷 Gullak Claim"
    "buy_in"             -> "🎰 Table Buy-In"
    "cashout"            -> "💰 Table Cash-Out"
    "refund_buy_in"      -> "↩ Buy-In Refund"
    "welcome_bonus"      -> "🎉 Welcome Bonus"
    "referral_earn"      -> "👥 Referral Earn"
    "mission_reward"     -> "🎯 Mission Reward"
    "challenge_reward"   -> "⚔️ Challenge Reward"
    else                 -> raw.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun friendlyCurrencyCode(raw: String): String = when (raw.lowercase()) {
    "coins", "chips" -> "chips"
    else -> raw
}

private fun isChipCurrency(raw: String): Boolean {
    val c = raw.lowercase()
    return c == "chips" || c == "coins"
}

private fun friendlyDate(isoDate: String): String {
    // Show just the date portion: "2026-03-05T14:23:01Z" → "Mar 05, 2026"
    if (isoDate.length < 10) return isoDate
    val parts = isoDate.substring(0, 10).split("-")
    if (parts.size < 3) return isoDate
    val month = when (parts[1]) {
        "01" -> "Jan"; "02" -> "Feb"; "03" -> "Mar"; "04" -> "Apr"
        "05" -> "May"; "06" -> "Jun"; "07" -> "Jul"; "08" -> "Aug"
        "09" -> "Sep"; "10" -> "Oct"; "11" -> "Nov"; "12" -> "Dec"
        else -> parts[1]
    }
    val time = if (isoDate.length >= 16) isoDate.substring(11, 16) else ""
    return if (time.isNotEmpty()) "$month ${parts[2]}, ${parts[0]} $time" else "$month ${parts[2]}, ${parts[0]}"
}

private fun formatChips(amount: Long): String = when {
    amount >= 1_000_000L -> "${amount / 1_000_000L}M"
    amount >= 10_000L    -> "${amount / 1_000L}K"
    amount >= 1_000L     -> String.format("%.1fK", amount / 1_000.0)
    else                 -> amount.toString()
}
