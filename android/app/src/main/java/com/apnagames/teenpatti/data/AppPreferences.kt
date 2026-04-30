package com.apnagames.teenpatti.data

import android.content.Context

/**
 * App-wide user preferences: sound, haptics, notifications, display name, language.
 * Call [init] from MainActivity before first use.
 */
object AppPreferences {
    private const val PREFS            = "app_preferences"
    private const val KEY_SOUND        = "sound_enabled"
    private const val KEY_HAPTIC       = "haptic_enabled"
    private const val KEY_NOTIFICATIONS = "notifications_enabled"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_LANGUAGE     = "language"

    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ── Getters ──────────────────────────────────────────────────────────────

    fun soundEnabled(): Boolean       = prefs()?.getBoolean(KEY_SOUND, true)        ?: true
    fun hapticEnabled(): Boolean      = prefs()?.getBoolean(KEY_HAPTIC, true)       ?: true
    fun notificationsEnabled(): Boolean = prefs()?.getBoolean(KEY_NOTIFICATIONS, true) ?: true
    fun displayName(): String         = prefs()?.getString(KEY_DISPLAY_NAME, "")    ?: ""
    fun language(): String            = prefs()?.getString(KEY_LANGUAGE, "en")      ?: "en"

    // ── Setters ──────────────────────────────────────────────────────────────

    fun setSoundEnabled(enabled: Boolean) {
        prefs()?.edit()?.putBoolean(KEY_SOUND, enabled)?.apply()
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs()?.edit()?.putBoolean(KEY_HAPTIC, enabled)?.apply()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs()?.edit()?.putBoolean(KEY_NOTIFICATIONS, enabled)?.apply()
    }

    fun setDisplayName(name: String) {
        prefs()?.edit()?.putString(KEY_DISPLAY_NAME, name.trim())?.apply()
    }

    fun setLanguage(code: String) {
        prefs()?.edit()?.putString(KEY_LANGUAGE, code)?.apply()
    }
}
