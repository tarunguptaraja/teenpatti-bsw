package com.apnagames.teenpatti.data

import android.content.Context
import com.apnagames.teenpatti.data.auth.AuthManager

data class MvpProfile(
    val id: String,       // e.g. "player_a"
    val label: String,    // e.g. "Player A"
    val initial: String   // e.g. "A"
)

object PlayerIdentity {
    private const val PREFS_NAME = "player_identity"
    private const val KEY_SELECTED_ID = "selected_id"
    private const val KEY_AVATAR_INDEX_PREFIX = "avatar_index_"

    val allProfiles: List<MvpProfile> = ('a'..'j').mapIndexed { i, c ->
        MvpProfile(
            id      = "player_$c",
            label   = "Player ${'A' + i}",
            initial = "${'A' + i}"
        )
    }

    @Volatile
    private var initialized = false
    private var appContext: Context? = null
    private var _selectedId: String = allProfiles.first().id
    private val avatarOverrideByUser: MutableMap<String, Int> = mutableMapOf()

    fun init(context: Context) {
        if (initialized) return
        val app = context.applicationContext
        appContext = app
        val stored = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_ID, allProfiles.first().id)
        _selectedId = if (allProfiles.any { it.id == stored }) stored.orEmpty() else allProfiles.first().id
        initialized = true
    }

    /** The active player ID — prefers JWT server user ID, falls back to legacy mock ID. */
    val userId: String get() = AuthManager.currentUserId ?: _selectedId

    /** Stable avatar index derived from user id; same user gets same avatar across the app. */
    fun avatarIndexForUserId(rawUserId: String): Int {
        val normalized = normalizeUserID(rawUserId)
        if (normalized.isBlank()) return 0

        synchronized(this) {
            avatarOverrideByUser[normalized]?.let { return it }
        }
        val storedOverride = appContext
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.getInt(KEY_AVATAR_INDEX_PREFIX + normalized, -1)
            ?.takeIf { it >= 0 }
            ?.coerceIn(0, allProfiles.lastIndex)
        if (storedOverride != null) {
            synchronized(this) { avatarOverrideByUser[normalized] = storedOverride }
            return storedOverride
        }

        allProfiles.indexOfFirst { it.id == normalized }
            .takeIf { it >= 0 }
            ?.let { return it }
        return (normalized.hashCode() and Int.MAX_VALUE) % allProfiles.size
    }

    fun avatarResIdForUserId(rawUserId: String): Int =
        TableVisualConfig.avatarResIdFor(avatarIndexForUserId(rawUserId))

    fun selectedAvatarProfileIdForUserId(rawUserId: String): String =
        allProfiles[avatarIndexForUserId(rawUserId)].id

    fun setAvatarForUserId(rawUserId: String, avatarIndex: Int) {
        val normalized = normalizeUserID(rawUserId)
        if (normalized.isBlank()) return
        val safeIndex = avatarIndex.coerceIn(0, allProfiles.lastIndex)
        synchronized(this) { avatarOverrideByUser[normalized] = safeIndex }
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putInt(KEY_AVATAR_INDEX_PREFIX + normalized, safeIndex)
            ?.apply()
    }

    /** Display label for the currently selected profile. */
    val selectedLabel: String
        get() = allProfiles.firstOrNull { it.id == _selectedId }?.label ?: _selectedId

    /** Switch active profile. Ignored if [id] is not in [allProfiles]. */
    fun select(id: String) {
        if (allProfiles.any { it.id == id }) {
            _selectedId = id
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.putString(KEY_SELECTED_ID, id)
                ?.apply()
        }
    }

    private fun normalizeUserID(rawUserId: String): String = rawUserId.trim().lowercase()
}
