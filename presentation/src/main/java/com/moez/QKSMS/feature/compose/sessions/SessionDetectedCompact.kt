/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.TextView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

object SessionDetectedCompact {

    fun bind(host: View, card: ThreadCard, subtitleRes: Int = R.string.thread_detected_on_device) {
        host.findViewById<TextView>(R.id.sessionDetectedTitle).text = card.timeLabel
        host.findViewById<TextView>(R.id.sessionDetectedSubtitle).text =
            host.context.getString(subtitleRes)
    }
}