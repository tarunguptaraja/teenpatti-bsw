package com.apnagames.teenpatti.data

import android.content.Context

private const val PREFS_NAME = "leaderboard_store"
private const val KEY_WEEK_EPOCH = "leaderboard_week_epoch"
private const val KEY_WEEKLY_CHIPS = "leaderboard_weekly_chips_you"
private const val MILLIS_PER_WEEK = 7 * 86400 * 1000L

/** One row on the leaderboard. */
data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val chipsWon: Long,
    val isYou: Boolean = false,
    val avatarId: Int = 0,
    val flagId: Int = 0,
    val games: Int = 0
)

/** Top 10 reward config: rank -> chips. */
val LEADERBOARD_TOP10_REWARDS: Map<Int, Long> = mapOf(
    1 to 5_000_000L,   // 50L
    2 to 3_000_000L,   // 30L
    3 to 2_000_000L,   // 20L
    4 to 1_000_000L,   // 10L
    5 to 1_000_000L, 6 to 500_000L,     // 5L
    7 to 500_000L, 8 to 500_000L, 9 to 500_000L, 10 to 500_000L
)

/** Mock names for top 40 (deterministic per week). */
private val MOCK_NAMES = listOf(
    "Ravi",
    "Ayesha",
    "Vikram",
    "Sana",
    "Arjun",
    "Priya",
    "Rohan",
    "Kavya",
    "Aditya",
    "Neha",
    "Karan",
    "Ananya",
    "Rahul",
    "Isha",
    "Dev",
    "Meera",
    "Arun",
    "Pooja",
    "Vivek",
    "Divya",
    "Sanjay",
    "Riya",
    "Amit",
    "Kriti",
    "Raj",
    "Sneha",
    "Nikhil",
    "Tanvi",
    "Varun",
    "Shreya",
    "Akash",
    "Nidhi",
    "Rishabh",
    "Pragya",
    "Yash",
    "Aarti",
    "Harsh",
    "Simran",
    "Kunal",
    "Preeti"
)

object LeaderboardStore {
    @Volatile
    private var initialized = false
    private var appContext: Context? = null

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun currentWeekEpoch(): Long = System.currentTimeMillis() / MILLIS_PER_WEEK

    private fun ensureWeekReset() {
        val prefs = prefs() ?: return
        val week = currentWeekEpoch()
        val stored = prefs.getLong(KEY_WEEK_EPOCH, -1L)
        if (stored != week) {
            prefs.edit().putLong(KEY_WEEK_EPOCH, week).putLong(KEY_WEEKLY_CHIPS, 0L).apply()
        }
    }

    /** Call when "You" win a round. */
    fun recordWeeklyWin(playerName: String, chipsWon: Long) {
        if (playerName != "You") return
        ensureWeekReset()
        val prefs = prefs() ?: return
        val current = prefs.getLong(KEY_WEEKLY_CHIPS, 0L)
        prefs.edit().putLong(KEY_WEEKLY_CHIPS, current + chipsWon).apply()
    }

    fun getWeeklyChipsForYou(): Long {
        ensureWeekReset()
        return prefs()?.getLong(KEY_WEEKLY_CHIPS, 0L) ?: 0L
    }

    /** Build top 40 list with "You" at your rank. Deterministic mock from week seed. */
    fun getTop40WithYou(): List<LeaderboardEntry> {
        ensureWeekReset()
        val yourChips = getWeeklyChipsForYou()
        val week = currentWeekEpoch()
        val random = kotlin.random.Random(week)
        val mockEntries = MOCK_NAMES.mapIndexed { index, name ->
            val chips = 1_000_000L + (random.nextLong(0, 15_000_000L)) + (40 - index) * 200_000L
            LeaderboardEntry(rank = 0, name = name, chipsWon = chips.coerceAtLeast(0L))
        }.sortedByDescending { it.chipsWon }.take(40)
            .mapIndexed { index, e -> e.copy(rank = index + 1) }.toMutableList()

        val countAboveYou = mockEntries.count { it.chipsWon > yourChips }
        val oneBasedRank = countAboveYou + 1

        return when {
            oneBasedRank <= 40 -> {
                val out = mockEntries.toMutableList()
                out[countAboveYou] = LeaderboardEntry(
                    rank = oneBasedRank, name = "You", chipsWon = yourChips, isYou = true
                )
                out
            }

            else -> mockEntries + LeaderboardEntry(
                rank = oneBasedRank, name = "You", chipsWon = yourChips, isYou = true
            )
        }
    }

    fun getYourRank(): Int {
        val list = getTop40WithYou()
        return list.find { it.isYou }?.rank ?: 41
    }

    /** Milliseconds until next week boundary (simple epoch week roll). */
    fun getMillisUntilReset(): Long {
        val now = System.currentTimeMillis()
        val nextWeek = (now / MILLIS_PER_WEEK + 1) * MILLIS_PER_WEEK
        return (nextWeek - now).coerceAtLeast(0L)
    }
}
