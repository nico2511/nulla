/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding

object ComposeMemoryStripChrome {

    /** Désactivé uniquement dans les captures « avant » Robolectric. */
    @JvmField
    var threadTopStackFixEnabled: Boolean = true

    fun applyStripGone(strip: ConversationMemoryStripBinding) {
        strip.memoryCapsuleRow.removeAllViews()
        strip.memoryRule.visibility = View.GONE
        strip.memoryLabel.visibility = View.GONE
        strip.root.apply {
            visibility = View.GONE
            minimumHeight = 0
            setPadding(0, 0, 0, 0)
            layoutParams = layoutParams?.apply {
                height = 0
                if (this is androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) {
                    topMargin = 0
                    bottomMargin = 0
                }
            }
        }
    }

    fun applyStripVisible(strip: ConversationMemoryStripBinding) {
        strip.memoryLabel.visibility = View.VISIBLE
        strip.root.apply {
            visibility = View.VISIBLE
            layoutParams = layoutParams?.apply {
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
        }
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
        syncMemoryStripVisibility(content, showMemoryStrip)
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
        applyThreadTopStack(content, showMemoryStrip)
    }

    fun applyThreadTopStack(content: ConstraintLayout, showMemoryStrip: Boolean) {
        val messageList = content.findViewById<RecyclerView>(R.id.messageList) ?: return
        if (!threadTopStackFixEnabled) {
            messageList.clipToPadding = false
            return
        }
        messageList.clipToPadding = true
        val listPadTop = if (ThreadChrome.SESSIONS_LAYOUT) {
            content.resources.getDimensionPixelSize(R.dimen.thread_session_sticky_inset)
        } else {
            content.resources.getDimensionPixelSize(R.dimen.compose_message_list_pad_top)
        }
        messageList.setPadding(
            messageList.paddingLeft,
            listPadTop,
            messageList.paddingRight,
            messageList.paddingBottom,
        )
        val memoryStrip = content.findViewById<View>(R.id.conversationMemory)
        if (showMemoryStrip && memoryStrip != null) {
            memoryStrip.setBackgroundColor(
                memoryStrip.context.resolveThemeColor(R.attr.nullaComposePaper),
            )
            memoryStrip.elevation =
                content.resources.getDimension(R.dimen.compose_memory_strip_elevation)
            content.bringChildToFront(memoryStrip)
        }
        content.findViewById<View>(R.id.toolbar)?.let { content.bringChildToFront(it) }
    }

    fun syncMemoryStripVisibility(content: View, showMemoryStrip: Boolean) {
        val visibility = if (showMemoryStrip) View.VISIBLE else View.GONE
        content.findViewById<View>(R.id.conversationMemory)?.apply {
            this.visibility = visibility
            if (!showMemoryStrip) {
                minimumHeight = 0
                setPadding(0, 0, 0, 0)
                layoutParams = layoutParams?.apply {
                    height = 0
                }
            }
        }
        content.findViewById<View>(R.id.conversationMemoryHost)?.visibility = visibility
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