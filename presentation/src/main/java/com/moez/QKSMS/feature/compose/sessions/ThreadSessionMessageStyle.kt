/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Color
import android.view.View
import android.widget.TextView
import androidx.core.view.setPadding
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding

object ThreadSessionMessageStyle {

    fun applyIncoming(binding: MessageListItemInBinding, chrome: ThreadSessionEngine.MessageChrome, accent: Int) {
        binding.dayBand.setVisible(false)
        binding.timestamp.text = chrome.marginLabel
        binding.timestamp.setVisible(true)
        binding.sessionAxisNode.setVisible(chrome.showAxisNode)
        if (chrome.showAxisNode) {
            binding.sessionAxisNode.setBackgroundResource(
                if (chrome.axisIsMe) R.drawable.thread_session_node_out else R.drawable.thread_session_node_in,
            )
        }
        binding.bubble.setBackgroundColor(Color.TRANSPARENT)
        binding.body.setTextColor(binding.body.context.resolveThemeColor(android.R.attr.textColorPrimary))
        binding.body.setPadding(0, 0, 0, 0)
        binding.mmsAccentRail.setVisible(false)
    }

    fun applyOutgoing(binding: MessageListItemOutBinding, chrome: ThreadSessionEngine.MessageChrome) {
        binding.dayBand.setVisible(false)
        binding.timestamp.text = chrome.marginLabel
        binding.timestamp.setVisible(true)
        binding.sessionAxisNode.setVisible(chrome.showAxisNode)
        if (chrome.showAxisNode) {
            binding.sessionAxisNode.setBackgroundResource(R.drawable.thread_session_node_out)
        }
        binding.sessionOutgoingRule.setVisible(chrome.showOutgoingRule)
        binding.bubble.setBackgroundColor(Color.TRANSPARENT)
        binding.body.setTextColor(binding.body.context.resolveThemeColor(android.R.attr.textColorPrimary))
        binding.body.setPadding(0, 0, 0, 0)
    }
}