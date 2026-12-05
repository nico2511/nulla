/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.FloatPropertyCompat
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import kotlin.math.roundToInt

internal class CameraPillSpringMorph(
    private val hostView: View,
    private val onUpdate: (IslandFrame, Float, Float) -> Unit,
    private val onEnd: (IslandFrame) -> Unit,
) {
    private var left = 0f
    private var top = 0f
    private var width = 1f
    private var height = 1f
    private var radius = 0f
    private var scaleY = 1f
    private var contentReveal = 1f

    private val widthAnim = springChannel("width") { width = it; emit() }
    private val heightAnim = springChannel("height") { height = it; emit() }
    private val leftAnim = springChannel("left") { left = it; emit() }
    private val topAnim = springChannel("top") { top = it; emit() }
    private val radiusAnim = springChannel("radius") { radius = it; emit() }
    private val scaleYAnim = springChannel("scaleY") { scaleY = it; emit() }
    private val contentAnim = springChannel("content") { contentReveal = it.coerceIn(0f, 1f); emit() }

    private val springs = listOf(widthAnim, heightAnim, leftAnim, topAnim, radiusAnim, scaleYAnim, contentAnim)

    fun cancel() {
        springs.forEach { it.cancel() }
    }

    fun isRunning(): Boolean = springs.any { it.isRunning }

    fun snapTo(frame: IslandFrame) {
        cancel()
        setFrame(frame)
        scaleY = 1f
        contentReveal = 1f
        emit()
    }

    fun animateTo(
        from: IslandFrame,
        to: IslandFrame,
        expand: Boolean,
        slow: Boolean,
        animatorScaleZero: Boolean,
    ) {
        cancel()
        setFrame(from)
        scaleY = if (expand) 0.96f else 1f
        contentReveal = if (expand) 0f else 1f
        emit()
        if (animatorScaleZero) {
            snapTo(to)
            onEnd(to)
            return
        }
        configureSprings(expand, slow)
        startFromCurrent(to, expand)
        widthAnim.addEndListener(endListener)
    }

    fun retarget(to: IslandFrame, expand: Boolean, slow: Boolean) {
        configureSprings(expand, slow)
        startFromCurrent(to, expand)
    }

    fun applySquish(hostView: View) {
        hostView.scaleY = scaleY
        hostView.pivotY = hostView.height / 2f
    }

    internal fun doAnimationFrame(frameTimeNanos: Long) {
        springs.filter { it.isRunning }.forEach { it.doAnimationFrame(frameTimeNanos) }
    }

    private val endListener = DynamicAnimation.OnAnimationEndListener { animation, canceled, _, _ ->
        if (canceled) return@OnAnimationEndListener
        if (springs.any { it !== animation && it.isRunning }) return@OnAnimationEndListener
        onEnd(currentFrame())
    }

    private fun startFromCurrent(to: IslandFrame, expand: Boolean) {
        leftAnim.setStartValue(left)
        topAnim.setStartValue(top)
        widthAnim.setStartValue(width)
        heightAnim.setStartValue(height)
        radiusAnim.setStartValue(radius)
        scaleYAnim.setStartValue(scaleY)
        if (expand) {
            contentAnim.setStartValue(0f)
        } else {
            contentAnim.setStartValue(contentReveal)
        }
        leftAnim.animateToFinalPosition(to.left.toFloat())
        topAnim.animateToFinalPosition(to.top.toFloat())
        widthAnim.animateToFinalPosition(to.width.toFloat())
        heightAnim.animateToFinalPosition(to.height.toFloat())
        radiusAnim.animateToFinalPosition(to.cornerRadiusPx)
        scaleYAnim.animateToFinalPosition(1f)
        contentAnim.animateToFinalPosition(1f)
    }

    private fun configureSprings(expand: Boolean, slow: Boolean) {
        val stiffness = (if (expand) 450f else 520f) / (if (slow) 25f else 1f)
        val damping = if (expand) 0.72f else 0.88f
        springs.forEach {
            it.spring.stiffness = stiffness
            it.spring.dampingRatio = damping
        }
        scaleYAnim.spring.dampingRatio = 0.68f
        contentAnim.spring.stiffness = stiffness * 1.1f
        contentAnim.spring.dampingRatio = damping
    }

    private fun setFrame(frame: IslandFrame) {
        left = frame.left.toFloat()
        top = frame.top.toFloat()
        width = frame.width.toFloat()
        height = frame.height.toFloat()
        radius = frame.cornerRadiusPx
    }

    private fun currentFrame(): IslandFrame = IslandFrame(
        left = left.roundToInt(),
        top = top.roundToInt(),
        width = width.roundToInt().coerceAtLeast(1),
        height = height.roundToInt().coerceAtLeast(1),
        cornerRadiusPx = radius,
    )

    private fun emit() {
        onUpdate(currentFrame(), contentReveal, scaleY)
    }

    private fun springChannel(
        name: String,
        setter: (Float) -> Unit,
    ): SpringAnimation {
        return SpringAnimation(hostView, object : FloatPropertyCompat<View>(name) {
            override fun getValue(obj: View?): Float = when (name) {
                "width" -> width
                "height" -> height
                "left" -> left
                "top" -> top
                "radius" -> radius
                "scaleY" -> scaleY
                "content" -> contentReveal
                else -> 0f
            }

            override fun setValue(obj: View?, value: Float) {
                setter(value)
            }
        }).apply {
            spring = SpringForce().apply {
                dampingRatio = SpringForce.DAMPING_RATIO_NO_BOUNCY
                stiffness = 450f
            }
            minimumVisibleChange = 0.5f
        }
    }
}