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

/** Liaison d'une rangée [thread_session_message_row] (hors layout Quik). */
object SessionMessageRowBinder {

    fun applyMarginTime(view: TextView, label: String) {
        val visible = label.isNotBlank()
        view.text = if (visible) label else ""
        // INVISIBLE (pas GONE) : garde 56dp pour que la colonne contenu reste à colL=241.
        view.visibility = if (visible) View.VISIBLE else View.INVISIBLE
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        view.setTextColor(SessionThemeReadableColors.metaInk(view.context))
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
        val padEnd = if (isOutgoing) {
            body.resources.getDimensionPixelSize(R.dimen.thread_session_outgoing_text_pad_end)
        } else {
            0
        }
        body.setPadding(0, 0, padEnd, 0)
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
        val quote = itemView.findViewById<android.widget.LinearLayout>(R.id.sessionQuote)
        quote.setVisible(show && !excerpt.isNullOrBlank())
        if (!show || excerpt.isNullOrBlank()) return
        quote.gravity = if (isOutgoing) {
            android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL
        } else {
            android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
        }
        val bar = itemView.findViewById<View>(R.id.sessionQuoteBar)
        val excerptView = itemView.findViewById<TextView>(R.id.sessionQuoteExcerpt)
        excerptView.text = excerpt
        excerptView.gravity = if (isOutgoing) android.view.Gravity.END else android.view.Gravity.START
        excerptView.setTextColor(SessionThemeReadableColors.metaInk(quote.context))
        excerptView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        bar.setVisible(isOutgoing)
    }

    fun bindAttachmentsVisible(itemView: View, visible: Boolean) {
        itemView.findViewById<View>(R.id.sessionAttachments).setVisible(visible)
    }

    fun sessionParts(itemView: View): RecyclerView =
        itemView.findViewById(R.id.sessionParts)

    fun detectedHost(itemView: View): View? = itemView.findViewById(R.id.sessionDetectedCardHost)

    private fun isDarkTheme(context: android.content.Context): Boolean {
        val bg = context.resolveThemeColor(android.R.attr.windowBackground)
        return (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
    }
}