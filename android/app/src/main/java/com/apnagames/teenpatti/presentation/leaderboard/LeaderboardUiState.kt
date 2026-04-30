package com.apnagames.teenpatti.presentation.leaderboard

import com.apnagames.teenpatti.data.LeaderboardEntry

data class LeaderboardUiState(
    val entries: List<LeaderboardEntry> = emptyList(),
    val lastWeekEntries: List<LeaderboardEntry> = emptyList(),
    val lastWeekEpoch: Long = 0L,
    val yourRank: Int = 0,
    val yourChips: Long = 0L,
    val countdownMillis: Long = 0L,
    /** Prize config fetched from server: rank → chips. Empty until loaded. */
    val prizes: Map<Int, Long> = emptyMap()
)
