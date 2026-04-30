package com.apnagames.teenpatti.presentation.profile

sealed interface ProfileUiAction {
    // ── Identity ──────────────────────────────────────────────────────────────
    /** Switch the active online identity (PlayerA–PlayerJ). */
    data class SelectPlayer(val playerId: String) : ProfileUiAction
    /** Save a custom display name. */
    data class SetDisplayName(val name: String) : ProfileUiAction

    // ── Appearance ────────────────────────────────────────────────────────────
    /** Change the table background theme (0-based index into bg1…bg5). */
    data class SetBackgroundTheme(val index: Int) : ProfileUiAction
    /** Change the table felt/cloth theme (0-based index into table1…table5). */
    data class SetTableTheme(val index: Int) : ProfileUiAction

    // ── Backend ───────────────────────────────────────────────────────────────
    /** Save a new backend server URL. */
    data class SetServerUrl(val url: String) : ProfileUiAction
    /** Ping the current server URL to check connectivity. */
    data object TestServerConnection : ProfileUiAction

    // ── Preferences ───────────────────────────────────────────────────────────
    /** Toggle game sound effects. */
    data class SetSound(val enabled: Boolean) : ProfileUiAction
    /** Toggle haptic (vibration) feedback. */
    data class SetHaptic(val enabled: Boolean) : ProfileUiAction
    /** Toggle push / local notifications. */
    data class SetNotifications(val enabled: Boolean) : ProfileUiAction
    /**
     * Switch the UI language.
     * [code] is one of: "en", "hi", "gu", "es", "ur".
     */
    data class SetLanguage(val code: String) : ProfileUiAction

    // ── Referral ─────────────────────────────────────────────────────────────
    data object RefreshReferral : ProfileUiAction
    data object ConsumeToast : ProfileUiAction
}
