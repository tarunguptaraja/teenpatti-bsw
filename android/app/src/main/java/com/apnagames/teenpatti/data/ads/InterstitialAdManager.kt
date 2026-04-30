package com.apnagames.teenpatti.data.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Singleton that owns the AdMob interstitial-ad lifecycle.
 *
 * Usage:
 *  1. Call [init] once from AppNav alongside [AdRewardManager.init].
 *  2. Call [show] at natural transition points (e.g. between screens).
 *
 * The ad unit ID is fetched from Firebase Remote Config via [AdConfigManager]
 * (key: `interstitial1_ad`). The production default is used until the first
 * Remote Config fetch succeeds.
 */
object InterstitialAdManager {

    @Volatile private var initialized = false
    @Volatile private var loadedAd: InterstitialAd? = null
    @Volatile private var isLoading = false

    /**
     * Initializes the Mobile Ads SDK (no-op if already initialized by [AdRewardManager])
     * and pre-loads the first interstitial ad.
     * Safe to call multiple times — only runs once.
     */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        MobileAds.initialize(context.applicationContext)
        preload(context.applicationContext)
    }

    /**
     * Pre-loads the next interstitial ad so it is ready to show immediately.
     * Called automatically after every [show] / [init].
     */
    fun preload(context: Context) {
        if (isLoading || loadedAd != null) return
        isLoading = true
        InterstitialAd.load(
            context.applicationContext,
            AdConfigManager.interstitialAdUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadedAd = ad
                    isLoading = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadedAd = null
                    isLoading = false
                }
            }
        )
    }

    /**
     * Shows the pre-loaded interstitial ad.
     *
     * @param activity    The foreground Activity (required by AdMob).
     * @param onDismissed Called after the ad overlay closes.
     * @param onNoAdReady Called when no ad is cached; caller can show a fallback or skip silently.
     */
    fun show(
        activity: Activity,
        onDismissed: () -> Unit = {},
        onNoAdReady: () -> Unit = {}
    ) {
        val ad = loadedAd
        if (ad == null) {
            onNoAdReady()
            preload(activity.applicationContext)
            return
        }

        // Clear reference so the same instance is never shown twice.
        loadedAd = null

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload(activity.applicationContext)
                onDismissed()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preload(activity.applicationContext)
                onDismissed()
            }
        }

        ad.show(activity)
    }

    /** True when an interstitial ad is pre-loaded and ready to show without delay. */
    val isReady: Boolean get() = loadedAd != null
}
