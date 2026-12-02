/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.text.SpannableString
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import dev.octoshrimpy.quik.R
import androidx.core.content.res.ResourcesCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding

object ThreadSessionMessageStyle {

    private const val BODY_TEXT_SP = 16f
    private const val MARGIN_TIME_SP = 12f

    fun applyIncoming(binding: MessageListItemInBinding, chrome: ThreadSessionEngine.MessageChrome, accent: Int) {
        binding.dayBand.setVisible(false)
        styleMarginTime(binding.timestamp, chrome.marginLabel)
        binding.sessionAxisGutter.setVisible(true)
        binding.sessionAxisStem.setVisible(false)
        binding.sessionIncomingGroupRule.setVisible(chrome.showIncomingGroupRule)
        binding.sessionAxisNode.setVisible(chrome.showAxisNode)
        if (chrome.showAxisNode) {
            applyAxisNode(binding.sessionAxisNode, chrome.axisIsMe)
        }
        collapsePhantomChrome(binding)
        hideDeliveryDots(binding.meter1, binding.meter2, binding.meter3, binding.status)
        binding.bubble.setBackgroundColor(Color.TRANSPARENT)
        binding.body.apply {
            layoutParams = layoutParams.apply { width = android.view.ViewGroup.LayoutParams.MATCH_PARENT }
            styleBodyText(this)
            alpha = 1f
            setPadding(0, 0, 0, 0)
            setVisible(true)
        }
        binding.mmsAccentRail.setVisible(false)
        placeMmsPartsBelowBody(binding.mmsPartsRow, binding.bubble)
        widenSessionParts(binding.mmsPartsRow, binding.parts)
        binding.mmsCaption.updateLayoutParams<LinearLayout.LayoutParams> {
            marginStart = 0
            topMargin = (4 * binding.root.resources.displayMetrics.density).toInt()
        }
        binding.root.findViewById<View>(R.id.timestamp)?.parent?.let { row ->
            (row as? android.widget.LinearLayout)?.gravity = android.view.Gravity.TOP
        }
        binding.timestamp.gravity = android.view.Gravity.END or android.view.Gravity.TOP
    }

    fun applyOutgoing(binding: MessageListItemOutBinding, chrome: ThreadSessionEngine.MessageChrome) {
        binding.dayBand.setVisible(false)
        styleMarginTime(binding.timestamp, chrome.marginLabel)
        binding.sessionAxisGutter.setVisible(true)
        binding.sessionAxisStem.setVisible(false)
        binding.sessionAxisNode.setVisible(chrome.showAxisNode)
        if (chrome.showAxisNode) {
            applyAxisNode(binding.sessionAxisNode, isMe = true)
        }
        collapsePhantomChromeOut(binding)
        binding.sessionOutgoingRow.setVisible(true)
        binding.sessionOutgoingRule.setVisible(chrome.showOutgoingRule)
        binding.sessionOutgoingShortDash.setVisible(chrome.showOutgoingShortDash)
        binding.bodyBox.getChildAt(0)?.setVisible(false)
        hideDeliveryDots(binding.meter1, binding.meter2, binding.meter3, binding.status)
        binding.bubble.setBackgroundColor(Color.TRANSPARENT)
        binding.body.apply {
            styleBodyText(this)
            gravity = android.view.Gravity.START or android.view.Gravity.TOP
            minHeight = 0
            alpha = 1f
            setPadding(0, 0, 0, 0)
            setVisible(true)
        }
        widenSessionParts(binding.mmsPartsRow, binding.parts)
        binding.mmsCaption.updateLayoutParams<LinearLayout.LayoutParams> {
            marginStart = 0
            topMargin = (4 * binding.root.resources.displayMetrics.density).toInt()
        }
        binding.root.findViewById<View>(R.id.timestamp)?.parent?.let { row ->
            (row as? android.widget.LinearLayout)?.gravity = android.view.Gravity.TOP
        }
        binding.timestamp.gravity = android.view.Gravity.END or android.view.Gravity.TOP
    }

    fun applyInlineCodeToken(body: TextView, fullText: String, token: String) {
        val start = fullText.indexOf(token)
        if (start < 0) {
            body.text = fullText
            return
        }
        val span = SpannableString(fullText)
        val mono = ResourcesCompat.getFont(body.context, R.font.space_mono)
        val chip = ContextCompat.getDrawable(body.context, R.drawable.thread_session_code_chip)!!
        val border = body.context.getColor(R.color.thread_session_node_out)
        span.setSpan(
            SessionCodeTokenSpan(token, mono, chip, border, body.resources.displayMetrics.density),
            start,
            start + token.length,
            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        body.text = span
    }

    private fun collapsePhantomChrome(binding: MessageListItemInBinding) {
        binding.avatar.setVisible(false)
        binding.identity.setVisible(false)
        binding.sim.setVisible(false)
        binding.simIndex.setVisible(false)
        binding.quote.setVisible(false)
        binding.reactions.setVisible(false)
        binding.mmsPartsRow.setVisible(false)
        binding.mmsCaption.setVisible(false)
    }

    private fun collapsePhantomChromeOut(binding: MessageListItemOutBinding) {
        binding.sim.setVisible(false)
        binding.simIndex.setVisible(false)
        binding.reactions.setVisible(false)
        binding.mmsPartsRow.setVisible(false)
        binding.mmsCaption.setVisible(false)
    }

    private fun placeMmsPartsBelowBody(mmsPartsRow: LinearLayout, bubble: View) {
        val bubbleLp = bubble.layoutParams as? RelativeLayout.LayoutParams ?: return
        bubbleLp.removeRule(RelativeLayout.BELOW)
        bubbleLp.addRule(RelativeLayout.ALIGN_PARENT_TOP)
        bubbleLp.topMargin = 0
        bubble.layoutParams = bubbleLp

        val lp = mmsPartsRow.layoutParams as? RelativeLayout.LayoutParams ?: return
        lp.removeRule(RelativeLayout.ALIGN_PARENT_TOP)
        lp.addRule(RelativeLayout.BELOW, bubble.id)
        lp.addRule(RelativeLayout.ALIGN_PARENT_START)
        lp.topMargin = (4 * mmsPartsRow.resources.displayMetrics.density).toInt()
        mmsPartsRow.layoutParams = lp
    }

    private fun widenSessionParts(mmsPartsRow: LinearLayout, parts: View) {
        mmsPartsRow.orientation = LinearLayout.VERTICAL
        val rowLp = mmsPartsRow.layoutParams
        if (rowLp is RelativeLayout.LayoutParams) {
            rowLp.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
            rowLp.addRule(RelativeLayout.ALIGN_PARENT_END)
            mmsPartsRow.layoutParams = rowLp
        } else {
            rowLp.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
            mmsPartsRow.layoutParams = rowLp
        }
        parts.layoutParams = LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        val res = parts.resources
        val dm = res.displayMetrics
        val margin = res.getDimension(R.dimen.thread_session_margin_width)
        val gutter = res.getDimension(R.dimen.thread_session_axis_gutter)
        val gap = res.getDimension(R.dimen.thread_session_content_gap)
        val rowPad = 28f * dm.density
        val target = (dm.widthPixels - margin - gutter - gap - rowPad).toInt().coerceAtLeast(1)
        parts.minimumWidth = target
    }

    private fun styleMarginTime(view: TextView, label: String) {
        view.text = label
        val visible = label.isNotBlank()
        view.setVisible(visible)
        if (!visible) return
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, MARGIN_TIME_SP)
        view.setTextColor(view.context.getColor(R.color.thread_session_label))
        ResourcesCompat.getFont(view.context, R.font.space_mono)?.let { view.typeface = it }
    }

    private fun styleBodyText(body: TextView) {
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, BODY_TEXT_SP)
        body.setLineSpacing(0f, 1.35f)
        val dark = isDarkTheme(body.context)
        body.setTextColor(
            if (dark) Color.parseColor("#E8E6E3")
            else body.context.getColor(R.color.thread_session_body),
        )
    }

    private fun applyAxisNode(node: View, isMe: Boolean) {
        val ctx = node.context
        val dark = isDarkTheme(ctx)
        if (isMe) {
            val color = if (dark) ctx.getColor(R.color.thread_session_node_out_graphite)
            else ctx.getColor(R.color.thread_session_node_out)
            node.setBackgroundColor(color)
        } else {
            node.setBackgroundResource(R.drawable.thread_session_node_in)
        }
    }

    private fun isDarkTheme(context: android.content.Context): Boolean {
        val bg = context.resolveThemeColor(android.R.attr.windowBackground)
        return (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
    }

    fun hideDeliveryDots(vararg views: View) {
        views.forEach { it.setVisible(false) }
    }

    fun resolveBodyInk(context: android.content.Context): Int {
        val bg = context.resolveThemeColor(android.R.attr.windowBackground)
        val dark = (Color.red(bg) + Color.green(bg) + Color.blue(bg)) / 3 < 48
        return if (dark) Color.parseColor("#E8E6E3") else Color.parseColor("#1A1A1A")
    }
}