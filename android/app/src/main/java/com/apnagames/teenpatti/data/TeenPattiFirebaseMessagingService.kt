package com.apnagames.teenpatti.data

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class TeenPattiFirebaseMessagingService : FirebaseMessagingService() {
    companion object {
        private const val TAG = "TeenPattiFCMService"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmPushManager.init(applicationContext)
        FcmPushManager.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        FcmPushManager.init(applicationContext)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Teen Patti"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new update."

        Log.d(
            TAG,
            "Message received from=${message.from ?: "-"} title=$title dataKeys=${message.data.keys.joinToString(",")}"
        )

        FcmPushManager.showIncomingNotification(title, body)
    }
}

