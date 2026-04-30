package com.apnagames.teenpatti.data.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

/**
 * Composable wrapper around the AdMob [AdView] banner.
 *
 * The ad unit ID is resolved from [AdConfigManager] at composition time,
 * so it automatically picks up any Remote Config override after the first
 * successful fetch.
 *
 * Usage:
 * ```
 * BannerAdView(modifier = Modifier.align(Alignment.BottomCenter))
 * ```
 */
@Composable
fun BannerAdView(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdConfigManager.bannerAdUnitId
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}
