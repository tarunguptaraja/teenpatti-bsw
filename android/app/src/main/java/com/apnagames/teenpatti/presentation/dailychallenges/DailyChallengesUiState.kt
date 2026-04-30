package com.apnagames.teenpatti.presentation.dailychallenges

/** Primary CTA for a task: Play game, Watch ad, or Collect reward. */
enum class TaskCtaType { PLAY, WATCH, COLLECT }

data class DailyTaskState(
    val id: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val rewardChips: Long,
    val claimed: Boolean,
    val ctaType: TaskCtaType
) {
    val canCollect: Boolean get() = progress >= target && !claimed
    val progressFraction: Float get() = if (target > 0) (progress.toFloat() / target).coerceIn(0f, 1f) else 0f
}

data class DailyChallengesUiState(
    val completedCount: Int = 0,
    val totalTasks: Int = 3,
    val tasks: List<DailyTaskState> = emptyList(),
    val allCompleted: Boolean = false,
    val megaChestUnlocked: Boolean = false,
    // Server-provided fields (fallback defaults for offline mode)
    val chestRewardChips: Long = 5_000L,
    val chestClaimed: Boolean = false,
    val tierLabel: String = "",
    val accountDay: Int = 1
) {
    val dailyProgressFraction: Float
        get() = if (totalTasks > 0) (completedCount.toFloat() / totalTasks).coerceIn(0f, 1f) else 0f
}
