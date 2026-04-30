package com.apnagames.teenpatti.data

import android.content.Context
import com.apnagames.teenpatti.domain.hand.HandCategory
import com.apnagames.teenpatti.domain.hand.HandRank
import com.apnagames.teenpatti.domain.hand.TeenPattiHandEvaluator
import com.apnagames.teenpatti.domain.model.Card
import com.apnagames.teenpatti.domain.model.Rank
import com.apnagames.teenpatti.domain.model.Suit
import kotlin.random.Random

private const val PREFS_NAME = "lucky_cards_store"
private const val KEY_EPOCH_DAY = "lucky_epoch_day"
private const val KEY_CARDS_COUNT = "lucky_cards_count"
private const val KEY_REVEALED = "lucky_revealed"
private const val KEY_CLAIMED = "lucky_claimed"
private const val KEY_DOUBLED = "lucky_doubled"
private const val KEY_CARD_1 = "lucky_c1"
private const val KEY_CARD_2 = "lucky_c2"
private const val KEY_CARD_3 = "lucky_c3"
private const val MILLIS_PER_DAY = 86400_000L

/** Reward in chips per hand type. Trail of Aces handled separately. */
private val REWARD_BY_CATEGORY: Map<HandCategory, Long> = mapOf(
    HandCategory.TRAIL to 2_400_000L,           // 24L
    HandCategory.PURE_SEQUENCE to 2_400_000L,  // 24L
    HandCategory.SEQUENCE to 1_500_000L,       // 1.5L
    HandCategory.COLOR to 1_020_000L,          // 1.02L
    HandCategory.PAIR to 30_000L,
    HandCategory.HIGH_CARD to 6_600L
)

private const val TRAIL_OF_ACES_CHIPS = 60_000_000L // 6 Cr

fun rewardForHandRank(rank: HandRank): Long {
    if (rank.category == HandCategory.TRAIL && rank.tiebreak.firstOrNull() == 14) {
        return TRAIL_OF_ACES_CHIPS
    }
    return REWARD_BY_CATEGORY[rank.category] ?: 6_600L
}

/** Prize row for expandable list. */
data class LuckyCardsPrizeRow(val handLabel: String, val rewardChips: Long)

val LUCKY_CARDS_PRIZE_BREAKDOWN: List<LuckyCardsPrizeRow> = listOf(
    LuckyCardsPrizeRow("Trail of Aces", 60_000_000L),
    LuckyCardsPrizeRow("Trail", 2_400_000L),
    LuckyCardsPrizeRow("Pure Sequence", 2_400_000L),
    LuckyCardsPrizeRow("Sequence", 1_500_000L),
    LuckyCardsPrizeRow("Color", 1_020_000L),
    LuckyCardsPrizeRow("Pair", 30_000L),
    LuckyCardsPrizeRow("High Card", 6_600L)
)

private fun cardToStorage(c: Card): String = "${c.rank.ordinal},${c.suit.ordinal}"
private fun storageToCard(s: String): Card? {
    val parts = s.split(",")
    if (parts.size != 2) return null
    val r = parts[0].toIntOrNull() ?: return null
    val u = parts[1].toIntOrNull() ?: return null
    val rank = Rank.entries.getOrNull(r) ?: return null
    val suit = Suit.entries.getOrNull(u) ?: return null
    return Card(rank, suit)
}

object LuckyCardsStore {
    @Volatile
    private var initialized = false
    private var appContext: Context? = null

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayEpochDay(): Long = System.currentTimeMillis() / MILLIS_PER_DAY

    private fun ensureDayReset() {
        val prefs = prefs() ?: return
        val today = todayEpochDay()
        val stored = prefs.getLong(KEY_EPOCH_DAY, -1L)
        if (stored != today) {
            prefs.edit()
                .putLong(KEY_EPOCH_DAY, today)
                .putInt(KEY_CARDS_COUNT, 3) // Grant 3 cards per day (in full game: 1 per friend)
                .remove(KEY_REVEALED)
                .remove(KEY_CLAIMED)
                .remove(KEY_DOUBLED)
                .remove(KEY_CARD_1)
                .remove(KEY_CARD_2)
                .remove(KEY_CARD_3)
                .apply()
        }
    }

    fun getCardsCount(): Int {
        ensureDayReset()
        return prefs()?.getInt(KEY_CARDS_COUNT, 0) ?: 0
    }

    /** Call when user receives a card (e.g. from friend or daily grant). Max 3 per day. */
    fun addCard() {
        ensureDayReset()
        val prefs = prefs() ?: return
        val current = prefs.getInt(KEY_CARDS_COUNT, 0)
        if (current >= 3) return
        prefs.edit().putInt(KEY_CARDS_COUNT, current + 1).apply()
    }

    fun isRevealed(): Boolean {
        ensureDayReset()
        return prefs()?.getBoolean(KEY_REVEALED, false) ?: false
    }

    fun getRevealedCards(): List<Card>? {
        ensureDayReset()
        val prefs = prefs() ?: return null
        if (!prefs.getBoolean(KEY_REVEALED, false)) return null
        val c1 = storageToCard(prefs.getString(KEY_CARD_1, "") ?: "")
        val c2 = storageToCard(prefs.getString(KEY_CARD_2, "") ?: "")
        val c3 = storageToCard(prefs.getString(KEY_CARD_3, "") ?: "")
        if (c1 == null || c2 == null || c3 == null) return null
        return listOf(c1, c2, c3)
    }

    /** Reveal 3 cards: generate random hand, persist, return hand rank and reward. */
    fun reveal(): HandRank? {
        ensureDayReset()
        val prefs = prefs() ?: return null
        if (prefs.getInt(KEY_CARDS_COUNT, 0) < 3) return null
        if (prefs.getBoolean(KEY_REVEALED, false)) return null
        val hand = generateRandomHand()
        prefs.edit()
            .putBoolean(KEY_REVEALED, true)
            .putString(KEY_CARD_1, cardToStorage(hand[0]))
            .putString(KEY_CARD_2, cardToStorage(hand[1]))
            .putString(KEY_CARD_3, cardToStorage(hand[2]))
            .apply()
        return TeenPattiHandEvaluator.evaluate(hand)
    }

    private fun generateRandomHand(): List<Card> {
        val deck = Suit.entries.flatMap { s -> Rank.entries.map { r -> Card(r, s) } }
        return deck.shuffled(Random).take(3)
    }

    fun isClaimed(): Boolean {
        ensureDayReset()
        return prefs()?.getBoolean(KEY_CLAIMED, false) ?: false
    }

    fun setClaimed() {
        prefs()?.edit()?.putBoolean(KEY_CLAIMED, true)?.apply()
    }

    fun isDoubled(): Boolean {
        ensureDayReset()
        return prefs()?.getBoolean(KEY_DOUBLED, false) ?: false
    }

    fun setDoubled() {
        prefs()?.edit()?.putBoolean(KEY_DOUBLED, true)?.apply()
    }

    /** Milliseconds until next day 00:00 local (simple UTC day roll for consistency). */
    fun getMillisUntilReset(): Long {
        val now = System.currentTimeMillis()
        val day = now / MILLIS_PER_DAY
        val nextMidnight = (day + 1) * MILLIS_PER_DAY
        return (nextMidnight - now).coerceAtLeast(0L)
    }
}
