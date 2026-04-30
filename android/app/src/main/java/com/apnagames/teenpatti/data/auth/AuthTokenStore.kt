package com.apnagames.teenpatti.data.auth

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Encrypted storage for the player's JWT and user ID.
 * Uses AES-256-GCM via EncryptedSharedPreferences.
 *
 * Call [init] once from MainActivity.onCreate() before accessing any property.
 */
object AuthTokenStore {
    private const val PREFS_NAME = "auth_token_store"
    private const val KEY_JWT = "jwt"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_PLAYER_TAG = "player_tag"
    private const val KEY_IS_BANNED = "is_banned"
    private const val KEY_BAN_REASON = "ban_reason"

    @Volatile
    private var prefs: android.content.SharedPreferences? = null
    private val _authenticated = MutableStateFlow(false)
    val authenticated: StateFlow<Boolean> = _authenticated.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        prefs = EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        syncAuthState()
    }

    var jwt: String?
        get() = prefs?.getString(KEY_JWT, null)
        set(value) = edit { putString(KEY_JWT, value) }

    var userId: String?
        get() = prefs?.getString(KEY_USER_ID, null)
        set(value) = edit { putString(KEY_USER_ID, value) }

    var playerTag: String?
        get() = prefs?.getString(KEY_PLAYER_TAG, null)
        set(value) = edit { putString(KEY_PLAYER_TAG, value) }

    var isBanned: Boolean
        get() = prefs?.getBoolean(KEY_IS_BANNED, false) ?: false
        set(value) = edit { putBoolean(KEY_IS_BANNED, value) }

    var banReason: String
        get() = prefs?.getString(KEY_BAN_REASON, "") ?: ""
        set(value) = edit { putString(KEY_BAN_REASON, value) }

    val hasToken: Boolean get() = !jwt.isNullOrEmpty()

    fun clear() {
        prefs?.edit()?.clear()?.apply()
        syncAuthState()
    }

    private fun edit(block: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs?.edit()?.apply(block)?.apply()
        syncAuthState()
    }

    private fun syncAuthState() {
        _authenticated.value = !prefs?.getString(KEY_JWT, null).isNullOrEmpty()
    }
}
