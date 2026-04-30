package com.apnagames.teenpatti.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.presentation.MainActivity

/**
 * Local (client-only) "your turn" alerts for when gameplay is backgrounded.
 * No FCM dependency: this is triggered from live in-app table state.
 */
object LocalTurnNotificationManager {
    private const val CHANNEL_ID = "teenpatti_turn_alerts"
    private const val CHANNEL_NAME = "Turn Alerts"
    private const val CHANNEL_DESC = "Notifies when it's your turn while app is in background"
    private const val TURN_NOTIFICATION_ID = 7001
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
        ensureChannel()
    }

    fun showMyTurn(tableId: String, secondsRemaining: Int?) {
        val context = appContext ?: return
        if (!AppPreferences.notificationsEnabled()) return
        if (!hasPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("source", "local_turn_alert")
            putExtra("table_id", tableId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = when {
            secondsRemaining != null && secondsRemaining > 0 ->
                "It's your turn on $tableId. Act within ${secondsRemaining}s."
            else ->
                "It's your turn on $tableId. Act now."
        }
        val customView = NotificationRemoteViewsFactory.buildMessageCard(context, body)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(body)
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

        NotificationManagerCompat.from(context).notify(TURN_NOTIFICATION_ID, notification)
    }

    fun cancelMyTurn() {
        val context = appContext ?: return
        NotificationManagerCompat.from(context).cancel(TURN_NOTIFICATION_ID)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val context = appContext ?: return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                description = CHANNEL_DESC
            }
        )
    }

    private fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
