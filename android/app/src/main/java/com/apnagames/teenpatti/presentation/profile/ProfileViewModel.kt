package com.apnagames.teenpatti.presentation.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.AppPreferences
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.BackendHealthChecker
import com.apnagames.teenpatti.data.EngineProvider
import com.apnagames.teenpatti.data.FcmPushManager
import com.apnagames.teenpatti.data.HttpClientProvider
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.data.ProfileApi
import com.apnagames.teenpatti.data.ReferralApi
import com.apnagames.teenpatti.data.TableVisualConfig
import com.apnagames.teenpatti.data.auth.AuthManager
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import com.apnagames.teenpatti.data.computePlayerTagLocally
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class ProfileViewModel : ViewModel() {
    companion object {
        private const val TAG = "ProfileViewModel"
    }

    private fun effectiveUserId(): String {
        return AuthManager.currentUserId?.takeIf { it.isNotBlank() } ?: PlayerIdentity.userId
    }

    // ── Initial state ─────────────────────────────────────────────────────────

    private val bgIdx = TableVisualConfig.selectedBgIndex()
    private val tableIdx = TableVisualConfig.selectedTableIndex()
    private val initPlayerId = PlayerIdentity.userId
    private val initAvatarProfileId = PlayerIdentity.selectedAvatarProfileIdForUserId(initPlayerId)
    private val initAvatarProfile =
        PlayerIdentity.allProfiles.firstOrNull { it.id == initAvatarProfileId }

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            userId = initPlayerId,
            playerTag = AuthManager.playerTag ?: computePlayerTagLocally(initPlayerId),
            selectedPlayerId = initAvatarProfileId,
            selectedPlayerLabel = initAvatarProfile?.label ?: PlayerIdentity.selectedLabel,
            profiles = PlayerIdentity.allProfiles,
            selectedBgIndex = bgIdx,
            selectedTableIndex = tableIdx,
            selectedBgResId = TableVisualConfig.bgResId(bgIdx),
            selectedTableResId = TableVisualConfig.tableResId(tableIdx),
            selectedAvatarResId = PlayerIdentity.avatarResIdForUserId(initPlayerId),
            serverUrl = BackendConfig.httpUrl(),
            displayName = AppPreferences.displayName(),
            soundEnabled = AppPreferences.soundEnabled(),
            hapticEnabled = AppPreferences.hapticEnabled(),
            notificationsEnabled = AppPreferences.notificationsEnabled(),
            language = AppPreferences.language(),
            appVersion = "1.0"
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState

    init {
        loadServerProfile()
        refreshReferral()
    }

    // ── Action handler ────────────────────────────────────────────────────────

    fun onAction(action: ProfileUiAction) {
        when (action) {

            // ── Identity ──────────────────────────────────────────────────────
            is ProfileUiAction.SelectPlayer -> {
                val selectedProfile =
                    PlayerIdentity.allProfiles.firstOrNull { it.id == action.playerId } ?: return
                // Avatar choice is now a per-user preference (does not change authenticated user ID).
                PlayerIdentity.setAvatarForUserId(
                    rawUserId = PlayerIdentity.userId,
                    avatarIndex = PlayerIdentity.avatarIndexForUserId(selectedProfile.id)
                )
                if (!AuthManager.isAuthenticated) {
                    // Legacy offline mode keeps profile selection semantics.
                    PlayerIdentity.select(action.playerId)
                    EngineProvider.clearCachedEngines()
                }
                _uiState.update {
                    it.copy(
                        selectedPlayerId = selectedProfile.id,
                        selectedPlayerLabel = selectedProfile.label,
                        selectedAvatarResId = PlayerIdentity.avatarResIdForUserId(PlayerIdentity.userId)
                    )
                }
                syncIdentityToServerBestEffort(
                    userId = effectiveUserId(),
                    displayName = _uiState.value.displayName.ifBlank { selectedProfile.label },
                    avatarIndex = PlayerIdentity.avatarIndexForUserId(PlayerIdentity.userId),
                    previousDisplayName = null
                )
            }

            is ProfileUiAction.SetDisplayName -> {
                val previousName = _uiState.value.displayName
                AppPreferences.setDisplayName(action.name)
                _uiState.update { it.copy(displayName = action.name.trim()) }
                syncIdentityToServerBestEffort(
                    userId = effectiveUserId(),
                    displayName = action.name.trim().ifBlank { _uiState.value.selectedPlayerLabel },
                    avatarIndex = PlayerIdentity.avatarIndexForUserId(PlayerIdentity.userId),
                    previousDisplayName = previousName
                )
            }

            // ── Appearance ────────────────────────────────────────────────────
            is ProfileUiAction.SetBackgroundTheme -> {
                TableVisualConfig.setSelectedBgIndex(action.index)
                _uiState.update {
                    it.copy(
                        selectedBgIndex = action.index,
                        selectedBgResId = TableVisualConfig.bgResId(action.index)
                    )
                }
            }

            is ProfileUiAction.SetTableTheme -> {
                TableVisualConfig.setSelectedTableIndex(action.index)
                _uiState.update {
                    it.copy(
                        selectedTableIndex = action.index,
                        selectedTableResId = TableVisualConfig.tableResId(action.index)
                    )
                }
            }

            // ── Backend ───────────────────────────────────────────────────────
            is ProfileUiAction.SetServerUrl -> {
                val normalized = BackendConfig.updateHttpUrl(action.url)
                EngineProvider.clearCachedEngines()
                _uiState.update {
                    it.copy(
                        serverUrl = normalized,
                        connectionCheckOk = null,
                        connectionCheckMessage = null
                    )
                }
            }

            ProfileUiAction.TestServerConnection -> {
                val url = _uiState.value.serverUrl.ifBlank { BackendConfig.httpUrl() }
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = true,
                            connectionCheckOk = null,
                            connectionCheckMessage = "Checking…"
                        )
                    }
                    val result = BackendHealthChecker.check(url)
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionCheckOk = result.isSuccess,
                            connectionCheckMessage = result.getOrElse { e ->
                                e.message ?: "Connection failed"
                            })
                    }
                }
            }

            // ── Preferences ───────────────────────────────────────────────────
            is ProfileUiAction.SetSound -> {
                AppPreferences.setSoundEnabled(action.enabled)
                _uiState.update { it.copy(soundEnabled = action.enabled) }
            }

            is ProfileUiAction.SetHaptic -> {
                AppPreferences.setHapticEnabled(action.enabled)
                _uiState.update { it.copy(hapticEnabled = action.enabled) }
            }

            is ProfileUiAction.SetNotifications -> {
                AppPreferences.setNotificationsEnabled(action.enabled)
                FcmPushManager.setNotificationsEnabled(action.enabled)
                if (action.enabled) {
                    InAppMessageEventTracker.onNotificationsEnabled()
                }
                _uiState.update { it.copy(notificationsEnabled = action.enabled) }
            }

            is ProfileUiAction.SetLanguage -> {
                AppPreferences.setLanguage(action.code)
                _uiState.update { it.copy(language = action.code) }
            }

            ProfileUiAction.RefreshReferral -> refreshReferral()
            ProfileUiAction.ConsumeToast -> _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun syncIdentityToServerBestEffort(
        userId: String, displayName: String, avatarIndex: Int, previousDisplayName: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!AuthManager.isAuthenticated) {
                upsertRuntimeProfileBestEffort(userId, displayName, avatarIndex)
                return@launch
            }
            runCatching {
                ProfileApi.patchMyProfile(
                    displayName = displayName.ifBlank { null }, avatarId = avatarIndex.toString()
                )
                upsertRuntimeProfileBestEffort(userId, displayName, avatarIndex)
            }.onFailure { err ->
                val msg = err.message.orEmpty()
                val isRateLimited = msg.contains("HTTP 429", ignoreCase = true) ||
                    msg.contains("RATE_LIMITED", ignoreCase = true)
                if (isRateLimited) {
                    val toastMsg = extractRateLimitMessage(msg)
                    _uiState.update { it.copy(toastMessage = toastMsg) }
                    val fallbackName = previousDisplayName.orEmpty()
                    AppPreferences.setDisplayName(fallbackName)
                    _uiState.update { st -> st.copy(displayName = fallbackName) }
                    runCatching { ProfileApi.fetchMyProfile() }.onSuccess { p ->
                        AppPreferences.setDisplayName(p.displayName)
                        _uiState.update { st -> st.copy(displayName = p.displayName.ifBlank { st.displayName }) }
                    }
                    return@onFailure
                }
                Log.w(TAG, "syncIdentityToServerBestEffort failed: ${err.message}")
            }
        }
    }

    private fun extractRateLimitMessage(message: String): String {
        val regex = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"")
        val parsed = regex.find(message)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        return parsed.ifBlank { message }
    }

    private fun upsertRuntimeProfileBestEffort(userId: String, displayName: String, avatarIndex: Int) {
        runCatching {
            val req = JSONObject().apply {
                put("user_id", userId)
                put("display_name", displayName)
                put("avatar_url", "avatar_index:$avatarIndex")
                put("country", "IN")
                put("currency_code", "INR")
            }
            val request = Request.Builder()
                .url("${BackendConfig.httpUrl()}/v1/users")
                .post(req.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            HttpClientProvider.client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "runtime profile upsert failed HTTP ${resp.code}")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "runtime profile upsert failed: ${err.message}")
        }
    }

    private fun loadServerProfile() {
        if (!AuthManager.isAuthenticated) return
        viewModelScope.launch(Dispatchers.IO) {
            // Load persisted profile (display name, avatar, bio, country, player tag).
            runCatching { ProfileApi.fetchMyProfile() }.onSuccess { p ->
                    val tag = p.playerTag.ifBlank { _uiState.value.playerTag }
                    _uiState.update { it.copy(playerTag = tag, bio = p.bio, country = p.country) }
                }.onFailure { err -> Log.d(TAG, "fetchMyProfile failed: ${err.message}") }

            // Load persona state (tier + reward multiplier).
            runCatching {
                val token = AuthTokenStore.jwt ?: return@runCatching null
                val request =
                    Request.Builder().url("${BackendConfig.httpUrl()}/v1/persona/state").get()
                        .addHeader("Authorization", "Bearer $token").build()
                HttpClientProvider.client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val personaType =
                        root.optJSONObject("current")?.optString("persona_type", "") ?: ""
                    val multiplier =
                        root.optJSONObject("current_config")?.optDouble("reward_multiplier", 1.0)
                            ?: 1.0
                    personaType to multiplier
                }
            }.onSuccess { pair ->
                if (pair != null) {
                    _uiState.update {
                        it.copy(personaType = pair.first, personaRewardMultiplier = pair.second)
                    }
                }
            }.onFailure { err -> Log.d(TAG, "fetchPersonaState failed: ${err.message}") }
        }
    }

    private fun refreshReferral() {
        viewModelScope.launch {
            if (!AuthManager.isAuthenticated) {
                _uiState.update {
                    it.copy(
                        referralLoading = false,
                        referralError = "Connect to server to enable referral rewards.",
                        referralTimeline = emptyList()
                    )
                }
                return@launch
            }

            _uiState.update { state ->
                state.copy(
                    referralLoading = state.referralCode.isBlank() && state.referralError == null,
                    referralError = null
                )
            }
            runCatching {
                withContext(Dispatchers.IO) { ReferralApi.fetchStatus() }
            }.onSuccess { status ->
                _uiState.update {
                    it.copy(
                        referralLoading = false,
                        referralError = null,
                        referralEnabled = status.isEnabled,
                        referralCode = status.myReferralCode,
                        referralRewardPerFriendChips = status.rewardPerFriendChips,
                        referralStageSize = status.stageSize,
                        referralTotalReferrals = status.totalReferrals,
                        referralCurrentStage = status.currentStage,
                        referralCurrentStageProgress = status.currentStageProgress,
                        referralCurrentStageStart = status.currentStageStart,
                        referralCurrentStageEnd = status.currentStageEnd,
                        referralTimeline = status.timeline.map { slot ->
                            ReferralTimelineUi(
                                slotNumber = slot.slotNumber,
                                filled = slot.filled,
                                friendTag = slot.friendTag,
                                rewardChips = slot.rewardChips
                            )
                        })
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        referralLoading = false,
                        referralError = err.message ?: "Failed to load referral status"
                    )
                }
            }
        }
    }
}
