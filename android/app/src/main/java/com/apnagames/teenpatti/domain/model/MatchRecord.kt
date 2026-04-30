package com.apnagames.teenpatti.domain.model

/**
 * A snapshot of one player's outcome in a finished round.
 */
data class PlayerMatchRecord(
    val name: String,
    /** e.g. ["A♠", "K♥", "7♣"] — empty if player was blind/packed before reveal */
    val cardLabels: List<String>,
    /** Total chips this player put into the pot during the round */
    val totalBet: Long,
    /** True if the player looked at their cards at any point */
    val wasSeen: Boolean,
    /** True if player packed before showdown */
    val isPacked: Boolean,
    /** True if this player won the pot */
    val isWinner: Boolean
)

/**
 * Full record of one completed round, stored in GameRepository (max 6 kept).
 */
data class MatchRecord(
    val roundNumber: Int,
    val players: List<PlayerMatchRecord>,
    /** Index into [players] of the winner; -1 if unknown */
    val winnerIndex: Int,
    val winnerAmount: Long,
    val roundSeed: Long
)
