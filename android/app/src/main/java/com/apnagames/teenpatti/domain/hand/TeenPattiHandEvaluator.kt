package com.apnagames.teenpatti.domain.hand

import com.apnagames.teenpatti.domain.model.Card
import com.apnagames.teenpatti.domain.model.Rank

object TeenPattiHandEvaluator {

    fun evaluate(hand: List<Card>): HandRank {
        require(hand.size == 3) { "Teen Patti hand must have 3 cards" }

        val ranks = hand.map { it.rank.value }.sortedDescending()
        val suits = hand.map { it.suit }

        val isTrail = hand.all { it.rank == hand[0].rank }
        if (isTrail) {
            val v = hand[0].rank.value
            return HandRank(
                category = HandCategory.TRAIL,
                tiebreak = listOf(v),
                label = "Trail (${hand[0].rank.label})"
            )
        }

        val isColor = suits.distinct().size == 1
        val seqInfo = sequenceInfo(hand.map { it.rank })
        val isSequence = seqInfo != null
        val isPureSequence = isSequence && isColor

        if (isPureSequence) {
            return HandRank(
                category = HandCategory.PURE_SEQUENCE,
                tiebreak = listOf(seqInfo!!.highCardValue),
                label = "Pure Sequence"
            )
        }

        if (isSequence) {
            return HandRank(
                category = HandCategory.SEQUENCE,
                tiebreak = listOf(seqInfo!!.highCardValue),
                label = "Sequence"
            )
        }

        // Pair
        val counts = hand.groupBy { it.rank.value }.mapValues { it.value.size }
        val pairRank = counts.entries.firstOrNull { it.value == 2 }?.key
        if (pairRank != null) {
            val kicker = counts.entries.first { it.value == 1 }.key
            return HandRank(
                category = HandCategory.PAIR,
                tiebreak = listOf(pairRank, kicker),
                label = "Pair (${rankLabel(pairRank)})"
            )
        }

        if (isColor) {
            return HandRank(
                category = HandCategory.COLOR,
                tiebreak = ranks,
                label = "Color"
            )
        }

        // High card
        return HandRank(
            category = HandCategory.HIGH_CARD,
            tiebreak = ranks,
            label = "High Card"
        )
    }

    fun compare(a: HandRank, b: HandRank): Int = compareMuflis(a, b, muflis = false)

    /** Muflis-aware comparison: pass [muflis]=true to invert so lower hands win. */
    fun compareMuflis(a: HandRank, b: HandRank, muflis: Boolean): Int {
        if (a.category.strength != b.category.strength) {
            val cmp = a.category.strength.compareTo(b.category.strength)
            return if (muflis) -cmp else cmp
        }
        // Lexicographic tiebreak (also inverted in Muflis)
        val n = maxOf(a.tiebreak.size, b.tiebreak.size)
        for (i in 0 until n) {
            val av = a.tiebreak.getOrElse(i) { 0 }
            val bv = b.tiebreak.getOrElse(i) { 0 }
            if (av != bv) {
                val cmp = av.compareTo(bv)
                return if (muflis) -cmp else cmp
            }
        }
        return 0
    }

    private data class Seq(val highCardValue: Int)

    // Teen Patti sequences include A-2-3 as the lowest sequence.
    private fun sequenceInfo(ranks: List<Rank>): Seq? {
        val v = ranks.map { it.value }.sorted()
        // normal sequence like 5-6-7
        val isNormal = v[0] + 1 == v[1] && v[1] + 1 == v[2]
        if (isNormal) return Seq(highCardValue = v[2])

        // A-2-3 special case: values [2,3,14]
        val isA23 = (v[0] == 2 && v[1] == 3 && v[2] == 14)
        if (isA23) return Seq(highCardValue = 3) // treat as lowest sequence
        return null
    }

    private fun rankLabel(value: Int): String =
        Rank.entries.firstOrNull { it.value == value }?.label ?: value.toString()
}
