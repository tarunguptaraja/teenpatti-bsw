package com.apnagames.teenpatti.ui.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.apnagames.teenpatti.data.AppConfigManager
import com.apnagames.teenpatti.data.WalletRepository
import com.apnagames.teenpatti.data.analytics.ServerAnalyticsClient
import com.apnagames.teenpatti.data.auth.AuthApi
import com.apnagames.teenpatti.data.auth.AuthManager
import com.apnagames.teenpatti.ui.common.DeviceIntegrityFailedDialog
import com.apnagames.teenpatti.ui.common.ForceUpgradeDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashRoute(onFinished: () -> Unit) {
    val context = LocalContext.current
    // Read installed versionCode from PackageManager (buildConfig feature is not enabled).
    val installedVersionCode = remember {
        runCatching {
            val pkg = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            if (android.os.Build.VERSION.SDK_INT >= 28) pkg.longVersionCode.toInt()
            else pkg.versionCode
        }.getOrDefault(0)
    }

    var showForceUpgrade    by remember { mutableStateOf(false) }
    var upgradeStoreUrl     by remember { mutableStateOf("") }
    var upgradeMessage      by remember { mutableStateOf("") }
    var showIntegrityFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // ── Version-gate check (runs in parallel with auth) ───────────────────
        val versionCheckJob = launch {
            val cfg = AppConfigManager.fetch()
            if (cfg.minVersionCode > 0 && installedVersionCode < cfg.minVersionCode) {
                upgradeStoreUrl  = cfg.storeUrl
                upgradeMessage   = cfg.forceUpdateMessage
                showForceUpgrade = true
            }
        }

        // ── Silent login (in parallel) ─────────────────────────────────────────
        launch {
            try {
                AuthManager.ensureGuestLogin()
                WalletRepository.invalidate()   // clear any stale pre-auth data
                WalletRepository.requestRefresh()
                ServerAnalyticsClient.onLoginSuccess()
            } catch (_: AuthApi.AuthError.IntegrityFailed) {
                // Device failed Play Integrity check in block mode — show non-dismissable
                // dialog and do NOT call onFinished(); the user is stuck here until they
                // use a genuine device.
                showIntegrityFailed = true
            } catch (_: Exception) {
                // Server unreachable or any other error — Login screen handles it.
            }
        }

        // ── Wait for minimum splash duration ──────────────────────────────────
        delay(3_000)

        // ── Ensure version check finished before deciding ─────────────────────
        versionCheckJob.join()

        // If app is too old or device failed integrity, stay on splash (never call onFinished).
        if (!showForceUpgrade && !showIntegrityFailed) {
            onFinished()
        }
    }

    SplashScreen()

    if (showForceUpgrade) {
        ForceUpgradeDialog(
            message  = upgradeMessage,
            storeUrl = upgradeStoreUrl
        )
    }

    if (showIntegrityFailed) {
        DeviceIntegrityFailedDialog()
    }
}
