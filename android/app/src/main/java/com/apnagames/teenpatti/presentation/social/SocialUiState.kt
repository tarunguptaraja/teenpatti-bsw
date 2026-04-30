package com.apnagames.teenpatti.presentation.social

import com.apnagames.teenpatti.data.SocialApi

data class SocialUiState(
    val isLoading: Boolean = false,
    val selectedTab: SocialTab = SocialTab.FRIENDS,
    val error: String? = null,

    // Friends tab
    val friends: List<SocialApi.Friend> = emptyList(),
    val pendingInbound: List<SocialApi.PendingRequest> = emptyList(),

    // Recent tab
    val recentPlayers: List<SocialApi.RecentPlayer> = emptyList(),

    // Friends Leaderboard tab
    val leaderboardEntries: List<SocialApi.FriendLeaderboardEntry> = emptyList(),
    val yourLeaderboardRank: Int = 0,
    val yourLeaderboardChips: Long = 0L,

    // Action feedback
    val actionMessage: String? = null,
)

enum class SocialTab(val label: String) {
    FRIENDS("Friends"),
    RECENT("Recent"),
    LEADERBOARD("Leaderboard")
}
