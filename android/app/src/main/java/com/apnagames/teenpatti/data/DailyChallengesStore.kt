package com.apnagames.teenpatti.data

import android.content.Context
import kotlin.math.min

private const val PREFS_NAME = "daily_challenges_store"
private const val KEY_EPOCH_DAY = "challenges_epoch_day"
private const val KEY_PROGRESS_PREFIX = "progress_"
private const val KEY_CLAIMED_PREFIX = "claimed_"
private const val MILLIS_PER_DAY = 86400_000L

enum class DailyTaskType(val id: String) {
    LOGIN("login"),
    WIN_GAMES("win_games"),
    WATCH_ADS("watch_ads")
}

data class DailyTaskConfig(
    val id: String,
    val type: DailyTaskType,
    val title: String,
    val target: Int,
    val rewardChips: Long
)

val DAILY_CHALLENGES_CONFIG = listOf(
    DailyTaskConfig("login_today", DailyTaskType.LOGIN, "Login Today", 1, 1_000L),
    DailyTaskConfig("win_1_game", DailyTaskType.WIN_GAMES, "Win 1 Game", 1, 2_000L),
    DailyTaskConfig("watch_1_ad", DailyTaskType.WATCH_ADS, "Watch an Ad", 1, 1_500L)
)

object DailyChallengesStore {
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
            val edit = prefs.edit().putLong(KEY_EPOCH_DAY, today)
            DAILY_CHALLENGES_CONFIG.forEach { task ->
                edit.remove(KEY_PROGRESS_PREFIX + task.id)
                edit.remove(KEY_CLAIMED_PREFIX + task.id)
            }
            edit.apply()
        }
    }

    fun getProgress(taskId: String): Int {
        ensureDayReset()
        return prefs()?.getInt(KEY_PROGRESS_PREFIX + taskId, 0) ?: 0
    }

    fun setProgress(taskId: String, value: Int) {
        ensureDayReset()
        prefs()?.edit()?.putInt(KEY_PROGRESS_PREFIX + taskId, value.coerceAtLeast(0))?.apply()
    }

    fun isClaimed(taskId: String): Boolean {
        ensureDayReset()
        return prefs()?.getBoolean(KEY_CLAIMED_PREFIX + taskId, false) ?: false
    }

    fun setClaimed(taskId: String) {
        prefs()?.edit()?.putBoolean(KEY_CLAIMED_PREFIX + taskId, true)?.apply()
    }

    /** Call when user logs in / opens app today. */
    fun recordLoginToday() {
        ensureDayReset()
        val task = DAILY_CHALLENGES_CONFIG.find { it.type == DailyTaskType.LOGIN } ?: return
        setProgress(task.id, min(1, getProgress(task.id) + 1))
    }

    /** Call when user wins a game. */
    fun recordWin() {
        ensureDayReset()
        val task = DAILY_CHALLENGES_CONFIG.find { it.type == DailyTaskType.WIN_GAMES } ?: return
        val current = getProgress(task.id)
        setProgress(task.id, min(task.target, current + 1))
    }

    /** Call when user completes a rewarded ad. */
    fun recordAdWatched() {
        ensureDayReset()
        val task = DAILY_CHALLENGES_CONFIG.find { it.type == DailyTaskType.WATCH_ADS } ?: return
        val current = getProgress(task.id)
        setProgress(task.id, min(task.target, current + 1))
    }

    fun getCompletedCount(): Int {
        ensureDayReset()
        return DAILY_CHALLENGES_CONFIG.count { config ->
            getProgress(config.id) >= config.target
        }
    }

    fun getTotalTasks(): Int = DAILY_CHALLENGES_CONFIG.size

    fun isAllCompleted(): Boolean = getCompletedCount() >= getTotalTasks()
}
