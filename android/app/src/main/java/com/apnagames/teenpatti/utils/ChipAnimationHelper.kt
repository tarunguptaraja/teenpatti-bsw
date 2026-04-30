package com.apnagames.teenpatti.utils

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Path
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import com.apnagames.teenpatti.R
import com.apnagames.teenpatti.ui.sound.GameSoundManager
import kotlin.random.Random

object ChipAnimationHelper {

    fun playCollectAnimationStraight(
        context: Context, startX: Float, startY: Float, endX: Float? = null, endY: Float? = null
    ) {
        val activity = context as? Activity ?: return
        val decorView = activity.window.decorView as? ViewGroup ?: return

        // Destination: Top-Right corner of the root parent View/Screen if not provided
        val targetEndX = endX ?: (decorView.width * 0.9).toFloat()
        val targetEndY = endY ?: 20f

        val chipResId = R.drawable.img_chip
        // Approx 8-10 temporary ImageViews
        val chipsCount = 10 //Random.nextInt(16, 20)

        val density = context.resources.displayMetrics.density
        val chipSize = (40 * density).toInt()

        for (i in 0 until chipsCount) {
            val iv = ImageView(context).apply {
                setImageResource(chipResId)
                layoutParams = ViewGroup.LayoutParams(chipSize, chipSize)
                // Center the image view on the origin coordinates
                x = startX - chipSize / 2f
                y = startY - chipSize / 2f
                translationZ = 100f * density // Make sure it's drawn on top
            }
            decorView.addView(iv)

            // Short and snappy (600ms - 800ms) with slight delay for particle flow effect
            val duration = 1000L //+ Random.nextInt(200)
            val delay = i * 80L

            // Random variance to target so they look like a scattering flow
            val varianceX = (Random.nextFloat() - 0.5f) * 100f
            val varianceY = (Random.nextFloat() - 0.5f) * 100f

            val targetX = targetEndX - chipSize / 2f //+ varianceX
            val targetY = targetEndY - chipSize / 2f //+ varianceY

            // Movement Coordinates
            val moveX = ObjectAnimator.ofFloat(iv, View.X, iv.x, targetX)
            val moveY = ObjectAnimator.ofFloat(iv, View.Y, iv.y, targetY)

            // Scale-down and alpha fade-out
            val scaleX = ObjectAnimator.ofFloat(iv, View.SCALE_X, 1f, 0.5f)
            val scaleY = ObjectAnimator.ofFloat(iv, View.SCALE_Y, 1f, 0.5f)
            val alpha = ObjectAnimator.ofFloat(iv, View.ALPHA, 1f, 0.4f)

            // Rotation for realism
            val rotation = ObjectAnimator.ofFloat(iv, View.ROTATION, 0f, Random.nextFloat() * 720f)

            AnimatorSet().apply {
                playTogether(moveX, moveY, scaleX, scaleY, alpha/*, rotation*/)
                this.duration = duration
                this.startDelay = delay
                interpolator = AccelerateDecelerateInterpolator()
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        // Automatically remove the views to prevent memory leaks
                        decorView.removeView(iv)
                    }
                })
                start()
            }
        }
    }

    fun playCollectAnimation(
        context: Context, startX: Float, startY: Float, endX: Float? = null, endY: Float? = null,
        soundManager: GameSoundManager
    ) {
        val activity = context as? Activity ?: return
        val decorView = activity.window.decorView as? ViewGroup ?: return

        // Play sound immediately when animation starts
        soundManager.playPokerChipsCollect()

        // Destination (Top-right by default)
        val targetEndX = endX ?: (decorView.width * 0.8).toFloat()
        val targetEndY = endY ?: (decorView.height * 0.04).toFloat()

        val chipResId = R.drawable.img_chip
        val chipsCount = 10

        val density = context.resources.displayMetrics.density
        val chipSize = (40 * density).toInt()

        for (i in 0 until chipsCount) {

            val iv = ImageView(context).apply {
                setImageResource(chipResId)
                layoutParams = ViewGroup.LayoutParams(chipSize, chipSize)

                // Start position (centered)
                x = startX - chipSize / 2f
                y = startY - chipSize / 2f

                translationZ = 100f * density
            }

            decorView.addView(iv)

            val duration = 900L

            // ✅ Single-line spacing
            val delay = i * 70L

            val targetX = targetEndX - chipSize / 2f
            val targetY = targetEndY - chipSize / 2f

            // ✅ Curved path (right tilt)
            val path = Path().apply {
                moveTo(iv.x, iv.y)

                val controlX = (startX + targetEndX) / 2f + 150f   // right bend
                val controlY = (startY + targetEndY) / 2f - 100f   // upward arc

                quadTo(controlX, controlY, targetX, targetY)
            }

            val move = ObjectAnimator.ofFloat(iv, View.X, View.Y, path)

            // Scale + fade for realism
            val scaleX = ObjectAnimator.ofFloat(iv, View.SCALE_X, 1f, 0.7f)
            val scaleY = ObjectAnimator.ofFloat(iv, View.SCALE_Y, 1f, 0.7f)
            val alpha = ObjectAnimator.ofFloat(iv, View.ALPHA, 1f, 0.6f)

            // Slight rotation for motion feel
            val rotation = ObjectAnimator.ofFloat(iv, View.ROTATION, -30f, 0f)

            AnimatorSet().apply {
                playTogether(move, scaleX, scaleY, alpha, rotation)
                this.duration = duration
                startDelay = delay
                interpolator = AccelerateDecelerateInterpolator()

                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        decorView.removeView(iv)
                    }
                })

                start()
            }
        }
    }
}
