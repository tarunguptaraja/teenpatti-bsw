package com.apnagames.teenpatti.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.apnagames.teenpatti.data.AdRewardLadderStore
import com.apnagames.teenpatti.data.AppPreferences
import com.apnagames.teenpatti.data.BackendConfig
import com.apnagames.teenpatti.data.DailyChallengesStore
import com.apnagames.teenpatti.data.DailyRewardStore
import com.apnagames.teenpatti.data.FcmPushManager
import com.apnagames.teenpatti.data.GullakStore
import com.apnagames.teenpatti.data.HttpClientProvider
import com.apnagames.teenpatti.data.InAppMessageEventTracker
import com.apnagames.teenpatti.data.LeaderboardStore
import com.apnagames.teenpatti.data.LocalTurnNotificationManager
import com.apnagames.teenpatti.data.LoginSessionStore
import com.apnagames.teenpatti.data.LuckyCardsStore
import com.apnagames.teenpatti.data.PlayGamesAuthManager
import com.apnagames.teenpatti.data.PlayerIdentity
import com.apnagames.teenpatti.data.PvpSessionStore
import com.apnagames.teenpatti.data.TableVisualConfig
import com.apnagames.teenpatti.data.auth.AuthManager
import com.apnagames.teenpatti.data.auth.AuthTokenStore
import com.apnagames.teenpatti.nav.AppNav
import com.apnagames.teenpatti.ui.theme.TeenpattiTheme

class MainActivity : ComponentActivity() {
    companion object {
        private const val REQ_POST_NOTIFICATIONS = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AuthTokenStore.init(applicationContext)
        AuthManager.init(applicationContext)
        AppPreferences.init(applicationContext)
        BackendConfig.init(applicationContext)
        HttpClientProvider.init(applicationContext)  // shared OkHttpClient with 10 MB disk cache
        AdRewardLadderStore.init(applicationContext)
        DailyChallengesStore.init(applicationContext)
        DailyRewardStore.init(applicationContext)
        GullakStore.init(applicationContext)
        LeaderboardStore.init(applicationContext)
        LuckyCardsStore.init(applicationContext)
        LoginSessionStore.init(applicationContext)
        LocalTurnNotificationManager.init(applicationContext)
        PlayerIdentity.init(applicationContext)
        PvpSessionStore.init(applicationContext)
        TableVisualConfig.init(applicationContext)
        PlayGamesAuthManager.initialize(applicationContext)
        FcmPushManager.init(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        hideStatusBar()
        setContent {
            TeenpattiTheme {
                AppNav()
            }
        }
        if (AppPreferences.notificationsEnabled()) {
            maybeRequestNotificationPermission()
        }
    }

    override fun onStart() {
        super.onStart()
        InAppMessageEventTracker.onAppOpen()
        PlayGamesAuthManager.checkAuthentication(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideStatusBar()
        }
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return
        ActivityCompat.requestPermissions(
            this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_POST_NOTIFICATIONS
        )
    }

    private fun hideStatusBar() {
        val insetsController = WindowInsetsControllerCompat(window, window.decorView)
        insetsController.hide(WindowInsetsCompat.Type.statusBars())
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

}
