/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.text.style.ReplacementSpan
import kotlin.math.ceil

/**
 * Jeton de code inline (bordure 1 dp, monospace) pour le fil séances.
 */
class SessionCodeTokenSpan(
    private val token: String,
    private val mono: Typeface?,
    private val chipBackground: Drawable,
    private val strokeColor: Int,
    density: Float,
) : ReplacementSpan() {

    private val hPad = (5f * density).toInt()
    private val vPad = (2f * density).toInt()

    override fun getSize(
        paint: Paint,
        text: CharSequence,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?,
    ): Int {
        val tp = TextPaint(paint)
        mono?.let { tp.typeface = it }
        val w = ceil(tp.measureText(token)).toInt()
        return w + hPad * 2
    }

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint,
    ) {
        val tp = TextPaint(paint)
        mono?.let { tp.typeface = it }
        val textW = ceil(tp.measureText(token)).toInt()
        val width = textW + hPad * 2
        val bounds = Rect(x.toInt(), top + vPad, x.toInt() + width, bottom - vPad)
        chipBackground.bounds = bounds
        chipBackground.draw(canvas)
        tp.strokeWidth = 1f
        tp.style = Paint.Style.STROKE
        tp.color = strokeColor
        canvas.drawRect(bounds, tp)
        tp.style = Paint.Style.FILL
        tp.color = paint.color
        canvas.drawText(token, x + hPad, y.toFloat(), tp)
    }
}