/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.feature.compose.DetectedClipboard
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

object SessionDetectedCompact {

    fun bind(host: View, card: ThreadCard, accent: Int = ContextCompat.getColor(host.context, R.color.tools_theme)) {
        val title = host.findViewById<TextView>(R.id.sessionDetectedTitle)
        title.text = card.timeLabel
        val subtitle = host.findViewById<TextView>(R.id.sessionDetectedSubtitle)
        subtitle.text = card.title
        subtitle.visibility =
            if (card.title.isBlank()) View.GONE else View.VISIBLE
        val copyPayload = card.entity.copyPayload
        val isOtp = card.entity.kind == Kind.OTP || card.entity.kind == Kind.DIGICODE
        val action = host.findViewById<TextView>(R.id.sessionDetectedAdd)
        if (isOtp) {
            host.findViewById<View>(R.id.sessionDetectedAccentBar)?.setBackgroundTint(accent)
            host.findViewById<ImageView>(R.id.sessionDetectedIcon)?.apply {
                setImageResource(R.drawable.ic_content_copy_black_24dp)
                setColorFilter(accent)
            }
            action.setVisible(false)
            val tapCopy = View.OnClickListener { DetectedClipboard.copyOtpCode(host.context, copyPayload) }
            host.setOnClickListener(tapCopy)
            title.setOnClickListener(null)
            subtitle.setOnClickListener(null)
            action.setOnClickListener(null)
        } else {
            action.setVisible(true)
            action.text = host.context.getString(R.string.thread_detected_add)
            action.setOnClickListener(null)
            host.isClickable = false
            host.isFocusable = false
            host.foreground = null
            host.setOnClickListener(null)
            title.setOnClickListener(null)
        }
    }
}