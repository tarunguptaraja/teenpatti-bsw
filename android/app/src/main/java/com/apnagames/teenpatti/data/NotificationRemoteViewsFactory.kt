package com.apnagames.teenpatti.data

import android.content.Context
import android.widget.RemoteViews
import com.apnagames.teenpatti.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationRemoteViewsFactory {
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

    fun buildMessageCard(
        context: Context,
        messageText: String
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.notification_message_card)
        rv.setTextViewText(R.id.notif_title, context.getString(R.string.app_name))
        rv.setTextViewText(R.id.notif_time, timeFormat.format(Date()))
        rv.setTextViewText(R.id.notif_message, messageText)
        rv.setImageViewResource(
            R.id.notif_avatar,
            PlayerIdentity.avatarResIdForUserId(PlayerIdentity.userId)
        )
        return rv
    }
}

