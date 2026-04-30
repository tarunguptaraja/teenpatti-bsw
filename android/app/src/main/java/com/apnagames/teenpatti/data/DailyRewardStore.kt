package com.apnagames.teenpatti.data

import android.content.Context

private const val PREFS_NAME = "daily_reward_store"
private const val KEY_LAST_CLAIM_EPOCH_DAY = "last_claim_epoch_day"
private const val KEY_CURRENT_STREAK_DAY = "current_streak_day"
private const val KEY_MULTIPLIER_USED_EPOCH_DAY = "multiplier_used_epoch_day"
private const val MILLIS_PER_DAY = 86400_000L
private const val STREAK_LENGTH = 7

object DailyRewardStore {
    @Volatile
    private var initialized = false
    private var appContext: Context? = null

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Current calendar day in UTC epoch days (for streak comparison). */
    private fun todayEpochDay(): Long = System.currentTimeMillis() / MILLIS_PER_DAY

    /** Last day (epoch day) when user claimed a reward. */
    fun getLastClaimEpochDay(): Long =
        prefs()?.getLong(KEY_LAST_CLAIM_EPOCH_DAY, -1L) ?: -1L

    /** Streak day we're on (1–7) as of last claim. */
    fun getCurrentStreakDay(): Int =
        (prefs()?.getInt(KEY_CURRENT_STREAK_DAY, 0) ?: 0).coerceIn(0, STREAK_LENGTH)

    /**
     * Computes the effective streak state for today.
     * - If today already claimed: returns (lastClaimDay, streakDay, alreadyClaimedToday = true).
     * - If yesterday (or earlier) was last claim: may reset streak if gap > 1 day.
     * - Returns (todayEpochDay, nextStreakDay, false) when today is claimable.
     */
    fun getStreakState(): StreakState {
        val today = todayEpochDay()
        val lastClaim = getLastClaimEpochDay()
        val storedStreak = getCurrentStreakDay()

        if (lastClaim < 0) {
            // Never claimed: today is Day 1 claimable.
            return StreakState(
                lastClaimEpochDay = -1L,
                currentStreakDay = 1,
                alreadyClaimedToday = false,
                canClaimToday = true
            )
        }
        if (lastClaim == today) {
            return StreakState(
                lastClaimEpochDay = lastClaim,
                currentStreakDay = storedStreak,
                alreadyClaimedToday = true,
                canClaimToday = false
            )
        }
        val daysSinceLastClaim = today - lastClaim
        if (daysSinceLastClaim > 1) {
            // Missed a day: reset to Day 1 for today.
            return StreakState(
                lastClaimEpochDay = lastClaim,
                currentStreakDay = 1,
                alreadyClaimedToday = false,
                canClaimToday = true
            )
        }
        // Yesterday claimed: continue streak (1..7).
        val nextStreakDay = (storedStreak + 1).coerceIn(1, STREAK_LENGTH)
        return StreakState(
            lastClaimEpochDay = lastClaim,
            currentStreakDay = nextStreakDay,
            alreadyClaimedToday = false,
            canClaimToday = true
        )
    }

    fun claimToday(): Boolean {
        val state = getStreakState()
        if (!state.canClaimToday) return false
        val today = todayEpochDay()
        val nextStreak = state.currentStreakDay
        prefs()?.edit()?.apply {
            putLong(KEY_LAST_CLAIM_EPOCH_DAY, today)
            putInt(KEY_CURRENT_STREAK_DAY, nextStreak)
            apply()
        }
        return true
    }

    /** True if user already used the 2X video multiplier today (same epoch day). */
    fun isMultiplierUsedToday(): Boolean {
        val used = prefs()?.getLong(KEY_MULTIPLIER_USED_EPOCH_DAY, -1L) ?: -1L
        return used == todayEpochDay()
    }

    /** Call after granting 2X reward so multiplier is not offered again until next day. */
    fun setMultiplierUsedToday() {
        prefs()?.edit()?.apply {
            putLong(KEY_MULTIPLIER_USED_EPOCH_DAY, todayEpochDay())
            apply()
        }
    }
}

data class StreakState(
    val lastClaimEpochDay: Long,
    val currentStreakDay: Int,
    val alreadyClaimedToday: Boolean,
    val canClaimToday: Boolean
)

/** Day 1–7 reward definition. */
data class DayReward(
    val day: Int,
    val amount: Long,
    val isChest: Boolean = false
)

val DAILY_REWARD_CONFIG: List<DayReward> = listOf(
    DayReward(1, 30_000L),
    DayReward(2, 90_000L),
    DayReward(3, 150_000L),
    DayReward(4, 250_000L),
    DayReward(5, 400_000L),
    DayReward(6, 600_000L),
    DayReward(7, 1_000_000L, isChest = true)
)
