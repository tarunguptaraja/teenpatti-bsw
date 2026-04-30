package com.apnagames.teenpatti.presentation.social

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.SocialApi
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SocialViewModel : ViewModel() {

    private val TAG = "SocialViewModel"

    private val _uiState = MutableStateFlow(SocialUiState())
    val uiState: StateFlow<SocialUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun selectTab(tab: SocialTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            SocialTab.FRIENDS     -> loadFriends()
            SocialTab.RECENT      -> loadRecent()
            SocialTab.LEADERBOARD -> loadLeaderboard()
        }
    }

    // ── Load calls ────────────────────────────────────────────────────────────

    fun loadAll() {
        loadFriends()
        loadRecent()
        loadLeaderboard()
    }

    fun loadFriends() {
        if (!AuthManager.isAuthenticated) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val result = withContext(Dispatchers.IO) { SocialApi.fetchFriends() }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        friends = result.friends,
                        pendingInbound = result.pendingInbound,
                        error = null
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "loadFriends failed: ${e.message}")
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadRecent() {
        if (!AuthManager.isAuthenticated) return
        viewModelScope.launch {
            try {
                val players = withContext(Dispatchers.IO) { SocialApi.fetchRecentPlayers() }
                _uiState.update { it.copy(recentPlayers = players) }
            } catch (e: Exception) {
                Log.w(TAG, "loadRecent failed: ${e.message}")
            }
        }
    }

    fun loadLeaderboard() {
        if (!AuthManager.isAuthenticated) return
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { SocialApi.fetchFriendLeaderboard() }
                _uiState.update {
                    it.copy(
                        leaderboardEntries = result.entries,
                        yourLeaderboardRank = result.yourRank,
                        yourLeaderboardChips = result.yourChips
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "loadLeaderboard failed: ${e.message}")
            }
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    fun sendFriendRequest(targetUserId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { SocialApi.sendFriendRequest(targetUserId) }
                _uiState.update { it.copy(actionMessage = "Friend request sent!") }
                // Refresh recent list so button shows updated state.
                loadRecent()
            } catch (e: Exception) {
                Log.w(TAG, "sendFriendRequest failed: ${e.message}")
                _uiState.update { it.copy(actionMessage = "Could not send request. Try again.") }
            }
        }
    }

    fun acceptFriendRequest(requesterUserId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { SocialApi.acceptFriendRequest(requesterUserId) }
                _uiState.update { it.copy(actionMessage = "Friend added!") }
                loadFriends()
                loadLeaderboard()
            } catch (e: Exception) {
                Log.w(TAG, "acceptFriendRequest failed: ${e.message}")
                _uiState.update { it.copy(actionMessage = "Could not accept. Try again.") }
            }
        }
    }

    fun declineFriendRequest(requesterUserId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { SocialApi.declineFriendRequest(requesterUserId) }
                // Remove from local pending list immediately for instant UI update.
                _uiState.update { state ->
                    state.copy(
                        pendingInbound = state.pendingInbound.filter { it.userId != requesterUserId }
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "declineFriendRequest failed: ${e.message}")
            }
        }
    }

    fun removeFriend(userId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { SocialApi.removeFriend(userId) }
                // Remove from local friends list immediately.
                _uiState.update { state ->
                    state.copy(friends = state.friends.filter { it.userId != userId })
                }
                loadLeaderboard()
            } catch (e: Exception) {
                Log.w(TAG, "removeFriend failed: ${e.message}")
            }
        }
    }

    fun clearActionMessage() {
        _uiState.update { it.copy(actionMessage = null) }
    }
}
