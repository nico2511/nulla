/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.recyclerview.widget.RecyclerView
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

    fun reconnectMessageListAboveDock(content: ConstraintLayout) {
        ConstraintSet().apply {
            clone(content)
            connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.composeInputTray, ConstraintSet.TOP, 0)
            applyTo(content)
        }
        content.findViewById<View>(R.id.composeInputTray)?.visibility = View.VISIBLE
        content.findViewById<View>(R.id.message)?.visibility = View.VISIBLE
        content.findViewById<View>(R.id.attach)?.visibility = View.VISIBLE
        content.findViewById<View>(R.id.send)?.visibility = View.VISIBLE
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

    /** Scroll interne : réserve la bande du dock sans agrandir le tray (mesure ligne message + envoi). */
    fun applyMessageListDockPadding(messageList: RecyclerView, contentRoot: View) {
        messageList.clipToPadding = false
        val send = contentRoot.findViewById<View>(R.id.send) ?: return
        val message = contentRoot.findViewById<View>(R.id.message)
        val dockTop = minOf(
            send.top,
            message?.top ?: send.top,
            contentRoot.findViewById<View>(R.id.attach)?.top ?: send.top,
        )
        if (dockTop <= 0 || contentRoot.height <= dockTop) {
            contentRoot.post { applyMessageListDockPadding(messageList, contentRoot) }
            return
        }
        val extra = contentRoot.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)
        val maxPad = contentRoot.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_max_pad)
        val pad = (contentRoot.height - dockTop + extra).coerceIn(0, maxPad)
        if (messageList.paddingBottom != pad) {
            messageList.setPadding(
                messageList.paddingLeft,
                messageList.paddingTop,
                messageList.paddingRight,
                pad,
            )
        }
    }
}