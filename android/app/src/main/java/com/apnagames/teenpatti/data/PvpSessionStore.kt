package com.apnagames.teenpatti.data

import android.content.Context

data class PersistedPvpSession(
    val sessionId: String? = null,
    val lastTableId: String? = null,
    val lastTableVersion: Long = 0L,
    val lastHandId: String? = null,
    val lastTierId: String? = null
)

data class PendingLastMatchResult(
    val handId: String,
    val title: String,
    val message: String
)

object PvpSessionStore {
    private const val PREFS_NAME = "pvp_session_store"

    private const val KEY_SESSION_ID = "session_id"
    private const val KEY_LAST_TABLE_ID = "last_table_id"
    private const val KEY_LAST_TABLE_VERSION = "last_table_version"
    private const val KEY_LAST_HAND_ID = "last_hand_id"
    private const val KEY_LAST_TIER_ID = "last_tier_id"
    private const val KEY_PENDING_RESULT_HAND_ID = "pending_result_hand_id"
    private const val KEY_PENDING_RESULT_TITLE = "pending_result_title"
    private const val KEY_PENDING_RESULT_MESSAGE = "pending_result_message"

    @Volatile
    private var initialized = false
    private var appContext: Context? = null

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
    }

    fun load(baseHttpUrl: String, userId: String): PersistedPvpSession {
        val prefs = prefs() ?: return PersistedPvpSession()
        return PersistedPvpSession(
            sessionId = prefs.getString(key(baseHttpUrl, userId, KEY_SESSION_ID), null),
            lastTableId = prefs.getString(key(baseHttpUrl, userId, KEY_LAST_TABLE_ID), null),
            lastTableVersion = prefs.getLong(key(baseHttpUrl, userId, KEY_LAST_TABLE_VERSION), 0L),
            lastHandId = prefs.getString(key(baseHttpUrl, userId, KEY_LAST_HAND_ID), null),
            lastTierId = prefs.getString(key(baseHttpUrl, userId, KEY_LAST_TIER_ID), null)
        )
    }

    fun saveTierId(baseHttpUrl: String, userId: String, tierId: String) {
        val prefs = prefs() ?: return
        prefs.edit()
            .putString(key(baseHttpUrl, userId, KEY_LAST_TIER_ID), tierId)
            .apply()
    }

    fun saveSessionId(baseHttpUrl: String, userId: String, sessionId: String?) {
        val prefs = prefs() ?: return
        prefs.edit().apply {
            val k = key(baseHttpUrl, userId, KEY_SESSION_ID)
            if (sessionId.isNullOrBlank()) remove(k) else putString(k, sessionId)
            apply()
        }
    }

    fun saveTableSnapshotMeta(
        baseHttpUrl: String,
        userId: String,
        tableId: String,
        version: Long,
        handId: String?
    ) {
        val prefs = prefs() ?: return
        prefs.edit().apply {
            putString(key(baseHttpUrl, userId, KEY_LAST_TABLE_ID), tableId)
            putLong(key(baseHttpUrl, userId, KEY_LAST_TABLE_VERSION), version)
            if (handId.isNullOrBlank()) remove(key(baseHttpUrl, userId, KEY_LAST_HAND_ID))
            else putString(key(baseHttpUrl, userId, KEY_LAST_HAND_ID), handId)
            apply()
        }
    }

    fun clearSession(baseHttpUrl: String, userId: String) {
        val prefs = prefs() ?: return
        prefs.edit()
            .remove(key(baseHttpUrl, userId, KEY_SESSION_ID))
            .apply()
    }

    fun clearTableMeta(baseHttpUrl: String, userId: String) {
        val prefs = prefs() ?: return
        prefs.edit().apply {
            remove(key(baseHttpUrl, userId, KEY_LAST_TABLE_ID))
            remove(key(baseHttpUrl, userId, KEY_LAST_TABLE_VERSION))
            remove(key(baseHttpUrl, userId, KEY_LAST_HAND_ID))
            remove(key(baseHttpUrl, userId, KEY_PENDING_RESULT_HAND_ID))
            remove(key(baseHttpUrl, userId, KEY_PENDING_RESULT_TITLE))
            remove(key(baseHttpUrl, userId, KEY_PENDING_RESULT_MESSAGE))
            apply()
        }
    }

    fun savePendingLastMatchResult(
        baseHttpUrl: String,
        userId: String,
        handId: String,
        title: String,
        message: String
    ) {
        val prefs = prefs() ?: return
        prefs.edit().apply {
            putString(key(baseHttpUrl, userId, KEY_PENDING_RESULT_HAND_ID), handId)
            putString(key(baseHttpUrl, userId, KEY_PENDING_RESULT_TITLE), title)
            putString(key(baseHttpUrl, userId, KEY_PENDING_RESULT_MESSAGE), message)
            apply()
        }
    }

    fun consumePendingLastMatchResult(baseHttpUrl: String, userId: String): PendingLastMatchResult? {
        val prefs = prefs() ?: return null
        val handId = prefs.getString(key(baseHttpUrl, userId, KEY_PENDING_RESULT_HAND_ID), null) ?: return null
        val title = prefs.getString(key(baseHttpUrl, userId, KEY_PENDING_RESULT_TITLE), null) ?: return null
        val message = prefs.getString(key(baseHttpUrl, userId, KEY_PENDING_RESULT_MESSAGE), null) ?: return null
        prefs.edit().apply {
            remove(key(baseHttpUrl, userId, KEY_PENDING_RESULT_HAND_ID))
            remove(key(baseHttpUrl, userId, KEY_PENDING_RESULT_TITLE))
            remove(key(baseHttpUrl, userId, KEY_PENDING_RESULT_MESSAGE))
            apply()
        }
        return PendingLastMatchResult(handId = handId, title = title, message = message)
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(baseHttpUrl: String, userId: String, field: String): String {
        return "${baseHttpUrl.trim()}|$userId|$field"
    }
}
