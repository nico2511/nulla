/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.view.View
import android.widget.TextView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor

object ThreadSessionAudioPreview {

    fun bindSessionPlaceholders(view: View, duration: String = "0:42", partSeed: Long = 0L) {
        view.findViewById<android.widget.ImageView>(R.id.playPause)?.apply {
            setBackgroundResource(R.drawable.thread_session_audio_play_bg)
            setColorFilter(Color.WHITE)
        }
        view.findViewById<TextView>(R.id.duration)?.text = duration
        view.findViewById<ThreadSessionWaveformView>(R.id.waveform)?.apply {
            this.partSeed = partSeed
            progressFraction = 0.38f
            requestLayout()
            invalidate()
        }
        applyCardTheme(view)
    }

    fun applyCardTheme(view: View) {
        val bg = view.context.resolveThemeColor(android.R.attr.windowBackground)
        val dark = (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
        view.setBackgroundResource(
            if (dark) R.drawable.thread_session_audio_card_graphite
            else R.drawable.thread_session_audio_card,
        )
    }
}