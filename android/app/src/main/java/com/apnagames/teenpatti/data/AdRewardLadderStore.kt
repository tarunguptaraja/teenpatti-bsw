package com.apnagames.teenpatti.data

import android.content.Context

private const val PREFS_NAME = "ad_reward_ladder_store"
private const val KEY_EPOCH_DAY = "ads_epoch_day"
private const val KEY_ADS_COUNT = "ads_count_today"
private const val KEY_CLAIMED_MILESTONES = "claimed_milestones"
private const val MILLIS_PER_DAY = 86400_000L

/** Milestone: (ads required, bonus chips). */
data class AdMilestone(
    val adsRequired: Int, val bonusChips: Long, val isMileStoneBig: Boolean = false
)

object AD_LADDER_CONFIG {
    val baseRewardChips: Long = 20_000L
    val dailyCap: Int = 20

    /** Sorted by ads required ascending. */
    val milestones: List<AdMilestone> = listOf(
        AdMilestone(1, 20_000L, false),
        AdMilestone(2, 20_000L, false),
        AdMilestone(3, 20_000L, false),
        AdMilestone(4, 20_000L, false),
        AdMilestone(5, 80_000L, true),
        AdMilestone(6, 20_000L, false),
        AdMilestone(7, 20_000L, false),
        AdMilestone(8, 20_000L, false),
        AdMilestone(9, 20_000L, false),
        AdMilestone(10, 100_000L, true),
        AdMilestone(11, 20_000L, false),
        AdMilestone(12, 20_000L, true),
        AdMilestone(13, 20_000L, false),
        AdMilestone(14, 20_000L, false),
        AdMilestone(15, 140_000L, true),
        AdMilestone(16, 20_000L, false),
        AdMilestone(17, 20_000L, false),
        AdMilestone(18, 20_000L, false),
        AdMilestone(19, 20_000L, false),
        AdMilestone(20, 260_000L, true)
    )
    val totalPossibleBonus: Long = milestones.sumOf { it.bonusChips }
    val totalPossibleDisplay: String = "10 Lakh"
}

object AdRewardLadderStore {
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

    /** Milliseconds until next UTC midnight (simple daily reset). */
    fun millisUntilReset(): Long {
        val now = System.currentTimeMillis()
        val day = now / MILLIS_PER_DAY
        val nextMidnight = (day + 1) * MILLIS_PER_DAY
        return (nextMidnight - now).coerceAtLeast(0L)
    }

    private fun ensureDayReset() {
        val prefs = prefs() ?: return
        val today = todayEpochDay()
        val storedDay = prefs.getLong(KEY_EPOCH_DAY, -1L)
        if (storedDay != today) {
            prefs.edit().putLong(KEY_EPOCH_DAY, today).putInt(KEY_ADS_COUNT, 0)
                .putString(KEY_CLAIMED_MILESTONES, "").apply()
        }
    }

    fun getAdsWatchedToday(): Int {
        ensureDayReset()
        return prefs()?.getInt(KEY_ADS_COUNT, 0) ?: 0
    }

    fun getClaimedMilestoneAds(): Set<Int> {
        ensureDayReset()
        val raw = prefs()?.getString(KEY_CLAIMED_MILESTONES, "") ?: ""
        if (raw.isEmpty()) return emptySet()
        return raw.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }

    /** Call after a successful ad view: increments count, returns new count. Claims any newly reached milestone. */
    fun recordAdWatched(): Int {
        ensureDayReset()
        val prefs = prefs() ?: return getAdsWatchedToday()
        val count = (prefs.getInt(KEY_ADS_COUNT, 0) + 1).coerceAtMost(AD_LADDER_CONFIG.dailyCap)
        val claimed =
            prefs.getString(KEY_CLAIMED_MILESTONES, "")?.split(",")?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet()
        val toClaim =
            AD_LADDER_CONFIG.milestones.filter { it.adsRequired <= count && it.adsRequired !in claimed }
                .map { it.adsRequired }
        val newClaimed = (claimed + toClaim).joinToString(",")
        prefs.edit().putInt(KEY_ADS_COUNT, count).putString(KEY_CLAIMED_MILESTONES, newClaimed)
            .apply()
        return count
    }

    /** Returns bonus chips for a milestone that was just reached (call after recordAdWatched). */
    fun getJustReachedMilestoneBonus(newCount: Int, previousClaimed: Set<Int>): Long {
        return AD_LADDER_CONFIG.milestones.filter { it.adsRequired <= newCount && it.adsRequired !in previousClaimed }
            .sumOf { it.bonusChips }
    }

    fun canWatchMoreAds(): Boolean = getAdsWatchedToday() < AD_LADDER_CONFIG.dailyCap
}
