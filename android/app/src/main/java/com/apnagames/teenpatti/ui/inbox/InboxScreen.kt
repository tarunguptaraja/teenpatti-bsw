package com.apnagames.teenpatti.ui.inbox

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.InboxApi
import com.apnagames.teenpatti.ui.common.OutlinedShadowText
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme
import com.apnagames.teenpatti.utils.montserrat
import network.chaintech.sdpcomposemultiplatform.sdp
import network.chaintech.sdpcomposemultiplatform.ssp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@Composable
fun InboxScreen(
    state: InboxUiState,
    onBack: () -> Unit = {},
    onMarkRead: (Long) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    Column(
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
        // ── Top bar ──────────────────────────────────────────────────────────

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
                    text = "Inbox",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.ssp,
                    fontFamily = montserrat
                )
            }
            if (state.hasUnread) {
                Row(
                    modifier = Modifier
                        .padding(end = 8.sdp)
                        .clip(RoundedCornerShape(20.sdp))
                        .background(Color(0xFF27C1FF).copy(alpha = 0.18f))
                        .border(
                            1.sdp, Color(0xFF27C1FF).copy(alpha = 0.4f), RoundedCornerShape(20.sdp)
                        )
                        .clickable(onClick = onMarkAllRead)
                        .padding(horizontal = 10.sdp, vertical = 2.sdp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.sdp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF27C1FF),
                        modifier = Modifier.size(14.sdp)
                    )
                    Text(
                        "Mark all read",
                        color = Color(0xFF27C1FF),
                        fontSize = 10.ssp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = montserrat
                    )
                }
            }
        }

        // ── Content ──────────────────────────────────────────────────────────
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF27C1FF))
                }
            }

            state.messages.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📭", fontSize = 40.ssp)
                        Spacer(modifier = Modifier.height(12.sdp))
                        Text(
                            "No messages yet",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.ssp,
                            fontFamily = montserrat
                        )
                        Text(
                            "Promos and notifications will appear here",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 12.ssp,
                            fontFamily = montserrat
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.sdp, vertical = 8.sdp
                    )
                ) {
                    val lastIndex = state.messages.lastIndex
                    itemsIndexed(state.messages, key = { _, it -> it.id }) { index, msg ->
                        MessageCard(
                            message = msg,
                            onRead = { if (!msg.isRead) onMarkRead(msg.id) },
                            onNavigate = onNavigate
                        )

                        if (index != lastIndex) {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.1f),
                                thickness = 1.sdp,
                                modifier = Modifier.padding(vertical = 6.sdp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageCard(
    message: InboxApi.InboxMessage, onRead: () -> Unit = {}, onNavigate: (String) -> Unit = {}
) {
    val typeInfo = typeInfo(message.type)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRead() }) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.sdp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Type icon
            Box(
                modifier = Modifier
                    .size(40.sdp)
                    .clip(RoundedCornerShape(10.sdp))
                    .background(typeInfo.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(typeInfo.emoji, fontSize = 20.ssp)
            }

            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.title,
                        color = if (!message.isRead) Color.White else Color.White.copy(alpha = 0.7f),
                        fontSize = 10.ssp,
                        maxLines = 1,
                        fontWeight = FontWeight.Bold,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        fontFamily = montserrat
                    )
                }
                Spacer(modifier = Modifier.height(1.sdp))
                Text(
                    text = message.body,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 9.ssp,
                    maxLines = 2,
                    lineHeight = 12.ssp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = montserrat,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.sdp),
                    modifier = Modifier.wrapContentWidth()
                ) {
                    Text(
                        text = relativeTime(message.createdAt),
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.ssp
                    )

                    if (!message.isRead) {
                        Box(
                            modifier = Modifier
                                .size(6.sdp)
                                .clip(CircleShape)
                                .background(typeInfo.accent)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 🎯 CTA Button (Bottom aligned)
                if (!message.ctaLabel.isNullOrBlank() && !message.ctaRoute.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .width(52.sdp)
                            .height(26.sdp)
                            .clickable { onNavigate(message.ctaRoute) },
                        contentAlignment = Alignment.Center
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
                                text = message.ctaLabel,
                                shadowColor = Color(0xFF0E4104),
                                fontSize = 8.ssp,
                                maxLines = 2
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(52.sdp))
                }
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private data class TypeInfo(val emoji: String, val accent: Color)

private fun typeInfo(type: String): TypeInfo = when (type) {
    "promo" -> TypeInfo("📢", Color(0xFFFFB300))
    "tournament_result" -> TypeInfo("🏆", Color(0xFF2FD29F))
    "leaderboard_closed" -> TypeInfo("🥇", Color(0xFFB9F2FF))
    "referral" -> TypeInfo("🎉", Color(0xFF4EE3A8))
    else -> TypeInfo("🔔", Color(0xFF9EB5C7))  // admin
}

private fun relativeTime(iso: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).also {
            it.timeZone = TimeZone.getTimeZone("UTC")
        }
        val date: Date = sdf.parse(iso.take(19)) ?: return ""
        val diffMs = System.currentTimeMillis() - date.time
        when {
            diffMs < TimeUnit.MINUTES.toMillis(1) -> "now"
            diffMs < TimeUnit.HOURS.toMillis(1) -> "${diffMs / TimeUnit.MINUTES.toMillis(1)}m"
            diffMs < TimeUnit.DAYS.toMillis(1) -> "${diffMs / TimeUnit.HOURS.toMillis(1)}h"
            diffMs < TimeUnit.DAYS.toMillis(7) -> "${diffMs / TimeUnit.DAYS.toMillis(1)}d"
            else -> SimpleDateFormat("MMM d", Locale.US).format(date)
        }
    } catch (_: Exception) {
        ""
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Previews
// ──────────────────────────────────────────────────────────────────────────────

@Preview(
    name = "Inbox - Unread (Portrait)", showBackground = true, widthDp = 360, heightDp = 780
)
@Composable
fun ShopInboxPreview_InboxPortrait() {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).also {
        it.timeZone = TimeZone.getTimeZone("UTC")
    }
    val now = System.currentTimeMillis()

    val state = InboxUiState(
        isLoading = false, messages = listOf(
            InboxApi.InboxMessage(
                id = 101,
                type = "promo",
                title = "New Promo Just Dropped",
                body = "Claim your bonus chips and start winning today.",
                ctaLabel = "Shop",
                ctaRoute = "/shop",
                isRead = false,
                createdAt = sdf.format(Date(now - TimeUnit.MINUTES.toMillis(12)))
            ), InboxApi.InboxMessage(
                id = 102,
                type = "tournament_result",
                title = "Tournament Result",
                body = "You finished in the top bracket. Rewards are ready.",
                ctaLabel = null,
                ctaRoute = null,
                isRead = false,
                createdAt = sdf.format(Date(now - TimeUnit.HOURS.toMillis(3)))
            )
        ), error = null
    )

    TeenpattiTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            InboxScreen(
                state = state,
                onBack = {},
                onMarkRead = {},
                onMarkAllRead = {},
                onNavigate = {})
        }
    }
}
