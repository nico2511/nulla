/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.graphics.Color
import androidx.core.content.ContextCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor

/** Encres séances lisibles (corps ≥ 7:1, méta ≥ 4,5:1 sur papier / graphite). */
object SessionThemeReadableColors {

    fun threadBackground(context: Context): Int =
        context.resolveThemeColor(android.R.attr.windowBackground)

    fun bodyInk(context: Context): Int = ThreadSessionMessageStyle.resolveBodyInk(context)

    fun metaInk(context: Context): Int {
        return if (isDark(context)) {
            Color.parseColor("#A8A6A2")
        } else {
            ContextCompat.getColor(context, R.color.thread_session_label)
        }
    }

    fun isDark(context: Context): Boolean {
        val bg = threadBackground(context)
        return (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
    }
}