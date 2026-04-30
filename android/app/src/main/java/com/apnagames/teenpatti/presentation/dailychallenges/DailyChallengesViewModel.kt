package com.apnagames.teenpatti.presentation.dailychallenges

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.DAILY_CHALLENGES_CONFIG
import com.apnagames.teenpatti.data.DailyChallengesStore
import com.apnagames.teenpatti.data.DailyTaskType
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.data.MissionsApi
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DailyChallengesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DailyChallengesUiState())
    val uiState: StateFlow<DailyChallengesUiState> = _uiState.asStateFlow()

    var onAnalytics: ((String) -> Unit)? = null

    init {
        loadState()
    }

    // ── Public API ─────────────────────────────────────────────────────────────

    fun loadState() {
        viewModelScope.launch {
            onAnalytics?.invoke("daily_challenges_open")
            if (AuthManager.isAuthenticated) {
                try {
                    val result = withContext(Dispatchers.IO) { MissionsApi.fetchDailyMissions() }
                    applyServerResult(result)
                    return@launch
                } catch (_: Exception) {
                    // Server unreachable — fall through to local store
                }
            }
            // Offline / unauthenticated fallback
            DailyChallengesStore.recordLoginToday()
            refreshFromStore()
        }
    }

    fun claimReward(taskId: String) {
        viewModelScope.launch {
            if (AuthManager.isAuthenticated) {
                try {
                    val result = withContext(Dispatchers.IO) { MissionsApi.claimChallenge(taskId) }
                    if (result != null) {
                        GameRepository.addChipsForYou(result.rewardChips)
                        onAnalytics?.invoke("task_reward_collected")
                        // Server grants the chest in the same response when all tasks are done.
                        if (result.allCompleted && result.chestRewardChips > 0) {
                            GameRepository.addChipsForYou(result.chestRewardChips)
                            onAnalytics?.invoke("daily_challenges_all_completed")
                        }
                        // Refresh UI from server so claimed state is accurate.
                        val refreshed = withContext(Dispatchers.IO) { MissionsApi.fetchDailyMissions() }
                        applyServerResult(refreshed)
                        return@launch
                    }
                } catch (_: Exception) {
                    // Fall through to local fallback
                }
            }
            // Offline fallback: claim locally
            val config = DAILY_CHALLENGES_CONFIG.find { it.id == taskId } ?: return@launch
            if (DailyChallengesStore.isClaimed(taskId)) return@launch
            if (DailyChallengesStore.getProgress(taskId) < config.target) return@launch
            DailyChallengesStore.setClaimed(taskId)
            GameRepository.addChipsForYou(config.rewardChips)
            onAnalytics?.invoke("task_reward_collected")
            val wasAllCompleted = DailyChallengesStore.isAllCompleted()
            refreshFromStore()
            if (!wasAllCompleted && DailyChallengesStore.isAllCompleted()) {
                onAnalytics?.invoke("daily_challenges_all_completed")
            }
        }
    }

    /**
     * Called from outside (e.g. after a game round or ad view) to refresh progress.
     * Pulls fresh data from the server when authenticated; otherwise reads local store.
     */
    fun notifyProgressUpdated() {
        viewModelScope.launch {
            onAnalytics?.invoke("task_progress_updated")
            if (AuthManager.isAuthenticated) {
                try {
                    val result = withContext(Dispatchers.IO) { MissionsApi.fetchDailyMissions() }
                    applyServerResult(result)
                    _uiState.value.tasks.forEach { task ->
                        if (task.progress >= task.target && !task.claimed) {
                            onAnalytics?.invoke("task_completed")
                        }
                    }
                    return@launch
                } catch (_: Exception) {
                    // Fall through to local store
                }
            }
            refreshFromStore()
            _uiState.value.tasks.forEach { task ->
                if (task.progress >= task.target && !task.claimed) {
                    onAnalytics?.invoke("task_completed")
                }
            }
        }
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    /** Applies a server response to the UI state. */
    private fun applyServerResult(result: MissionsApi.DailyMissionsResult) {
        val allCompleted = result.completedCount >= result.totalTasks && result.totalTasks > 0
        _uiState.update {
            it.copy(
                tasks             = result.tasks,
                completedCount    = result.completedCount,
                totalTasks        = result.totalTasks,
                allCompleted      = allCompleted,
                megaChestUnlocked = allCompleted && !result.chestClaimed,
                chestRewardChips  = result.chestRewardChips,
                chestClaimed      = result.chestClaimed,
                tierLabel         = result.tierLabel,
                accountDay        = result.accountDay
            )
        }
    }

    /** Reads progress from the local DailyChallengesStore (offline / unauthenticated path). */
    private fun refreshFromStore() {
        val total          = DailyChallengesStore.getTotalTasks()
        val completedCount = DailyChallengesStore.getCompletedCount()
        val allCompleted   = DailyChallengesStore.isAllCompleted()
        val tasks = DAILY_CHALLENGES_CONFIG.map { config ->
            val progress = DailyChallengesStore.getProgress(config.id)
            val claimed  = DailyChallengesStore.isClaimed(config.id)
            val ctaType  = when (config.type) {
                DailyTaskType.LOGIN      -> if (progress >= config.target && !claimed) TaskCtaType.COLLECT else TaskCtaType.PLAY
                DailyTaskType.WIN_GAMES  -> if (progress >= config.target && !claimed) TaskCtaType.COLLECT else TaskCtaType.PLAY
                DailyTaskType.WATCH_ADS  -> if (progress >= config.target && !claimed) TaskCtaType.COLLECT else TaskCtaType.WATCH
            }
            DailyTaskState(
                id          = config.id,
                title       = config.title,
                progress    = progress,
                target      = config.target,
                rewardChips = config.rewardChips,
                claimed     = claimed,
                ctaType     = ctaType
            )
        }
        _uiState.update {
            it.copy(
                completedCount    = completedCount,
                totalTasks        = total,
                tasks             = tasks,
                allCompleted      = allCompleted,
                megaChestUnlocked = allCompleted
            )
        }
    }
}
