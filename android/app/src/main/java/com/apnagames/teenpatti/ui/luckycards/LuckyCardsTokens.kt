package com.apnagames.teenpatti.ui.luckycards

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Design tokens for Lucky Cards screen – green felt, premium casino. */
object LuckyCardsTokens {
    val screenPaddingH: Dp = 20.dp
    val screenPaddingV: Dp = 16.dp
    val cardSizeW: Dp = 100.dp
    val cardSizeH: Dp = 140.dp
    val cardFanSpacing: Dp = 12.dp
    val cornerRadius: Dp = 16.dp
    val buttonHeight: Dp = 52.dp
    val buttonRadius: Dp = 26.dp

    // Green felt
    val feltTop: Color = Color(0xFF1B5E20)
    val feltMid: Color = Color(0xFF2E7D32)
    val feltBottom: Color = Color(0xFF0D3D10)
    val feltGlow: Color = Color(0x18FFD54F)

    val goldPrimary: Color = Color(0xFFFFD54F)
    val goldDark: Color = Color(0xFFC9A227)
    val headerTitle: Color = goldPrimary
    val headerSubtitle: Color = Color.White.copy(alpha = 0.9f)
    val countdownBg: Color = Color(0x22FFD54F)
    val countdownBorder: Color = goldPrimary.copy(alpha = 0.5f)

    val claimButtonStart: Color = Color(0xFF2E7D32)
    val claimButtonEnd: Color = Color(0xFF1B5E20)
    val doubleButtonStart: Color = Color(0xFFE8C547)
    val doubleButtonEnd: Color = Color(0xFF8B6914)
    val buttonTextOnGreen: Color = Color.White
    val buttonTextOnGold: Color = Color(0xFF1A0E0E)

    val resultCardBg: Color = Color(0xFF1A2E1A)
    val resultCardBorder: Color = goldPrimary.copy(alpha = 0.4f)
    val rewardAmountColor: Color = Color(0xFFFFEB3B)
    val prizeRowBg: Color = Color(0x15FFFFFF)
}
