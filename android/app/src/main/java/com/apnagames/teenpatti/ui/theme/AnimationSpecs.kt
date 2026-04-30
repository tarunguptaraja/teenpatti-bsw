package com.apnagames.teenpatti.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
/**
 * Shared animation timing and easing for premium AAA feel.
 * Consistent easing app-wide; predictable durations.
 */
object AnimationSpecs {
    /** ~120ms for micro feedback (counters, labels). */
    const val durationMicro: Int = 120

    /** ~280ms for button/action feedback and card exit. */
    const val durationAction: Int = 280

    /** ~180ms for card flip reveal. */
    const val durationCardFlip: Int = 180

    /** ~800ms for dramatic moments (confetti, win). */
    const val durationDramatic: Int = 800

    /** Long loop for ambient idle (felt, chip rotation). */
    const val durationIdleLoop: Int = 12_000

    /** ~140ms for pot pulse on bet arrival (up and down). */
    const val durationPotPulse: Int = 140

    /** ~170ms for winner pot pulse — rise. */
    const val durationPotPulseWinUp: Int = 170

    /** ~190ms for winner pot pulse — settle back. */
    const val durationPotPulseWinDown: Int = 190

    /** ~260ms for card fan spread reveal. */
    const val durationCardFanSpread: Int = 260

    /** Primary easing for most animations. */
    val standardEasing = FastOutSlowInEasing

    /** For exits / pull-back. */
    val exitEasing = LinearOutSlowInEasing
}
