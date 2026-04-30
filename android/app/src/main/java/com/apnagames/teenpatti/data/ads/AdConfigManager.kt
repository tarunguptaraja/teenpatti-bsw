package com.apnagames.teenpatti.data.ads

import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings

/**
 * Singleton that wraps Firebase Remote Config for ad unit IDs.
 *
 * Call [init] once at app start (alongside [AdRewardManager.init]).
 * After the first successful fetch the Remote Config values replace the
 * built-in defaults, allowing ad unit IDs to be updated without a new release.
 *
 * Remote Config keys (must match the keys created in Firebase Console):
 *   banner_ad        → banner ad unit ID
 *   interstitial1_ad → interstitial ad unit ID
 *   rewarded_ad      → rewarded ad unit ID
 */
object AdConfigManager {

    private const val KEY_BANNER       = "banner_ad"
    private const val KEY_INTERSTITIAL = "interstitial1_ad"
    private const val KEY_REWARDED     = "rewarded_ad"

    // Real production defaults — used before the first successful Remote Config fetch.
    private const val DEFAULT_BANNER       = "ca-app-pub-1986740755330416/8916027755"
    private const val DEFAULT_INTERSTITIAL = "ca-app-pub-1986740755330416/7662801626"
    private const val DEFAULT_REWARDED     = "ca-app-pub-1986740755330416/6349719959"

    private val rc by lazy { Firebase.remoteConfig }

    /**
     * Configures Remote Config with production defaults and triggers a background fetch.
     * Safe to call multiple times — Remote Config deduplicates internally.
     */
    fun init() {
        rc.setConfigSettingsAsync(
            remoteConfigSettings { minimumFetchIntervalInSeconds = 3600L }
        )
        rc.setDefaultsAsync(
            mapOf(
                KEY_BANNER       to DEFAULT_BANNER,
                KEY_INTERSTITIAL to DEFAULT_INTERSTITIAL,
                KEY_REWARDED     to DEFAULT_REWARDED,
            )
        )
        // Fire-and-forget; defaults cover the gap until fetch completes.
        rc.fetchAndActivate()
    }

    /** Banner ad unit ID — falls back to default if Remote Config not yet fetched. */
    val bannerAdUnitId: String
        get() = rc.getString(KEY_BANNER).ifBlank { DEFAULT_BANNER }

    /** Interstitial ad unit ID — falls back to default if Remote Config not yet fetched. */
    val interstitialAdUnitId: String
        get() = rc.getString(KEY_INTERSTITIAL).ifBlank { DEFAULT_INTERSTITIAL }

    /** Rewarded ad unit ID — falls back to default if Remote Config not yet fetched. */
    val rewardedAdUnitId: String
        get() = rc.getString(KEY_REWARDED).ifBlank { DEFAULT_REWARDED }
}
