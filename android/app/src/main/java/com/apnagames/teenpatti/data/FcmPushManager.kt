package com.apnagames.teenpatti.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.presentation.MainActivity
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object FcmPushManager {
    private const val TAG = "FcmPushManager"
    private const val CHANNEL_ID_GENERAL = "teenpatti_general"
    private const val CHANNEL_NAME_GENERAL = "Game Updates"
    private const val TOPIC_GENERAL = "general"
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
        ensureNotificationChannel()
        refreshToken()
        syncTopicSubscription(AppPreferences.notificationsEnabled())
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        syncTopicSubscription(enabled)
    }

    fun onNewToken(token: String) {
        Log.i(TAG, "FCM token refreshed: ${token.take(24)}...")
        // Register the fresh token with the server so push messages can be delivered.
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { DeviceApi.registerToken(token) }
                .onFailure { Log.w(TAG, "Token registration error: ${it.message}") }
        }
    }

    fun showIncomingNotification(title: String, body: String) {
        val context = appContext ?: return
        if (!AppPreferences.notificationsEnabled()) return
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("source", "fcm")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val messageText = when {
            body.isNotBlank() -> body
            title.isNotBlank() -> title
            else -> "You have a new update."
        }
        val customView = NotificationRemoteViewsFactory.buildMessageCard(context, messageText)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_GENERAL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(messageText)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(customView)
            .setCustomBigContentView(customView)
            .setCustomHeadsUpContentView(customView)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun refreshToken() {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                onNewToken(token)
            }
            .addOnFailureListener { err ->
                Log.w(TAG, "Failed to fetch FCM token: ${err.message}")
            }
    }

    private fun syncTopicSubscription(enabled: Boolean) {
        val topicTask = if (enabled) {
            FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_GENERAL)
        } else {
            FirebaseMessaging.getInstance().unsubscribeFromTopic(TOPIC_GENERAL)
        }
        topicTask
            .addOnSuccessListener {
                Log.i(TAG, "Topic '${TOPIC_GENERAL}' sync success. enabled=$enabled")
            }
            .addOnFailureListener { err ->
                Log.w(TAG, "Topic '${TOPIC_GENERAL}' sync failed: ${err.message}")
            }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val context = appContext ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID_GENERAL)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID_GENERAL,
            CHANNEL_NAME_GENERAL,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Teen Patti push notifications"
        }
        manager.createNotificationChannel(channel)
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
