package com.apnagames.teenpatti.data

import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single source of truth for wallet balance.
 *
 * All UI reads come from [walletFlow]. Network fetches are deduplicated so that
 * concurrent calls (e.g. from navigation + lifecycle events firing simultaneously)
 * only produce one HTTP request. Use [refreshIfStale] for passive triggers
 * (navigation, app resume) and [requestRefresh] for active triggers (game settle,
 * purchase, reward claim).
 */
object WalletRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _wallet = MutableStateFlow<WalletApi.WalletResult?>(null)

    /** Live wallet state. Null until the first successful fetch. */
    val walletFlow: StateFlow<WalletApi.WalletResult?> = _wallet.asStateFlow()

    /** Snapshot for non-Compose callers. */
    val current: WalletApi.WalletResult? get() = _wallet.value

    @Volatile private var lastFetchMs = 0L
    private val fetching = AtomicBoolean(false)

    // ── Public API ─────────────────────────────────────────────────────────────

    /**
     * Force a fresh fetch regardless of cache age.
     * Use for known balance-changing events: game settle, IAP, reward claim, ad watch.
     * Concurrent calls while a fetch is already in-flight are silently dropped.
     */
    fun requestRefresh() {
        if (!fetching.compareAndSet(false, true)) return
        scope.launch {
            runCatching {
                if (!AuthManager.isAuthenticated) AuthManager.ensureGuestLogin()
                val result = WalletApi.fetchWallet()
                _wallet.value = result
                lastFetchMs = System.currentTimeMillis()
            }
            fetching.set(false)
        }
    }

    /**
     * Refresh only when the cached value is older than [maxAgeMs].
     * Use for passive triggers: navigating to a screen, app coming to foreground.
     *
     * @param maxAgeMs Maximum acceptable age of cached data in milliseconds.
     *                 Default 30 000 ms (30 s) for navigation, use 60 000 ms for app resume.
     */
    fun refreshIfStale(maxAgeMs: Long = 30_000L) {
        val age = System.currentTimeMillis() - lastFetchMs
        if (_wallet.value != null && age < maxAgeMs) return
        requestRefresh()
    }

    /**
     * Invalidate the cache without triggering a fetch.
     * Call when auth state changes so stale data from a previous session is not shown.
     * A subsequent [requestRefresh] or [refreshIfStale] will always hit the network.
     */
    fun invalidate() {
        lastFetchMs = 0L
    }
}
