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
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.TapAction
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

object SessionDetectedCompact {

    fun bind(
        host: View,
        card: ThreadCard,
        accent: Int = ContextCompat.getColor(host.context, R.color.tools_theme),
        onAction: (TapAction, ThreadCard, String) -> Unit = { _, _, _ -> },
    ) {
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
            val actions = OnDeviceDetectionEngine.cardActions(card.entity)
            val primary = actions.firstOrNull { it.highlight } ?: actions.firstOrNull()
            if (primary == null) {
                action.setVisible(false)
                action.setOnClickListener(null)
                host.isClickable = false
                host.isFocusable = false
                host.foreground = null
                host.setOnClickListener(null)
                title.setOnClickListener(null)
                return
            }
            action.setVisible(true)
            action.text = DetectedCardActionLabels.compactButtonText(host.context, primary.labelResKey)
            action.isClickable = true
            action.isFocusable = true
            action.setOnClickListener { onAction(primary.action, card, primary.payload) }
            host.findViewById<View>(R.id.sessionDetectedAccentBar)?.setBackgroundTint(accent)
            host.findViewById<ImageView>(R.id.sessionDetectedIcon)?.apply {
                val icon = when (card.entity.kind) {
                    Kind.PHONE -> R.drawable.ic_call_white_24dp
                    else -> R.drawable.ic_event_black_24dp
                }
                setImageResource(icon)
                setColorFilter(accent)
            }
            host.isClickable = false
            host.isFocusable = false
            host.foreground = null
            host.setOnClickListener(null)
            title.setOnClickListener(null)
            subtitle.setOnClickListener(null)
        }
    }
}