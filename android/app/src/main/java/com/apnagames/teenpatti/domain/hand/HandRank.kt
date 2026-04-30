package com.apnagames.teenpatti.domain.hand

enum class HandCategory(val strength: Int) {
    HIGH_CARD(1),
    PAIR(2),
    COLOR(3),
    SEQUENCE(4),
    PURE_SEQUENCE(5),
    TRAIL(6)
}

data class HandRank(
    val category: HandCategory,
    // tie-break vector, higher is better (compare lexicographically)
    val tiebreak: List<Int>,
    val label: String
)
