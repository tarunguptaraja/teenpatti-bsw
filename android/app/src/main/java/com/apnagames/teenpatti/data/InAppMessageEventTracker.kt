package com.apnagames.teenpatti.data

import android.util.Log
import com.google.firebase.inappmessaging.FirebaseInAppMessaging

/**
 * Central FIAM custom-event trigger helper.
 * Configure campaigns in Firebase Console against these event names.
 */
object InAppMessageEventTracker {
    private const val TAG = "InAppMsgTracker"

    const val EVENT_APP_OPEN = "app_open"
    const val EVENT_LOGIN_SUCCESS = "login_success"
    const val EVENT_PURCHASE_COMPLETED = "purchase_completed"
    const val EVENT_REWARDED_VIDEO_COMPLETED = "rewarded_video_completed"
    const val EVENT_DAILY_REWARD_CLAIMED = "daily_reward_claimed"
    const val EVENT_NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val EVENT_LEVEL_UP = "level_up"

    fun onAppOpen() = trigger(EVENT_APP_OPEN)
    fun onLoginSuccess() = trigger(EVENT_LOGIN_SUCCESS)
    fun onPurchaseCompleted() = trigger(EVENT_PURCHASE_COMPLETED)
    fun onRewardedVideoCompleted() = trigger(EVENT_REWARDED_VIDEO_COMPLETED)
    fun onDailyRewardClaimed() = trigger(EVENT_DAILY_REWARD_CLAIMED)
    fun onNotificationsEnabled() = trigger(EVENT_NOTIFICATIONS_ENABLED)
    fun onLevelUp() = trigger(EVENT_LEVEL_UP)

    fun trigger(event: String) {
        runCatching {
            FirebaseInAppMessaging.getInstance().triggerEvent(event)
        }.onFailure { err ->
            Log.w(TAG, "Failed to trigger FIAM event '$event': ${err.message}")
        }
    }
}
