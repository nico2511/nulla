/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding

object ComposeMemoryStripChrome {

    fun applyStripGone(strip: ConversationMemoryStripBinding) {
        strip.memoryCapsuleRow.removeAllViews()
        strip.memoryRule.visibility = View.GONE
        strip.root.apply {
            visibility = View.GONE
            minimumHeight = 0
            setPadding(0, 0, 0, 0)
        }
    }

    fun applyStripVisible(strip: ConversationMemoryStripBinding) {
        strip.root.visibility = View.VISIBLE
    }

    fun applyMessageListTop(
        content: ConstraintLayout,
        showMemoryStrip: Boolean,
        showSendAsGroupBar: Boolean,
    ) {
        val anchor = when {
            showSendAsGroupBar -> R.id.sendAsGroupBackground
            showMemoryStrip -> R.id.conversationMemory
            else -> R.id.toolbar
        }
        ConstraintSet().apply {
            clone(content)
            connect(R.id.messageList, ConstraintSet.TOP, anchor, ConstraintSet.BOTTOM, 0)
            connect(R.id.messagesEmpty, ConstraintSet.TOP, anchor, ConstraintSet.BOTTOM, 0)
            connect(R.id.sprocket, ConstraintSet.TOP, R.id.messageList, ConstraintSet.TOP, 0)
            applyTo(content)
        }
    }
}