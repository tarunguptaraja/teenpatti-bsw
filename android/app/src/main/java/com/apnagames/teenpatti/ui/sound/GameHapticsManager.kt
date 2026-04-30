package com.apnagames.teenpatti.ui.sound

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class GameHapticsManager(context: Context) {

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = run {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    @Volatile private var muted: Boolean = false
    @Volatile private var lastUrgentTickAtMs: Long = 0L

    fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    fun performTapPrimary() = vibratePredefinedOrFallback(
        predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else null,
        fallbackMs = 10L,
        amplitude = 80
    )

    fun performTapSecondary() = vibrateOneShot(8L, 60)

    fun performProfileOpen() = performTapSecondary()

    fun performUrgentTick() {
        val now = System.currentTimeMillis()
        if (now - lastUrgentTickAtMs < 700L) return
        lastUrgentTickAtMs = now
        vibratePredefinedOrFallback(
            predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else null,
            fallbackMs = 12L,
            amplitude = 90
        )
    }

    fun performDealImpact() = vibrateOneShot(7L, 55)

    fun performChipImpact() = vibratePredefinedOrFallback(
        predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_CLICK else null,
        fallbackMs = 14L,
        amplitude = 110
    )

    fun performPayoutImpact() = vibratePredefinedOrFallback(
        predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_HEAVY_CLICK else null,
        fallbackMs = 22L,
        amplitude = 170
    )

    fun performShowdownReveal() = vibrateOneShot(18L, 130)

    fun release() {
        // no-op; system vibrator is managed by platform
    }

    private fun vibratePredefinedOrFallback(predefined: Int?, fallbackMs: Long, amplitude: Int) {
        if (muted) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && predefined != null) {
                vib.vibrate(VibrationEffect.createPredefined(predefined))
            } else {
                vibrateOneShot(fallbackMs, amplitude)
            }
        } catch (_: Throwable) {
            // ignore on unsupported devices/emulators
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        if (muted) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(
                    VibrationEffect.createOneShot(
                        durationMs,
                        amplitude.coerceIn(1, 255)
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // ignore on unsupported devices/emulators
        }
    }
}

