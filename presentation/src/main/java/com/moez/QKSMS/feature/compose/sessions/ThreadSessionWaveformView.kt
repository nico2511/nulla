/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.View.MeasureSpec
import androidx.core.content.ContextCompat
import dev.octoshrimpy.quik.R

/** Forme d'onde déterministe (~40 barres 2dp) pour aperçu vocal séances. */
class ThreadSessionWaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var partSeed: Long = 0L
    var progressFraction: Float = 0.38f

    private val playedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.thread_session_node_out)
    }
    private val restPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.thread_session_rule)
    }

    private val targetBars = 40

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val density = resources.displayMetrics.density
        val minW = (120 * density).toInt()
        val w = MeasureSpec.getSize(widthMeasureSpec).coerceAtLeast(minW)
        val defaultH = (24 * density).toInt()
        val h = when (MeasureSpec.getMode(heightMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            MeasureSpec.AT_MOST -> MeasureSpec.getSize(heightMeasureSpec).coerceAtMost(defaultH)
            else -> defaultH
        }
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        val density = resources.displayMetrics.density
        val barW = 2f * density
        val gap = 1.2f * density
        val step = barW + gap
        val maxBars = ((width / step).toInt()).coerceIn(12, targetBars)
        val playedBars = (maxBars * progressFraction).toInt().coerceIn(0, maxBars)
        val usedWidth = maxBars * step - gap
        var x = (width - usedWidth) / 2f
        for (i in 0 until maxBars) {
            val ratio = pseudo(i, partSeed)
            val barH = (height * (0.2f + 0.8f * ratio)).coerceAtLeast(6f * density)
            val top = (height - barH) / 2f
            val paint = if (i < playedBars) playedPaint else restPaint
            canvas.drawRect(x, top, x + barW, top + barH, paint)
            x += step
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        invalidate()
    }

    private fun pseudo(index: Int, seed: Long): Float {
        var h = seed xor (index.toLong() * 2_654_435_761L)
        h = h xor (h ushr 16)
        h *= 0x7FEB352DL
        return ((h and 0xFF).toInt() / 255f)
    }
}