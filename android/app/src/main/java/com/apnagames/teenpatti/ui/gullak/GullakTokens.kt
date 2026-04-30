package com.apnagames.teenpatti.ui.gullak

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Design tokens for Gullak Break screen — matches the blue-gradient casino design.
 */
object GullakTokens {

    // ── Canvas ──────────────────────────────────────────────────────────────
    val screenPaddingHorizontal: Dp = 16.dp
    val screenPaddingVertical: Dp   = 14.dp
    val cardSpacingVertical: Dp     = 14.dp

    // ── Background (deep blue gradient) ─────────────────────────────────────
    val backgroundTop:    Color = Color(0xFF1A3EBF)
    val backgroundMid:    Color = Color(0xFF0D2E9A)
    val backgroundBottom: Color = Color(0xFF061870)

    // ── Gold / accent colours ────────────────────────────────────────────────
    val goldPrimary:       Color = Color(0xFFFFD700)
    val goldLight:         Color = Color(0xFFFFE566)
    val goldGlowStrong:    Color = Color(0x55FFD700)
    val goldGlowModerate:  Color = Color(0x30FFD700)
    val goldGlowMinimal:   Color = Color(0x18FFD700)

    // ── Tier name colours ───────────────────────────────────────────────────
    val goldNameColor:   Color = Color(0xFFFFD700)
    val silverNameColor: Color = Color(0xFF9FDBFF)   // light-blue/silver
    val bronzeNameColor: Color = Color(0xFFFF8C3C)   // warm orange

    // ── Header ──────────────────────────────────────────────────────────────
    val headerTitleColor:     Color = Color.White
    val countdownBadgeBg:     Color = Color(0xFF0B1F6B)
    val countdownBadgeBorder: Color = Color(0xFF3A5DC8)
    val countdownBadgeRadius: Dp    = 20.dp
    val countdownTextColor:   Color = Color.White

    // ── Overall progress bar ────────────────────────────────────────────────
    val overallProgressBg:         Color = Color(0xFF0A1A5C)
    val overallProgressTrackColor: Color = Color.White.copy(alpha = 0.2f)
    val overallProgressFillColor:  Color = Color(0xFF4CAF50)
    val overallProgressLabelColor: Color = Color.White
    val overallProgressSubColor:   Color = Color.White.copy(alpha = 0.7f)

    // ── Card layout ─────────────────────────────────────────────────────────
    val cardCornerRadius: Dp   = 16.dp
    val cardPadding:      Dp   = 14.dp
    val goldBorderWidth:  Dp   = 2.dp
    val tierBorderWidth:  Dp   = 1.5.dp

    // ── Card backgrounds ────────────────────────────────────────────────────
    val goldCardBgStart:    Color = Color(0xFF163899)
    val goldCardBgEnd:      Color = Color(0xFF0C2270)
    val silverCardBgStart:  Color = Color(0xFF163899)
    val silverCardBgEnd:    Color = Color(0xFF0C2270)
    val bronzeCardBgStart:  Color = Color(0xFF163899)
    val bronzeCardBgEnd:    Color = Color(0xFF0C2270)

    // ── Card border colours ─────────────────────────────────────────────────
    val goldBorderColor:   Color = Color(0xFFFFD700)
    val silverBorderColor: Color = Color(0xFF4A70D8)
    val bronzeBorderColor: Color = Color(0xFFB87333)

    // ── Glow elevation ──────────────────────────────────────────────────────
    val goldGlowElevation:   Dp = 16.dp
    val silverGlowElevation: Dp = 8.dp
    val bronzeGlowElevation: Dp = 6.dp

    // ── In-card progress bar ────────────────────────────────────────────────
    val cardProgressHeight:      Dp    = 14.dp
    val cardProgressFillColor:   Color = Color(0xFF4CAF50)
    val cardProgressTrackColor:  Color = Color.White.copy(alpha = 0.2f)
    val cardProgressCornerRadius: Dp   = 7.dp
    val cardProgressLabelColor:  Color = Color.White

    // ── Purchase-count badge (locked) ───────────────────────────────────────
    val lockedBadgeBg:     Color = Color(0xFFB0BEC5)
    val lockedBadgeText:   Color = Color(0xFF37474F)
    val lockedBadgeRadius: Dp    = 10.dp

    // ── CTA button ──────────────────────────────────────────────────────────
    val ctaButtonHeight:  Dp    = 46.dp
    val ctaButtonRadius:  Dp    = 23.dp
    val ctaGreenStart:    Color = Color(0xFF43A047)
    val ctaGreenEnd:      Color = Color(0xFF2E7D32)
    val ctaTextColor:     Color = Color.White
    val ctaPressedScale:  Float = 0.97f
    val ctaDisabledAlpha: Float = 0.45f

    // ── Reward amount label ─────────────────────────────────────────────────
    val rewardLabelColor:    Color = Color.White
    val rewardLabelBgColor:  Color = Color(0x99000000)
    val rewardLabelRadius:   Dp    = 8.dp
}
