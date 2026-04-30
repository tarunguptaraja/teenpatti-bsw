package com.apnagames.teenpatti.ui.login

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.BackendHealthChecker
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.LoginSessionStore
import com.apnagames.teenpatti.data.PlayGamesAuthManager
import com.apnagames.teenpatti.data.auth.AuthManager
import kotlinx.coroutines.launch

@Composable
fun LoginRoute(
    onLoginPlayGames: () -> Unit = {},
    onLoginFacebook: () -> Unit,
    onContinueGuest: () -> Unit
) {
    // Already authenticated — skip straight to hub.
    if (AuthManager.isAuthenticated) {
        LaunchedEffect(Unit) { onContinueGuest() }
        return
    }

    var connectionStatus by remember { mutableStateOf("Checking server...") }
    var showNoInternetPopup by remember { mutableStateOf(false) }
    var pendingLoginAction by remember { mutableStateOf<LoginAction?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var referralCodeInput by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        connectionStatus = if (hasActiveInternet(context)) {
            BackendHealthChecker.check(BackendConfig.httpUrl()).getOrElse { "Server unreachable" }
        } else {
            showNoInternetPopup = true
            "No internet connection"
        }
    }

    fun attemptLogin(action: LoginAction) {
        if (!hasActiveInternet(context)) {
            pendingLoginAction = action
            showNoInternetPopup = true
            connectionStatus = "No internet connection"
            return
        }
        showNoInternetPopup = false
        pendingLoginAction = null
        loginError = null

        when (action) {
            LoginAction.FACEBOOK -> onLoginFacebook()
            LoginAction.GUEST    -> {
                isLoading = true
                scope.launch {
                    runCatching {
                        AuthManager.ensureGuestLogin(
                            referralCode = referralCodeInput.trim().ifBlank { null }
                        )
                    }
                        .onSuccess {
                            InAppMessageEventTracker.onLoginSuccess()
                            LoginSessionStore.markAccepted("guest")
                            isLoading = false
                            onContinueGuest()
                        }
                        .onFailure { err ->
                            isLoading = false
                            loginError = err.message ?: "Guest login failed. Check your connection."
                        }
                }
            }
            LoginAction.PLAY_GAMES -> {
                val activity = context as? Activity ?: run {
                    loginError = "Cannot launch Play Games sign-in"
                    return
                }
                isLoading = true
                loginError = null
                val serverClientId = context.getString(R.string.server_client_id)
                PlayGamesAuthManager.signIn(activity) { signedIn ->
                    if (!signedIn) {
                        isLoading = false
                        loginError = "Play Games sign-in was cancelled or failed"
                        return@signIn
                    }
                    PlayGamesAuthManager.requestServerSideAccess(activity, serverClientId) { authCode ->
                        if (authCode == null) {
                            isLoading = false
                            loginError = "Could not obtain Play Games auth code"
                            return@requestServerSideAccess
                        }
                        scope.launch {
                            runCatching {
                                AuthManager.playGamesLogin(
                                    serverAuthCode = authCode,
                                    referralCode = referralCodeInput.trim().ifBlank { null }
                                )
                            }
                                .onSuccess {
                                    InAppMessageEventTracker.onLoginSuccess()
                                    LoginSessionStore.markAccepted("play_games")
                                    isLoading = false
                                    onLoginPlayGames()
                                }
                                .onFailure { err ->
                                    isLoading = false
                                    loginError = err.message ?: "Login failed. Check your connection."
                                }
                        }
                    }
                }
            }
        }
    }

    LoginScreen(
        connectionStatus = connectionStatus,
        isLoading = isLoading,
        loginError = loginError,
        showNoInternetPopup = showNoInternetPopup,
        referralCode = referralCodeInput,
        onReferralCodeChange = { referralCodeInput = it },
        onRetryLogin = {
            if (hasActiveInternet(context)) {
                scope.launch {
                    connectionStatus = BackendHealthChecker.check(BackendConfig.httpUrl())
                        .getOrElse { "Server unreachable" }
                    showNoInternetPopup = false
                    val pending = pendingLoginAction
                    pendingLoginAction = null
                    when (pending) {
                        LoginAction.FACEBOOK    -> onLoginFacebook()
                        LoginAction.GUEST       -> attemptLogin(LoginAction.GUEST)
                        LoginAction.PLAY_GAMES  -> attemptLogin(LoginAction.PLAY_GAMES)
                        null                    -> Unit
                    }
                }
            } else {
                showNoInternetPopup = true
                connectionStatus = "No internet connection"
            }
        },
        onLoginPlayGames = { attemptLogin(LoginAction.PLAY_GAMES) },
        onLoginFacebook  = { attemptLogin(LoginAction.FACEBOOK) },
        onContinueGuest  = { attemptLogin(LoginAction.GUEST) }
    )
}

private enum class LoginAction {
    PLAY_GAMES,
    FACEBOOK,
    GUEST
}

private fun hasActiveInternet(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    @Suppress("DEPRECATION")
    return manager.activeNetworkInfo?.isConnected == true
}
