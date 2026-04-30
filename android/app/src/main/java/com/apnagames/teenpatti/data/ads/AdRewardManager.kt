package com.apnagames.teenpatti.data.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.apnagames.teenpatti.data.AdRewardApi
import com.apnagames.teenpatti.data.WalletRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Singleton that owns the AdMob rewarded-ad lifecycle.
 *
 * Usage:
 *  1. Call [init] once from MainActivity.onCreate() (or via LaunchedEffect in AppNav).
 *  2. Call [show] whenever the player taps "Watch Ad".
 *
 * Ad Unit ID:
 *  The rewarded ad unit ID is fetched from Firebase Remote Config via [AdConfigManager].
 *  The production default (ca-app-pub-1986740755330416/6349719959) is used automatically
 *  until the first Remote Config fetch succeeds.
 */
object AdRewardManager {

    @Volatile private var initialized = false
    @Volatile private var loadedAd: RewardedAd? = null
    @Volatile private var isLoading = false

    /**
     * Initializes the Mobile Ads SDK and pre-loads the first ad.
     * Safe to call multiple times — only runs once.
     */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        MobileAds.initialize(context.applicationContext)
        preload(context.applicationContext)
    }

    /**
     * Pre-loads the next rewarded ad so it is ready to show immediately.
     * Called automatically after every ad show / init.
     */
    fun preload(context: Context) {
        if (isLoading || loadedAd != null) return
        isLoading = true
        RewardedAd.load(
            context.applicationContext,
            AdConfigManager.rewardedAdUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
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
     * Shows the pre-loaded rewarded ad.
     *
     * @param activity    The foreground Activity (required by AdMob).
     * @param adContext   Identifies where the ad was shown; sent to the server
     *                    ("missions", "lucky_cards", …).
     * @param onRewarded  Called on the **main thread** when the user earns the reward.
     *                    The server chip-grant is already fired internally — callers only
     *                    need to update local UI state here.
     * @param onDismissed Called after the ad overlay closes (reward or not).
     * @param onNoAdReady Called when no ad is cached; caller should show a
     *                    "no ad available" message or silently skip.
     */
    fun show(
        activity: Activity,
        adContext: String = "general",
        onRewarded: (idempotencyKey: String) -> Unit,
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

        val idempotencyKey = UUID.randomUUID().toString()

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

        ad.show(activity) { _ ->
            // onUserEarnedReward — fire-and-forget server grant on IO.
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    AdRewardApi.claimAdReward(idempotencyKey, adContext)
                }.onSuccess {
                    // Pull fresh balances into HomeHub/Profile immediately after reward grant.
                    WalletRepository.requestRefresh()
                }
            }
            onRewarded(idempotencyKey)
        }
    }

    /** True when a rewarded ad is pre-loaded and ready to show without delay. */
    val isReady: Boolean get() = loadedAd != null
}
