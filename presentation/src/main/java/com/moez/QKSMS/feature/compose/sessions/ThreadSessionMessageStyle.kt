/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding

object ThreadSessionMessageStyle {

    private const val BODY_TEXT_SP = 16f
    private const val MARGIN_TIME_SP = 11f

    fun applyIncoming(binding: MessageListItemInBinding, chrome: ThreadSessionEngine.MessageChrome, accent: Int) {
        binding.dayBand.setVisible(false)
        binding.timestamp.apply {
            text = chrome.marginLabel
            setVisible(true)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, MARGIN_TIME_SP)
            setTextColor(context.getColor(R.color.ramsTextMeta))
        }
        binding.sessionAxisGutter.setVisible(true)
        binding.sessionAxisStem.setVisible(true)
        binding.sessionAxisNode.setVisible(chrome.showAxisNode)
        if (chrome.showAxisNode) {
            binding.sessionAxisNode.setBackgroundResource(
                if (chrome.axisIsMe) R.drawable.thread_session_node_out else R.drawable.thread_session_node_in,
            )
        }
        hideDeliveryDots(binding.meter1, binding.meter2, binding.meter3, binding.status)
        binding.bubble.setBackgroundColor(Color.TRANSPARENT)
        binding.body.apply {
            layoutParams = layoutParams.apply { width = android.view.ViewGroup.LayoutParams.MATCH_PARENT }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, BODY_TEXT_SP)
            setTextColor(resolveBodyInk(context))
            alpha = 1f
            setPadding(0, 0, 0, 0)
            setVisible(true)
        }
        binding.mmsAccentRail.setVisible(false)
    }

    fun applyOutgoing(binding: MessageListItemOutBinding, chrome: ThreadSessionEngine.MessageChrome) {
        binding.dayBand.setVisible(false)
        binding.timestamp.apply {
            text = chrome.marginLabel
            setVisible(true)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, MARGIN_TIME_SP)
            setTextColor(context.getColor(R.color.ramsTextMeta))
        }
        binding.sessionAxisGutter.setVisible(true)
        binding.sessionAxisStem.setVisible(true)
        binding.sessionAxisNode.setVisible(chrome.showAxisNode)
        if (chrome.showAxisNode) {
            binding.sessionAxisNode.setBackgroundResource(R.drawable.thread_session_node_out)
        }
        binding.sessionOutgoingRule.setVisible(chrome.showOutgoingRule)
        hideDeliveryDots(binding.meter1, binding.meter2, binding.meter3, binding.status)
        binding.bubble.setBackgroundColor(Color.TRANSPARENT)
        binding.body.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, BODY_TEXT_SP)
            setTextColor(resolveBodyInk(context))
            alpha = 1f
            setPadding(0, 0, 0, 0)
            setVisible(true)
        }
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