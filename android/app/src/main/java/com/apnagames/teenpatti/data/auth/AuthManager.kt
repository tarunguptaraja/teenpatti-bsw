package com.apnagames.teenpatti.data.auth

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.apnagames.teenpatti.data.integrity.PlayIntegrityClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Central coordinator for authentication state.
 * Supports guest login (device-ID) and Play Games sign-in.
 * Facebook login is reserved for a future phase.
 *
 * Call [init] once from MainActivity.onCreate() (after [AuthTokenStore.init]).
 */
object AuthManager {
    @Volatile
    private var appContext: Context? = null
    private val refreshLock = Mutex()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** Stable, Play Store-compliant device ID scoped to this app+signing key. */
    @SuppressLint("HardwareIds")
    fun getDeviceId(): String {
        val ctx = requireNotNull(appContext) { "AuthManager.init() not called" }
        return Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID)
            .orEmpty()
            .ifEmpty { "fallback-device-${System.currentTimeMillis()}" }
    }

    val isAuthenticated: Boolean get() = AuthTokenStore.hasToken

    val currentUserId: String? get() = AuthTokenStore.userId

    /** Public player tag shown in UI (e.g. "#A3F291BC"). Null until first login. */
    val playerTag: String? get() = AuthTokenStore.playerTag

    /**
     * Ensures a guest session exists. Idempotent — returns the stored token if present.
     * On first call it contacts the server and persists the result.
     *
     * Must be called from a coroutine (suspends on the IO dispatcher).
     */
    suspend fun ensureGuestLogin(referralCode: String? = null): AuthApi.AuthResult = withContext(Dispatchers.IO) {
        val storedToken = AuthTokenStore.jwt
        val storedUserId = AuthTokenStore.userId
        if (!storedToken.isNullOrEmpty() && !storedUserId.isNullOrEmpty()) {
            return@withContext AuthApi.AuthResult(
                token     = storedToken,
                userId    = storedUserId,
                playerTag = AuthTokenStore.playerTag.orEmpty()
            )
        }
        // Request a Play Integrity token in parallel with the login call.
        // getOrNull() ensures Play Store unavailability never blocks login.
        val integrityToken = runCatching {
            PlayIntegrityClient.getToken(requireNotNull(appContext) { "AuthManager.init() not called" })
        }.getOrNull()
        val result = AuthApi.guestLogin(getDeviceId(), referralCode, integrityToken)
        AuthTokenStore.jwt       = result.token
        AuthTokenStore.userId    = result.userId
        AuthTokenStore.playerTag = result.playerTag
        AuthTokenStore.isBanned  = result.banned
        AuthTokenStore.banReason = result.banReason
        result
    }

    /**
     * Authenticates via Play Games (Option A — fresh account).
     * Clears any existing guest session before storing the new JWT so there is
     * never a mixed state between a guest and a Play Games account.
     *
     * [serverAuthCode] is obtained from [PlayGamesAuthManager.requestServerSideAccess].
     * Must be called from a coroutine (suspends on the IO dispatcher).
     */
    suspend fun playGamesLogin(serverAuthCode: String, referralCode: String? = null): AuthApi.AuthResult = withContext(Dispatchers.IO) {
        AuthTokenStore.clear()  // Option A: discard any existing guest session
        val integrityToken = runCatching {
            PlayIntegrityClient.getToken(requireNotNull(appContext) { "AuthManager.init() not called" })
        }.getOrNull()
        val result = AuthApi.playGamesLogin(serverAuthCode, referralCode, integrityToken)
        AuthTokenStore.jwt       = result.token
        AuthTokenStore.userId    = result.userId
        AuthTokenStore.playerTag = result.playerTag
        AuthTokenStore.isBanned  = result.banned
        AuthTokenStore.banReason = result.banReason
        result
    }

    fun signOut() {
        AuthTokenStore.clear()
    }

    /**
     * Validates the currently stored session by attempting a silent token refresh.
     * Returns false when no usable session exists, or when refresh fails.
     */
    suspend fun ensureValidSession(): Boolean {
        val hasStoredSession = !AuthTokenStore.jwt.isNullOrBlank() && !AuthTokenStore.userId.isNullOrBlank()
        if (!hasStoredSession) {
            AuthTokenStore.clear()
            return false
        }
        return tryRefreshToken()
    }

    /**
     * Refreshes JWT with backend /v1/auth/refresh. Serialized to avoid parallel refresh races.
     */
    suspend fun tryRefreshToken(): Boolean = withContext(Dispatchers.IO) {
        val current = AuthTokenStore.jwt
        if (current.isNullOrBlank()) return@withContext false
        refreshLock.withLock {
            val latest = AuthTokenStore.jwt
            if (latest.isNullOrBlank()) return@withLock false
            runCatching { AuthApi.refreshToken(latest) }
                .onSuccess { refreshed ->
                    AuthTokenStore.jwt       = refreshed.token
                    if (refreshed.userId.isNotBlank()) {
                        AuthTokenStore.userId = refreshed.userId
                    }
                    AuthTokenStore.isBanned  = refreshed.banned
                    AuthTokenStore.banReason = refreshed.banReason
                }
                .fold(
                    onSuccess = { true },
                    onFailure = { err ->
                        val unauthorized = (err as? AuthApi.AuthError.HttpError)?.code == 401
                        if (unauthorized) {
                            AuthTokenStore.clear()
                        }
                        false
                    }
                )
        }
    }
}
