package com.apnagames.teenpatti.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apnagames.teenpatti.data.SocialApi
import com.apnagames.teenpatti.presentation.social.SocialTab
import com.apnagames.teenpatti.presentation.social.SocialUiState

// ── Design tokens ─────────────────────────────────────────────────────────────

private val BgTop    = Color(0xFF0D0829)
private val BgMid    = Color(0xFF1A1054)
private val BgBottom = Color(0xFF0F0635)
private val Gold     = Color(0xFFFFC400)
private val GoldDim  = Color(0xFFE5AC00)
private val Silver   = Color(0xFFC0C0C0)
private val Bronze   = Color(0xFFCD7F32)
private val TextPrim = Color(0xFFFFFFFF)
private val TextSec  = Color(0xFFBDB7E7)
private val CardBg   = Color(0xFF1E1456)
private val Divider  = Color(0xFF2C1F77)
private val AccentGreen = Color(0xFF26D07C)
private val AccentRed   = Color(0xFFFF4D6A)

private fun formatChips(chips: Long): String = when {
    chips >= 1_000_000 -> "%.1fCr".format(chips / 1_000_000.0)
    chips >= 100_000   -> "%.0fL".format(chips / 100_000.0)
    chips >= 1_000     -> "${chips / 1_000}K"
    else               -> chips.toString()
}

// ── Root screen ───────────────────────────────────────────────────────────────

@Composable
fun SocialScreen(
    state: SocialUiState,
    onBack: () -> Unit,
    onSelectTab: (SocialTab) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHost.showSnackbar(it)
            onDismissMessage()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgMid, BgBottom)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Header ────────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.Close, contentDescription = "Back", tint = TextPrim)
                }
                Text(
                    text = "Social",
                    color = TextPrim,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                // Spacer to balance the close button
                Box(modifier = Modifier.size(48.dp))
            }

            // ── Tab strip ─────────────────────────────────────────────────────
            val tabs = SocialTab.values()
            val selectedIndex = tabs.indexOf(state.selectedTab)
            TabRow(
                selectedTabIndex = selectedIndex,
                containerColor = Color(0xFF120B40),
                contentColor = Gold,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                        color = Gold
                    )
                }
            ) {
                tabs.forEach { tab ->
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = {
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = if (state.selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.selectedTab == tab) Gold else TextSec
                            )
                        }
                    )
                }
            }

            // ── Tab content ───────────────────────────────────────────────────
            when (state.selectedTab) {
                SocialTab.FRIENDS ->
                    FriendsTab(
                        friends = state.friends,
                        pendingInbound = state.pendingInbound,
                        onAccept = onAccept,
                        onDecline = onDecline,
                        onRemove = onRemoveFriend
                    )

                SocialTab.RECENT ->
                    RecentTab(
                        players = state.recentPlayers,
                        onAddFriend = onSendFriendRequest
                    )

                SocialTab.LEADERBOARD ->
                    FriendLeaderboardTab(
                        entries = state.leaderboardEntries,
                        yourRank = state.yourLeaderboardRank,
                        yourChips = state.yourLeaderboardChips
                    )
            }
        }

        // Snackbar for action feedback
        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            snackbar = { data ->
                Snackbar(
                    containerColor = CardBg,
                    contentColor = TextPrim
                ) {
                    Text(data.visuals.message)
                }
            }
        )
    }
}

// ── Friends tab ───────────────────────────────────────────────────────────────

@Composable
private fun FriendsTab(
    friends: List<SocialApi.Friend>,
    pendingInbound: List<SocialApi.PendingRequest>,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    if (friends.isEmpty() && pendingInbound.isEmpty()) {
        EmptyState(
            icon = "👥",
            title = "No friends yet",
            subtitle = "Play games to meet people, then add them from the Recent tab"
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (pendingInbound.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                SectionHeader(
                    title = "Requests",
                    count = pendingInbound.size
                )
            }
            items(pendingInbound, key = { it.userId }) { req ->
                PendingRequestCard(
                    request = req,
                    onAccept = { onAccept(req.userId) },
                    onDecline = { onDecline(req.userId) }
                )
            }
        }

        if (friends.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(if (pendingInbound.isNotEmpty()) 4.dp else 12.dp))
                SectionHeader(title = "Friends", count = friends.size)
            }
            items(friends, key = { it.userId }) { friend ->
                FriendCard(friend = friend, onRemove = { onRemove(friend.userId) })
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PendingRequestCard(
    request: SocialApi.PendingRequest,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(name = request.displayName)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = request.displayName.ifBlank { "Player" },
                color = TextPrim,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Wants to be friends",
                color = TextSec,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        // Accept
        IconButton(
            onClick = onAccept,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(AccentGreen.copy(alpha = 0.15f))
        ) {
            Icon(Icons.Default.Check, contentDescription = "Accept", tint = AccentGreen, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(4.dp))
        // Decline
        IconButton(
            onClick = onDecline,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(AccentRed.copy(alpha = 0.15f))
        ) {
            Icon(Icons.Default.Close, contentDescription = "Decline", tint = AccentRed, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun FriendCard(friend: SocialApi.Friend, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(name = friend.displayName)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = friend.displayName.ifBlank { "Player" },
            color = TextPrim,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Default.PersonRemove,
                contentDescription = "Remove friend",
                tint = TextSec,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ── Recent tab ────────────────────────────────────────────────────────────────

@Composable
private fun RecentTab(
    players: List<SocialApi.RecentPlayer>,
    onAddFriend: (String) -> Unit
) {
    if (players.isEmpty()) {
        EmptyState(
            icon = "🃏",
            title = "No recent players",
            subtitle = "Play a game — your co-players will appear here"
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Spacer(modifier = Modifier.height(12.dp)) }
        items(players, key = { it.userId }) { player ->
            RecentPlayerCard(player = player, onAddFriend = { onAddFriend(player.userId) })
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RecentPlayerCard(
    player: SocialApi.RecentPlayer,
    onAddFriend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(name = player.displayName)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = player.displayName.ifBlank { "Player" },
            color = TextPrim,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!player.isFriend) {
            OutlinedButton(
                onClick = onAddFriend,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                border = androidx.compose.foundation.BorderStroke(1.dp, Gold)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Invite", fontSize = 12.sp)
            }
        } else {
            Text(text = "✓ Friend", color = AccentGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ── Friends Leaderboard tab ───────────────────────────────────────────────────

@Composable
private fun FriendLeaderboardTab(
    entries: List<SocialApi.FriendLeaderboardEntry>,
    yourRank: Int,
    yourChips: Long
) {
    if (entries.isEmpty()) {
        EmptyState(
            icon = "🏆",
            title = "No leaderboard yet",
            subtitle = "Add friends to see who has the most chips!"
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Your rank summary card
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF4A1F7C), Color(0xFF2C0F5E))))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your rank among friends",
                            color = TextSec,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (yourRank > 0) "#$yourRank" else "—",
                            color = Gold,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Chips", color = TextSec, fontSize = 12.sp)
                        Text(
                            text = formatChips(yourChips),
                            color = TextPrim,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        items(entries, key = { it.userId }) { entry ->
            LeaderboardRow(entry = entry)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun LeaderboardRow(entry: SocialApi.FriendLeaderboardEntry) {
    val rankColor = when (entry.rank) {
        1 -> Gold
        2 -> Silver
        3 -> Bronze
        else -> TextSec
    }
    val rowBg = if (entry.isMe)
        Brush.horizontalGradient(listOf(Color(0xFF2A1470), Color(0xFF1E0E56)))
    else
        Brush.horizontalGradient(listOf(CardBg, CardBg))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(rowBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#${entry.rank}",
                color = rankColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AvatarCircle(name = entry.displayName, size = 32)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (entry.isMe) "${entry.displayName} (You)" else entry.displayName,
                color = if (entry.isMe) Gold else TextPrim,
                fontWeight = if (entry.isMe) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = formatChips(entry.chips),
            color = if (entry.isMe) Gold else TextPrim,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

// ── Shared helpers ────────────────────────────────────────────────────────────

@Composable
private fun AvatarCircle(name: String, size: Int = 38) {
    val initials = name.trim().take(1).uppercase().ifBlank { "?" }
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF7C4DFF), Color(0xFF512DA8)))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = TextPrim,
            fontWeight = FontWeight.Bold,
            fontSize = (size * 0.4f).sp
        )
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Text(
        text = "$title ($count)",
        color = TextSec,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun EmptyState(icon: String, title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = icon, fontSize = 48.sp)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            color = TextPrim,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            color = TextSec,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}
