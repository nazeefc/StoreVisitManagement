package com.example.storevisitmanagement.ui.util

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import kotlin.random.Random

class ConfettiView(context: Context) : View(context) {

    private class Particle(
        val startX: Float,
        val startY: Float,
        val averageVerticalVelocity: Float,
        val horizontalDrift: Float,
        val swayAmplitude: Float,
        val swayPhase: Float,
        val color: Int,
        val size: Float,
        val startRotation: Float,
        val rotationVelocity: Float,
        val isRect: Boolean,
        var x: Float = startX,
        var y: Float = startY,
        var rotation: Float = startRotation
    )

    private val particles = mutableListOf<Particle>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animator: ValueAnimator? = null

    private val colors = intArrayOf(
        Color.parseColor("#EC4899"), // Pink
        Color.parseColor("#8B5CF6"), // Purple
        Color.parseColor("#3B82F6"), // Blue
        Color.parseColor("#10B981"), // Emerald
        Color.parseColor("#F59E0B"), // Amber
        Color.parseColor("#EF4444")  // Red
    )

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (particles.isEmpty() && w > 0 && h > 0) {
            initParticles(w, h)
            startAnimationTimer()
        }
    }

    private fun initParticles(width: Int, height: Int) {
        repeat(PARTICLE_COUNT) {
            val size = Random.nextFloat() * 14f + 8f
            val startX = Random.nextFloat() * width
            val startY = -(Random.nextFloat() * height * 0.18f + size)
            val endY = height + height * 0.15f + size * 2f
            val distanceVariation = 0.95f + Random.nextFloat() * 0.1f
            val travelDistance = (endY - startY) * distanceVariation
            val averageVerticalVelocity = travelDistance / ANIMATION_DURATION_SECONDS

            particles.add(
                Particle(
                    startX = startX,
                    startY = startY,
                    averageVerticalVelocity = averageVerticalVelocity,
                    horizontalDrift = (Random.nextFloat() - 0.5f) * width * 0.06f,
                    swayAmplitude = Random.nextFloat() * 12f + 4f,
                    swayPhase = Random.nextFloat() * TWO_PI,
                    color = colors[Random.nextInt(colors.size)],
                    size = size,
                    startRotation = Random.nextFloat() * 360f,
                    rotationVelocity = (Random.nextFloat() - 0.5f) * 300f,
                    isRect = Random.nextBoolean()
                )
            )
        }
    }

    private fun startAnimationTimer() {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            detachSafely()
            return
        }

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ANIMATION_DURATION_MS
            interpolator = LinearInterpolator()
            addUpdateListener { animatorInstance ->
                val progress = animatorInstance.animatedFraction
                val elapsedSeconds = progress * ANIMATION_DURATION_SECONDS
                for (particle in particles) {
                    particle.x = particle.startX +
                        particle.horizontalDrift * progress +
                        (kotlin.math.sin(particle.swayPhase + progress * TWO_PI) -
                            kotlin.math.sin(particle.swayPhase)) * particle.swayAmplitude
                    particle.y = particle.startY +
                        particle.averageVerticalVelocity * elapsedSeconds * progress
                    particle.rotation = particle.startRotation +
                        particle.rotationVelocity * elapsedSeconds
                }
                invalidate()
                if (progress >= 1f) {
                    detachSafely()
                }
            }
            start()
        }
    }

    private fun detachSafely() {
        animator?.cancel()
        animator = null
        try {
            (parent as? ViewGroup)?.removeView(this)
        } catch (_: Exception) {}
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (p in particles) {
            canvas.save()
            canvas.translate(p.x, p.y)
            canvas.rotate(p.rotation)
            paint.color = p.color
            if (p.isRect) {
                canvas.drawRect(-p.size / 2f, -p.size / 3f, p.size / 2f, p.size / 3f, paint)
            } else {
                canvas.drawCircle(0f, 0f, p.size / 2f, paint)
            }
            canvas.restore()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
        animator = null
    }

    companion object {
        private const val PARTICLE_COUNT = 65
        private const val ANIMATION_DURATION_MS = 2_000L
        private const val ANIMATION_DURATION_SECONDS = 2f
        private const val TWO_PI = 6.2831855f

        fun show(rootView: ViewGroup) {
            try {
                // Prevent duplicate/overlapping overlays from accumulating
                for (i in rootView.childCount - 1 downTo 0) {
                    val child = rootView.getChildAt(i)
                    if (child is ConfettiView) {
                        rootView.removeView(child)
                    }
                }
                val confetti = ConfettiView(rootView.context)
                val params = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                rootView.addView(confetti, params)
            } catch (_: Exception) {}
        }
    }
}
