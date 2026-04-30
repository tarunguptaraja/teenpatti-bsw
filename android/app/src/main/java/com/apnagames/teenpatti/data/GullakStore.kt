package com.apnagames.teenpatti.data

import android.content.Context
import kotlin.math.min

private const val PREFS_NAME = "gullak_store"
private const val KEY_STORED_GOLD = "stored_gold"
private const val KEY_STORED_SILVER = "stored_silver"
private const val KEY_STORED_BRONZE = "stored_bronze"
private const val KEY_LAST_ACCUMULATE_TIME = "last_accumulate_time"

/** 1 Cr = 1,00,00,000 chips */
private const val ONE_CR = 10_000_000L

enum class GullakTier(val id: String) {
    GOLD("gold"),
    SILVER("silver"),
    BRONZE("bronze")
}

data class GullakTierConfig(
    val tier: GullakTier,
    val displayName: String,
    val maxStoredChips: Long,
    val breakPriceRupees: Int,
    val accumulationPerMinute: Long
)

val GULLAK_TIER_CONFIGS = listOf(
    GullakTierConfig(GullakTier.GOLD, "GOLD GULLAK", 2 * ONE_CR, 199, 15_000L),
    GullakTierConfig(GullakTier.SILVER, "SILVER GULLAK", ONE_CR, 99, 10_000L),
    GullakTierConfig(GullakTier.BRONZE, "BRONZE GULLAK", ONE_CR / 2, 39, 5_000L)
)

object GullakStore {
    @Volatile
    private var initialized = false
    private var appContext: Context? = null

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun now() = System.currentTimeMillis()

    private fun getStored(tier: GullakTier): Long {
        val key = when (tier) {
            GullakTier.GOLD -> KEY_STORED_GOLD
            GullakTier.SILVER -> KEY_STORED_SILVER
            GullakTier.BRONZE -> KEY_STORED_BRONZE
        }
        return prefs()?.getLong(key, 0L) ?: 0L
    }

    private fun setStored(tier: GullakTier, value: Long) {
        val key = when (tier) {
            GullakTier.GOLD -> KEY_STORED_GOLD
            GullakTier.SILVER -> KEY_STORED_SILVER
            GullakTier.BRONZE -> KEY_STORED_BRONZE
        }
        prefs()?.edit()?.putLong(key, value)?.apply()
    }

    /** Accumulate all tiers once based on elapsed time; returns stored chips per config. */
    fun getStoredChipsForAllTiers(): List<Long> {
        val prefs = prefs() ?: return GULLAK_TIER_CONFIGS.map { getStored(it.tier) }
        val last = prefs.getLong(KEY_LAST_ACCUMULATE_TIME, now())
        val elapsedMinutes = ((now() - last) / 60_000).coerceAtLeast(0L)
        prefs.edit().putLong(KEY_LAST_ACCUMULATE_TIME, now()).apply()
        return GULLAK_TIER_CONFIGS.map { config ->
            val current = getStored(config.tier)
            val add = min(elapsedMinutes * config.accumulationPerMinute, config.maxStoredChips - current)
            val newVal = (current + add).coerceIn(0L, config.maxStoredChips)
            setStored(config.tier, newVal)
            newVal
        }
    }

    fun getStoredChips(config: GullakTierConfig): Long {
        getStoredChipsForAllTiers()
        return getStored(config.tier)
    }

    /** On break: return stored amount and reset that tier to 0. */
    fun breakAndClaim(tier: GullakTier): Long {
        val current = getStored(tier)
        setStored(tier, 0L)
        return current
    }

    /** Countdown for "Limited Time Offer" – e.g. 2 days from first open. For now fixed 2d 01h for display. */
    fun getOfferCountdown(): Pair<Int, Int> = Pair(2, 1)
}
