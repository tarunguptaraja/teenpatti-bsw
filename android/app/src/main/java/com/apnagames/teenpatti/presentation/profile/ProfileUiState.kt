package com.apnagames.teenpatti.presentation.profile

import com.apnagames.teenpatti.data.MvpProfile

data class ReferralTimelineUi(
    val slotNumber: Int,
    val filled: Boolean = false,
    val friendTag: String = "",
    val friendUserId: String = "",
    val rewardChips: Long = 0L,
    val avatarId: Int = 0
)

data class ProfileUiState(
    /** Raw user ID (server JWT user or mock player_x). */
    val userId: String = "",
    /** Public player tag shown to users, e.g. "#A3F291BC". */
    val playerTag: String = "",
    /** Currently active player profile ID. */
    val selectedPlayerId: String = "player_a",
    /** Friendly label for the selected profile, e.g. "Player A". */
    val selectedPlayerLabel: String = "Player A",
    /** Full list of 10 MVP mock profiles. */
    val profiles: List<MvpProfile> = emptyList(),

    // ── Appearance ────────────────────────────────────────────────────────────
    /** 0-based index into bg1…bg5. */
    val selectedBgIndex: Int = 4,
    /** 0-based index into table1…table5. */
    val selectedTableIndex: Int = 4,
    /** Drawable res ID for the selected background — used for live previews. */
    val selectedBgResId: Int = 0,
    /** Drawable res ID for the selected table felt — used for live previews. */
    val selectedTableResId: Int = 0,
    /** Drawable res ID for the selected player's avatar. */
    val selectedAvatarResId: Int = 0,

    // ── Backend ───────────────────────────────────────────────────────────────
    /** Backend server URL (http://host:port). */
    val serverUrl: String = "",
    val isTestingConnection: Boolean = false,
    val connectionCheckOk: Boolean? = null,
    val connectionCheckMessage: String? = null,

    // ── Preferences ───────────────────────────────────────────────────────────
    /** Custom display name entered by the player (blank = use selectedPlayerLabel). */
    val displayName: String = "",
    /** Sound effects enabled. */
    val soundEnabled: Boolean = true,
    /** Haptic feedback enabled. */
    val hapticEnabled: Boolean = true,
    /** Push / local notifications enabled. */
    val notificationsEnabled: Boolean = true,
    /**
     * Active UI language code.
     * One of: "en" (English), "hi" (हिन्दी), "gu" (ગુજરાતી), "es" (Español), "ur" (اردو).
     */
    val language: String = "en",

    /** App version string, e.g. "1.0". */
    val appVersion: String = "1.0",

    // ── Server profile ────────────────────────────────────────────────────────
    /** Bio text from server profile (max 120 chars). */
    val bio: String = "",
    /** ISO 3166-1 alpha-2 country from server profile, e.g. "IN". */
    val country: String = "IN",
    /** Persona tier from server: BRONZE, SILVER, GOLD, DIAMOND. Empty = not loaded yet. */
    val personaType: String = "",
    /** Reward multiplier for this persona, e.g. 1.0, 1.5, 2.0. */
    val personaRewardMultiplier: Double = 1.0,

    // ── Referral & earn ──────────────────────────────────────────────────────
    val referralLoading: Boolean = false,
    val referralError: String? = null,
    val referralEnabled: Boolean = true,
    val referralCode: String = "",
    val referralRewardPerFriendChips: Long = 0L,
    val referralStageSize: Int = 5,
    val referralTotalReferrals: Int = 0,
    val referralCurrentStage: Int = 1,
    val referralCurrentStageProgress: Int = 0,
    val referralCurrentStageStart: Int = 1,
    val referralCurrentStageEnd: Int = 5,
    val referralTimeline: List<ReferralTimelineUi> = emptyList(),
    val toastMessage: String? = null
)
