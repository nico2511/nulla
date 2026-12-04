/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import kotlin.math.roundToInt

/** Accent par fil appliqué aux marqueurs Rams tout en gardant le texte lisible. */
object ThreadSessionAccent {

    fun headerTodaySquare(accent: Int): Int = accent

    fun axisLine(accent: Int, night: Boolean): Int {
        val alpha = if (night) 0x66 else 0x55
        return (accent and 0x00FFFFFF) or (alpha shl 24)
    }

    fun outgoingNode(accent: Int): Int = accent

    fun incomingNode(accent: Int, night: Boolean): Int {
        val mix = if (night) 0.35f else 0.22f
        return blend(accent, Color.WHITE, mix)
    }

    fun outgoingRule(accent: Int): Int = accent

    fun sansReponseInk(accent: Int): Int = accent

    fun groupRule(accent: Int, night: Boolean): Int = axisLine(accent, night)

    private fun blend(a: Int, b: Int, t: Float): Int {
        val u = t.coerceIn(0f, 1f)
        fun ch(ai: Int, bi: Int) = (ai + (bi - ai) * u).roundToInt().coerceIn(0, 255)
        return Color.argb(
            255,
            ch(Color.red(a), Color.red(b)),
            ch(Color.green(a), Color.green(b)),
            ch(Color.blue(a), Color.blue(b)),
        )
    }
}