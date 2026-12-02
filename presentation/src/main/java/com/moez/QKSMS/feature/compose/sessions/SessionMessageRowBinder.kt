/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.util.extensions.withAlpha
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding

/** Liaison d'une rangée [thread_session_message_row] (hors layout Quik). */
object SessionMessageRowBinder {

    fun applyMarginTime(view: TextView, label: String) {
        view.text = label
        val visible = label.isNotBlank()
        view.setVisible(visible)
        if (!visible) return
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        view.setTextColor(view.context.getColor(R.color.thread_session_label))
        ResourcesCompat.getFont(view.context, R.font.space_mono)?.let { view.typeface = it }
    }

    fun styleBody(body: TextView, isOutgoing: Boolean) {
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        body.setLineSpacing(0f, 1.35f)
        body.gravity = if (isOutgoing) {
            android.view.Gravity.END or android.view.Gravity.TOP
        } else {
            android.view.Gravity.START or android.view.Gravity.TOP
        }
        body.minHeight = 0
        body.setPadding(0, 0, 0, 0)
        val dark = isDarkTheme(body.context)
        val color = when {
            isOutgoing -> ThreadSessionMessageStyle.resolveBodyInk(body.context)
            dark -> Color.parseColor("#E8E6E3")
            else -> body.context.getColor(R.color.thread_session_body)
        }
        body.setTextColor(color)
        body.alpha = 1f
    }

    fun bindChromeShell(
        itemView: View,
        chrome: ThreadSessionEngine.MessageChrome,
        isOutgoing: Boolean,
    ) {
        val rowRoot = itemView.findViewById<View>(R.id.sessionRowRoot)
        SessionRowLayoutMetrics.storeChromeOnRow(rowRoot, chrome, isOutgoing)
        applyMarginTime(itemView.findViewById(R.id.sessionMarginTime), chrome.marginLabel)
        itemView.findViewById<View>(R.id.sessionIncomingGroupRule)
            .setVisible(!isOutgoing && chrome.showIncomingGroupRule)
    }

    fun bindQuote(
        itemView: View,
        show: Boolean,
        excerpt: CharSequence?,
        isOutgoing: Boolean,
    ) {
        val quote = itemView.findViewById<View>(R.id.sessionQuote)
        quote.setVisible(show && !excerpt.isNullOrBlank())
        if (!show || excerpt.isNullOrBlank()) return
        val excerptView = itemView.findViewById<TextView>(R.id.sessionQuoteExcerpt)
        excerptView.text = excerpt
        val ink = if (isOutgoing) {
            ThreadSessionMessageStyle.resolveBodyInk(quote.context)
        } else {
            quote.context.resolveThemeColor(android.R.attr.textColorPrimary)
        }
        excerptView.setTextColor(if (isOutgoing) ink.withAlpha(0xB3.toInt()) else quote.context.getColor(R.color.quoteExcerpt))
    }

    fun bindAttachmentsVisible(itemView: View, visible: Boolean) {
        itemView.findViewById<View>(R.id.sessionAttachments).setVisible(visible)
    }

    fun sessionParts(itemView: View): RecyclerView =
        itemView.findViewById(R.id.sessionParts)

    fun detectedBinding(itemView: View): ThreadDetectedCardRamsBinding? {
        val host = itemView.findViewById<View>(R.id.sessionDetectedCardHost) ?: return null
        return ThreadDetectedCardRamsBinding.bind(host)
    }

    private fun isDarkTheme(context: android.content.Context): Boolean {
        val bg = context.resolveThemeColor(android.R.attr.windowBackground)
        return (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
    }
}