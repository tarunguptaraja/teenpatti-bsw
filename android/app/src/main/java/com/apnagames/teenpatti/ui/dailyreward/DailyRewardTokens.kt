package com.apnagames.teenpatti.ui.dailyreward

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Design tokens for the Daily Rewards screen (portrait 1080x1920, premium casino aesthetic).
 */
object DailyRewardTokens {

    // ── Spacing ─────────────────────────────────────────────────────────────
    val screenMarginHorizontal: Dp = 24.dp
    val cardSpacingVertical: Dp = 16.dp
    val headerPaddingVertical: Dp = 16.dp
    val headerPaddingHorizontal: Dp = 24.dp
    val contentPaddingVertical: Dp = 12.dp
    val cardPaddingInternal: Dp = 24.dp

    // ── Radii ────────────────────────────────────────────────────────────────
    val cardCornerRadius: Dp = 24.dp
    val buttonCornerRadius: Dp = 24.dp
    val streakBadgeCornerRadius: Dp = 20.dp

    // ── Card dimensions ─────────────────────────────────────────────────────
    val cardHeightDefault: Dp = 200.dp
    val cardHeightPremium: Dp = 240.dp
    val collectButtonHeight: Dp = 48.dp
    val rewardArtworkSize: Dp = 72.dp
    val rewardArtworkSizePremium: Dp = 88.dp

    // ── Elevation / shadow ───────────────────────────────────────────────────
    val cardShadowElevation: Dp = 16.dp
    val cardGlowElevation: Dp = 24.dp

    // ── Scale ───────────────────────────────────────────────────────────────
    val activeCardScale: Float = 1.02f

    // ── Colors: background (deep maroon gradient) ───────────────────────────
    val backgroundTop: Color = Color(0xFF3D1520)
    val backgroundMid: Color = Color(0xFF2A0E18)
    val backgroundBottom: Color = Color(0xFF1A080C)

    // ── Colors: gold accents ───────────────────────────────────────────────
    val goldPrimary: Color = Color(0xFFD4AF37)
    val goldLight: Color = Color(0xFFFFD54F)
    val goldGlow: Color = Color(0x55FFD54F)
    val goldGradientStart: Color = Color(0xFFE8C547)
    val goldGradientMid: Color = Color(0xFFC9A227)
    val goldGradientEnd: Color = Color(0xFF8B6914)

    // ── Colors: card variants ────────────────────────────────────────────────
    val cardActiveGradientStart: Color = Color(0xFFE8C547)
    val cardActiveGradientMid: Color = Color(0xFFC9A227)
    val cardActiveGradientEnd: Color = Color(0xFF6B5510)

    val cardLockedBackgroundStart: Color = Color(0xFF2E1218)
    val cardLockedBackgroundEnd: Color = Color(0xFF1A080D)

    val cardClaimedBackgroundStart: Color = Color(0xFF3A3A3A)
    val cardClaimedBackgroundEnd: Color = Color(0xFF252525)

    val collectButtonBackground: Color = Color(0xFFFFD54F)
    val collectButtonContent: Color = Color(0xFF1A0E0E)

    // ── Premium (Day 7) ─────────────────────────────────────────────────────
    val premiumChestGlow: Color = Color(0x28FFD54F)

    // ── Reward confirmation popup (centered modal, portrait 1080x1920) ──────
    val popupCornerRadius: Dp = 28.dp
    val popupBorderWidth: Dp = 1.5.dp
    val popupShadowElevation: Dp = 24.dp
    val popupPaddingHorizontal: Dp = 32.dp
    val popupPaddingVertical: Dp = 28.dp
    val popupContentSpacing: Dp = 16.dp
    val popupButtonHeight: Dp = 48.dp
    val popupChipStackSize: Dp = 120.dp
    val popupChipGlowRadius: Dp = 40.dp
    val popupScaleInStart: Float = 0.9f
    val popupScaleInEnd: Float = 1f
    val popupDimAlpha: Float = 0.72f

    // Popup container
    val popupBackgroundStart: Color = Color(0xFF1A0D12)
    val popupBackgroundEnd: Color = Color(0xFF0D0608)
    val popupBorderGold: Color = Color(0xFFD4AF37)
    val popupShadowColor: Color = Color(0x40000000)
    val popupGoldGlow: Color = Color(0x22FFD54F)

    // Popup content
    val popupTitleGold: Color = Color(0xFFFFD54F)
    val popupChipIconRed: Color = Color(0xFFC62828)
    val popupAmountText: Color = Color(0xFFFFEB3B)
    val popupStreakText: Color = Color(0xFFB0BEC5)

    // Primary button (Continue) — green gradient
    val popupButtonGreenStart: Color = Color(0xFF2E7D32)
    val popupButtonGreenEnd: Color = Color(0xFF1B5E20)
    val popupButtonGreenText: Color = Color.White

    // Upsell primary (Watch & Get X)
    val popupUpsellPrimaryStart: Color = Color(0xFFE8C547)
    val popupUpsellPrimaryEnd: Color = Color(0xFF8B6914)
    val popupUpsellPrimaryText: Color = Color(0xFF1A0E0E)
}
