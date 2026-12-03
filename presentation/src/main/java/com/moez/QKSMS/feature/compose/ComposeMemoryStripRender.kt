/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.net.Uri
import android.view.View
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripDiagnostic
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripLastDiagnostic
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.Message
import io.realm.RealmResults

object ComposeMemoryStripRender {

    data class BindResult(
        val capsules: List<ConversationMemoryExtractor.Capsule> = emptyList(),
        val galleryItems: List<ConversationAttachmentGallery.Item> = emptyList(),
        val show: Boolean,
        val bindFailed: Boolean,
        val usedFallback: Boolean,
        val messageCount: Int,
        val entityCount: Int,
    )

    fun bind(
        strip: ConversationMemoryStripBinding,
        galleryBinder: ConversationAttachmentGalleryBinder,
        state: ComposeState,
        onGalleryItemClick: (ConversationAttachmentGallery.Item) -> Unit,
    ): BindResult {
        if (state.loading) {
            ComposeMemoryStripChrome.applyStripGone(strip)
            return BindResult(show = false, bindFailed = false, usedFallback = false, messageCount = 0, entityCount = 0)
        }

        val realmMessages = state.messages?.second
        val loaded = realmMessages is RealmResults<*> && realmMessages.isLoaded && realmMessages.isValid
        val messageList = if (loaded) {
            buildList {
                for (message in realmMessages as RealmResults<Message>) {
                    if (message.isValid) add(message)
                }
            }.sortedByDescending { it.date }
        } else {
            emptyList()
        }
        val gallery = ConversationAttachmentGallery.fromMessages(messageList)
        var bindFailed = false
        runCatching {
            galleryBinder.bind(strip, gallery, onGalleryItemClick)
        }.onFailure { bindFailed = true }

        val layout = measureStripLayout(strip)
        val diag = MemoryStripDiagnostic(
            threadId = state.threadId,
            messageCount = messageList.size,
            entityCount = 0,
            capsuleCount = gallery.size,
            detectionEnabled = false,
            viewVisible = strip.root.isVisible,
            bindFailed = bindFailed,
            usedRenderFallback = false,
            stripHeightPx = layout.heightPx,
            stripTopPx = layout.topPx,
            capsuleRowChildCount = layout.childCount,
        )
        MemoryStripLastDiagnostic.record(diag)

        val show = gallery.isNotEmpty() &&
            strip.root.isVisible &&
            strip.memoryCapsuleRow.childCount > 0
        return BindResult(
            galleryItems = gallery,
            show = show,
            bindFailed = bindFailed,
            usedFallback = false,
            messageCount = messageList.size,
            entityCount = 0,
        )
    }

    private data class StripLayoutSnapshot(
        val heightPx: Int,
        val topPx: Int,
        val childCount: Int,
    )

    private fun measureStripLayout(strip: ConversationMemoryStripBinding): StripLayoutSnapshot {
        val root = strip.root
        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        root.measure(width, height)
        return StripLayoutSnapshot(
            heightPx = root.measuredHeight,
            topPx = root.top,
            childCount = strip.memoryCapsuleRow.childCount,
        )
    }
}