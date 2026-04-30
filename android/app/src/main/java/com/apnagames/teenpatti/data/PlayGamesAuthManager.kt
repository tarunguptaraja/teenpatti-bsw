package com.apnagames.teenpatti.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk

object PlayGamesAuthManager {
    private const val TAG = "PlayGamesAuth"
    @Volatile private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        runCatching {
            PlayGamesSdk.initialize(context.applicationContext)
            initialized = true
            Log.i(TAG, "Play Games SDK initialized")
        }.onFailure { err ->
            Log.w(TAG, "Play Games SDK init failed: ${err.message}")
        }
    }

    fun checkAuthentication(activity: Activity, onResult: (Boolean) -> Unit = {}) {
        if (!initialized) initialize(activity.applicationContext)
        runCatching {
            PlayGames.getGamesSignInClient(activity)
                .isAuthenticated()
                .addOnCompleteListener { task ->
                    val authenticated = task.isSuccessful && (task.result?.isAuthenticated == true)
                    if (authenticated) {
                        Log.i(TAG, "Play Games user is authenticated")
                    } else {
                        Log.i(TAG, "Play Games user is not authenticated")
                    }
                    onResult(authenticated)
                }
        }.onFailure { err ->
            Log.w(TAG, "Play Games auth check failed: ${err.message}")
            onResult(false)
        }
    }

    fun signIn(activity: Activity, onResult: (Boolean) -> Unit = {}) {
        if (!initialized) initialize(activity.applicationContext)
        runCatching {
            PlayGames.getGamesSignInClient(activity)
                .signIn()
                .addOnCompleteListener { task ->
                    val authenticated = task.isSuccessful && (task.result?.isAuthenticated == true)
                    if (authenticated) {
                        Log.i(TAG, "Play Games sign-in success")
                    } else {
                        Log.i(TAG, "Play Games sign-in declined/failed")
                    }
                    onResult(authenticated)
                }
        }.onFailure { err ->
            Log.w(TAG, "Play Games sign-in request failed: ${err.message}")
            onResult(false)
        }
    }

    /**
     * Requests a one-time server auth code that the backend can exchange with Google
     * for user identity. Call this after [signIn] succeeds.
     *
     * [serverClientId] = Web OAuth 2.0 Client ID from Google Cloud Console
     *                    ("Teen Patti Server" credential, stored in strings.xml as server_client_id).
     *
     * [onResult] receives a non-null auth code on success, or null on failure.
     */
    fun requestServerSideAccess(
        activity: Activity,
        serverClientId: String,
        onResult: (String?) -> Unit
    ) {
        if (!initialized) initialize(activity.applicationContext)
        runCatching {
            PlayGames.getGamesSignInClient(activity)
                .requestServerSideAccess(serverClientId, /* forceRefreshToken= */ false)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.i(TAG, "Server-side access code obtained")
                        onResult(task.result)
                    } else {
                        Log.w(TAG, "requestServerSideAccess failed: ${task.exception?.message}")
                        onResult(null)
                    }
                }
        }.onFailure { err ->
            Log.w(TAG, "requestServerSideAccess error: ${err.message}")
            onResult(null)
        }
    }
}
