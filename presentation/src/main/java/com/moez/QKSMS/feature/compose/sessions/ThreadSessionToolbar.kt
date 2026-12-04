/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.util.TypedValue
import android.widget.TextView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.widget.AvatarView
import dev.octoshrimpy.quik.util.textColorOnAccent

object ThreadSessionToolbar {

    fun applySessionsChrome(
        avatar: AvatarView,
        title: TextView,
        subtitle: TextView,
        displayName: String,
        sessionsSubtitle: String,
        initials: String = displayName.take(2).uppercase(),
        accent: Int? = null,
    ) {
        val ctx = avatar.context
        val avatarFill = accent ?: ctx.getColor(R.color.thread_session_toolbar_avatar)
        avatar.setVisible(true)
        val size = 40.dpToPx(ctx)
        avatar.layoutParams = avatar.layoutParams.apply {
            width = size
            height = size
        }
        avatar.setBackgroundResource(R.drawable.rams_compose_attach)
        avatar.setBackgroundTint(avatarFill)
        avatar.findViewById<TextView>(R.id.initial)?.apply {
            text = initials
            setTextColor(textColorOnAccent(avatarFill))
            visibility = android.view.View.VISIBLE
        }
        avatar.findViewById<android.view.View>(R.id.icon)?.visibility = android.view.View.GONE
        title.text = displayName
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        subtitle.setVisible(true)
        subtitle.text = sessionsSubtitle
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        subtitle.setTextColor(ctx.getColor(R.color.thread_session_label))
    }
}