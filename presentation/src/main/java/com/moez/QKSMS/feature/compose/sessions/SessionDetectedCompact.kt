/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.TextView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

object SessionDetectedCompact {

    fun bind(host: View, card: ThreadCard) {
        host.findViewById<TextView>(R.id.sessionDetectedTitle).text = card.timeLabel
        val subtitle = host.findViewById<TextView>(R.id.sessionDetectedSubtitle)
        subtitle.text = card.title
        subtitle.visibility =
            if (card.title.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
}