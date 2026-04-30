package com.apnagames.teenpatti.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.BackendHealthChecker
import com.apnagames.teenpatti.data.EngineProvider
import com.apnagames.teenpatti.data.GameRepository
import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.data.PvpSessionStore
import com.apnagames.teenpatti.data.TableTierApi
import com.apnagames.teenpatti.data.TableVisualConfig
import com.apnagames.teenpatti.domain.model.GameVariation
import com.apnagames.teenpatti.domain.model.TableTierId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel : ViewModel() {

    /** Fixed player roster — order determines avatar layout. */
    private val playerNames = listOf("You", "Ravi", "Ayesha", "Vikram", "Sana")
    private val humanName = "You"

    private val _uiState = MutableStateFlow(
        HomeUiState(
            serverUrl           = BackendConfig.httpUrl(),
            mvpProfiles         = PlayerIdentity.allProfiles,
            selectedPlayerId    = PlayerIdentity.userId,
            selectedPlayerLabel = PlayerIdentity.selectedLabel,
            selectedBgIndex     = TableVisualConfig.selectedBgIndex(),
            selectedTableIndex  = TableVisualConfig.selectedTableIndex()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        val pendingResult = PvpSessionStore.consumePendingLastMatchResult(
            baseHttpUrl = BackendConfig.httpUrl(),
            userId = PlayerIdentity.userId
        )
        if (pendingResult != null) {
            _uiState.update {
                it.copy(
                    lastMatchResultTitle   = pendingResult.title,
                    lastMatchResultMessage = pendingResult.message
                )
            }
        }

        // Reactively update the player chip list whenever GameRepository emits new data.
        GameRepository.chipsFlow
            .onEach { chipsMap ->
                _uiState.update {
                    it.copy(
                        players   = buildPlayerList(chipsMap),
                        serverUrl = if (it.serverUrl.isBlank()) BackendConfig.httpUrl() else it.serverUrl
                    )
                }
            }
            .launchIn(viewModelScope)

        // Fetch server-controlled bet-room tiers in the background on startup.
        viewModelScope.launch { fetchServerTiers() }
    }

    fun onAction(action: HomeUiAction) {
        when (action) {
            HomeUiAction.PlayOfflineClicked -> {}

            is HomeUiAction.SetDifficulty -> {
                _uiState.update { it.copy(selectedDifficulty = action.difficulty) }
            }

            is HomeUiAction.SetServerUrl -> {
                val normalized = BackendConfig.updateHttpUrl(action.url)
                EngineProvider.clearCachedEngines()
                _uiState.update {
                    it.copy(
                        serverUrl              = normalized,
                        connectionCheckOk      = null,
                        connectionCheckMessage = null
                    )
                }
            }

            HomeUiAction.TestServerConnection -> {
                val url = _uiState.value.serverUrl.ifBlank { BackendConfig.httpUrl() }
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(
                            isTestingConnection    = true,
                            connectionCheckOk      = null,
                            connectionCheckMessage = "Checking..."
                        )
                    }
                    val result = BackendHealthChecker.check(url)
                    _uiState.update {
                        it.copy(
                            isTestingConnection    = false,
                            connectionCheckOk      = result.isSuccess,
                            connectionCheckMessage = result.getOrElse { e ->
                                e.message ?: "Connection failed"
                            }
                        )
                    }
                    // Re-fetch tiers whenever the server is reachable.
                    if (result.isSuccess) fetchServerTiers()
                }
            }

            is HomeUiAction.ResetPlayerChips -> {
                // GameRepository.resetChips() updates chipsFlow, which triggers the onEach above.
                GameRepository.resetChips(action.playerName)
            }

            is HomeUiAction.SelectPlayer -> {
                PlayerIdentity.select(action.playerId)
                // Discard any cached engine for the previous identity.
                EngineProvider.clearCachedEngines()
                val pendingResult = PvpSessionStore.consumePendingLastMatchResult(
                    baseHttpUrl = BackendConfig.httpUrl(),
                    userId      = PlayerIdentity.userId
                )
                _uiState.update {
                    it.copy(
                        selectedPlayerId       = PlayerIdentity.userId,
                        selectedPlayerLabel    = PlayerIdentity.selectedLabel,
                        lastMatchResultTitle   = pendingResult?.title,
                        lastMatchResultMessage = pendingResult?.message
                    )
                }
            }

            is HomeUiAction.SetBackgroundTheme -> {
                TableVisualConfig.setSelectedBgIndex(action.index)
                _uiState.update { it.copy(selectedBgIndex = TableVisualConfig.selectedBgIndex()) }
            }

            is HomeUiAction.SetTableTheme -> {
                TableVisualConfig.setSelectedTableIndex(action.index)
                _uiState.update { it.copy(selectedTableIndex = TableVisualConfig.selectedTableIndex()) }
            }

            HomeUiAction.DismissLastMatchResultDialog -> {
                _uiState.update {
                    it.copy(lastMatchResultTitle = null, lastMatchResultMessage = null)
                }
            }

            HomeUiAction.RefreshTiers -> {
                viewModelScope.launch { fetchServerTiers() }
            }
        }
    }

    fun selectVariation(variation: GameVariation) {
        _uiState.update { it.copy(selectedVariation = variation) }
    }

    // ── Tier fetch ────────────────────────────────────────────────────────────

    /**
     * Fetches bet-room tiers from [TableTierApi] and updates [uiState].
     * On failure [HomeUiState.tiers] is left untouched so the UI keeps showing
     * the hardcoded fallback tiers defined in HomeScreen.
     */
    private suspend fun fetchServerTiers() {
        _uiState.update { it.copy(isTiersLoading = true) }
        runCatching {
            withContext(Dispatchers.IO) { TableTierApi.fetchTiers() }
        }.onSuccess { serverTiers ->
            val items = serverTiers
                .filter { it.isActive }
                .sortedBy { it.sortOrder }
                .mapNotNull { st ->
                    // Ignore unknown tier IDs gracefully rather than crashing.
                    runCatching { TableTierId.valueOf(st.tierId) }.getOrNull()?.let { tierId ->
                        TierDisplayItem(
                            id                 = tierId,
                            label              = st.displayName.ifBlank {
                                tierId.name.lowercase().replaceFirstChar { it.uppercaseChar() }
                            },
                            bootFormatted      = "₹${st.bootAmount.toIndianFormat()}",
                            minBalanceRequired = st.minBalanceRequired,
                            variation          = GameVariation.fromId(st.variation),
                            badge              = st.badge
                        )
                    }
                }
            // Only replace the list when the server returns at least one usable tier.
            if (items.isNotEmpty()) {
                _uiState.update { it.copy(isTiersLoading = false, tiers = items) }
            } else {
                _uiState.update { it.copy(isTiersLoading = false) }
            }
        }.onFailure {
            // Silently fall back; HomeScreen uses hardcoded FALLBACK_TIERS when tiers is empty.
            _uiState.update { it.copy(isTiersLoading = false) }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun buildPlayerList(chipsMap: Map<String, Long>): List<PlayerChipInfo> =
        playerNames.map { name ->
            val stored = chipsMap[name] ?: 0L
            PlayerChipInfo(
                name    = name,
                chips   = if (stored > 0L) stored else WELCOME_CHIPS,
                isHuman = name == humanName
            )
        }

    companion object {
        private const val WELCOME_CHIPS = 10_000L
    }
}

// ── Indian number formatting (package-private) ────────────────────────────────
// Formats a Long using Indian grouping: last 3 digits, then groups of 2.
// Examples:  100 → "100"  |  2000 → "2,000"  |  100000 → "1,00,000"
internal fun Long.toIndianFormat(): String {
    val s = this.toString()
    if (s.length <= 3) return s
    val last3   = s.takeLast(3)
    val rest    = s.dropLast(3)
    val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$grouped,$last3"
}
