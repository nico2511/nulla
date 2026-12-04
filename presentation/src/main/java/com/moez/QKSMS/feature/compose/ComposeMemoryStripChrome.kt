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
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import timber.log.Timber

object ComposeMemoryStripChrome {

    private const val VISIBILITY_LOG_TAG = ConversationAttachmentGallery.GalleryIndexLog.TAG

    /** Désactivé uniquement dans les captures « avant » Robolectric. */
    @JvmField
    var threadTopStackFixEnabled: Boolean = true

    /**
     * Seul point d’entrée pour la visibilité du bandeau PJ (galerie) dans le fil.
     */
    fun setAttachmentGalleryStripShown(strip: ConversationMemoryStripBinding, shown: Boolean, step: String) {
        if (shown) {
            strip.memoryLabel.visibility = View.VISIBLE
            strip.root.apply {
                visibility = View.VISIBLE
                minimumHeight = 0
                layoutParams = layoutParams?.apply {
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    if (this is androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) {
                        topMargin = 0
                        bottomMargin = 0
                    }
                }
            }
        } else {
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
        logStripVisibility(strip, shown, step)
    }

    @Deprecated("Use setAttachmentGalleryStripShown", ReplaceWith("setAttachmentGalleryStripShown(strip, false, step)"))
    fun applyStripGone(strip: ConversationMemoryStripBinding) {
        setAttachmentGalleryStripShown(strip, shown = false, step = "applyStripGone_legacy")
    }

    @Deprecated("Use setAttachmentGalleryStripShown", ReplaceWith("setAttachmentGalleryStripShown(strip, true, step)"))
    fun applyStripVisible(strip: ConversationMemoryStripBinding) {
        setAttachmentGalleryStripShown(strip, shown = true, step = "applyStripVisible_legacy")
    }

    private fun logStripVisibility(strip: ConversationMemoryStripBinding, shown: Boolean, step: String) {
        val root = strip.root
        val parent = root.parent as? View
        Timber.tag(VISIBILITY_LOG_TAG).i(
            "gallery_visibility step=$step shown=$shown stripVis=${root.visibility} h=${root.height} " +
                "capsules=${strip.memoryCapsuleRow.childCount} " +
                "parent=${parent?.javaClass?.simpleName} parentVis=${parent?.visibility}",
        )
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
        val baseBottom = messageList.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)
        messageList.setPadding(
            messageList.paddingLeft,
            listPadTop,
            messageList.paddingRight,
            baseBottom,
        )
        val memoryStrip = content.findViewById<View>(R.id.conversationMemory)
            ?: content.findViewById(R.id.conversationMemoryHost)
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

    /**
     * Écart visuel minimal entre le dernier message et le haut du dock.
     * La liste est déjà contrainte au-dessus de [R.id.composeInputTray] : pas de grand padding interne.
     */
    fun applyMessageListDockPadding(messageList: RecyclerView, contentRoot: View) {
        val extra = contentRoot.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)
        val baseTop = if (ThreadChrome.SESSIONS_LAYOUT) {
            contentRoot.resources.getDimensionPixelSize(R.dimen.thread_session_sticky_inset)
        } else {
            contentRoot.resources.getDimensionPixelSize(R.dimen.compose_message_list_pad_top)
        }
        messageList.clipToPadding = true
        messageList.setPadding(
            messageList.paddingLeft,
            baseTop,
            messageList.paddingRight,
            extra,
        )
        ComposeThreadDockSnap.snapToBottom(messageList)
    }
}