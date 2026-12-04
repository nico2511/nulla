/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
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
        body.gravity = android.view.Gravity.START or android.view.Gravity.TOP
        body.minHeight = 0
        body.setPadding(0, 0, 0, 0)
        body.autoLinkMask = 0
        body.maxLines = Integer.MAX_VALUE
        body.isSingleLine = false
        body.setHorizontallyScrolling(false)
        body.ellipsize = null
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
        outgoingPaper: Boolean = true,
        outgoingPaperColor: Int? = null,
        incomingGroupRuleColor: Int? = null,
    ) {
        val rowRoot = itemView.findViewById<View>(R.id.sessionRowRoot)
        SessionRowLayoutMetrics.storeChromeOnRow(rowRoot, chrome, isOutgoing)
        applyMarginTime(itemView.findViewById(R.id.sessionMarginTime), chrome.marginLabel)
        val groupRule = itemView.findViewById<View>(R.id.sessionIncomingGroupRule)
        groupRule.setVisible(!isOutgoing && chrome.showIncomingGroupRule)
        incomingGroupRuleColor?.let { groupRule.setBackgroundColor(it) }
        val column = itemView.findViewById<View>(R.id.sessionContentColumn)
        val density = column.resources.displayMetrics.density
        val padH = (12f * density).toInt()
        val padV = (8f * density).toInt()
        if (isOutgoing && outgoingPaper) {
            column.setBackgroundColor(outgoingPaperColor ?: Color.parseColor("#E4E2DC"))
            column.setPadding(padH, padV, padH, padV)
        } else if (isOutgoing) {
            column.background = null
            column.setPadding(0, 0, 0, 0)
        } else {
            column.background = null
            column.setPadding(0, 0, 0, 0)
        }
    }

    fun bindAuthorLabel(itemView: View, label: CharSequence?, show: Boolean) {
        val view = itemView.findViewById<TextView>(R.id.sessionAuthorLabel) ?: return
        val visible = show && !label.isNullOrBlank()
        view.setVisible(visible)
        if (!visible) return
        view.text = label
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        view.setTextColor(Color.parseColor("#5C5C5C"))
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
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
        quote.gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
        val bar = itemView.findViewById<View>(R.id.sessionQuoteBar)
        val excerptView = itemView.findViewById<TextView>(R.id.sessionQuoteExcerpt)
        excerptView.text = excerpt
        excerptView.gravity = android.view.Gravity.START
        excerptView.setTextColor(SessionThemeReadableColors.metaInk(quote.context))
        excerptView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        bar.setVisible(isOutgoing)
    }

    fun bindAttachmentsVisible(itemView: View, visible: Boolean) {
        itemView.findViewById<View>(R.id.sessionAttachments).setVisible(visible)
    }

    /**
     * MMS photo seul sortant : colonne contenu visible (contraintes horizontales des PJ)
     * mais sans bulle papier ni texte fantôme.
     */
    fun bindAttachmentOnlyOutgoing(itemView: View, attachmentOnly: Boolean) {
        val column = itemView.findViewById<View>(R.id.sessionContentColumn) ?: return
        val attachments = itemView.findViewById<View>(R.id.sessionAttachments) ?: return
        val rowRoot = itemView.findViewById<ConstraintLayout>(R.id.sessionRowRoot) ?: return
        val gap = attachments.resources.getDimensionPixelSize(R.dimen.thread_session_attach_top_gap)
        val set = ConstraintSet()
        set.clone(rowRoot)
        set.connect(
            R.id.sessionAttachments,
            ConstraintSet.TOP,
            R.id.sessionContentColumn,
            ConstraintSet.BOTTOM,
            if (attachmentOnly) 0 else gap,
        )
        set.applyTo(rowRoot)
        if (attachmentOnly) {
            (attachments.layoutParams as? ConstraintLayout.LayoutParams)?.topMargin = 0
        }

        column.visibility = View.VISIBLE
        if (!attachmentOnly) {
            return
        }
        column.background = null
        column.setPadding(0, 0, 0, 0)
        itemView.findViewById<View>(R.id.sessionIncomingGroupRule).visibility = View.GONE
        itemView.findViewById<View>(R.id.sessionAuthorLabel).visibility = View.GONE
        itemView.findViewById<View>(R.id.sessionQuote).visibility = View.GONE
        itemView.findViewById<View>(R.id.sessionRowBody).visibility = View.GONE
    }

    fun sessionParts(itemView: View): RecyclerView =
        itemView.findViewById(R.id.sessionParts)

    fun detectedHost(itemView: View): View? = itemView.findViewById(R.id.sessionDetectedCardHost)

    private fun isDarkTheme(context: android.content.Context): Boolean {
        val bg = context.resolveThemeColor(android.R.attr.windowBackground)
        return (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
    }
}