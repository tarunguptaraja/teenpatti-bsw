package com.apnagames.teenpatti.data

import android.content.Context

object LoginSessionStore {
    private const val PREFS = "login_session_store"
    private const val KEY_ACCEPTED = "accepted"
    private const val KEY_LAST_MODE = "last_mode"

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    val hasAcceptedLogin: Boolean
        get() = runCatching { prefs.getBoolean(KEY_ACCEPTED, false) }.getOrDefault(false)

    val lastMode: String?
        get() = runCatching { prefs.getString(KEY_LAST_MODE, null) }.getOrNull()

    fun markAccepted(mode: String) {
        prefs.edit()
            .putBoolean(KEY_ACCEPTED, true)
            .putString(KEY_LAST_MODE, mode)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
