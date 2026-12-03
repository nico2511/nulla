/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.core.view.isVisible
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceMemoryDiagnostics
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import dev.octoshrimpy.quik.model.Message
import io.realm.RealmResults
import timber.log.Timber

/** Bandeau PJ au-dessus du fil (plus de capsules « mémoire » dans ce chemin). */
object ConversationAttachmentGalleryStrip {

    data class BindResult(
        val galleryItems: List<ConversationAttachmentGallery.Item> = emptyList(),
        val show: Boolean,
        val messageCount: Int,
    )

    fun bindFromResults(
        strip: ConversationMemoryStripBinding,
        galleryBinder: ConversationAttachmentGalleryBinder,
        threadId: Long,
        results: RealmResults<Message>?,
        loading: Boolean,
        onGalleryItemClick: (ConversationAttachmentGallery.Item) -> Unit,
    ): BindResult {
        if (loading) {
            ComposeMemoryStripChrome.applyStripGone(strip)
            return BindResult(show = false, messageCount = 0)
        }
        if (results == null || !results.isValid) {
            ComposeMemoryStripChrome.applyStripGone(strip)
            ConversationAttachmentGallery.GalleryIndexLog.line(
                messageCount = 0,
                mmsCount = 0,
                attachablePartCount = 0,
                itemCount = 0,
                loaded = false,
                threadId = threadId,
            )
            return BindResult(show = false, messageCount = 0)
        }
        if (!results.isLoaded) {
            ConversationAttachmentGallery.GalleryIndexLog.line(
                messageCount = results.size,
                mmsCount = 0,
                attachablePartCount = 0,
                itemCount = 0,
                loaded = false,
                threadId = threadId,
            )
            return BindResult(
                show = strip.memoryCapsuleRow.childCount > 0 && strip.root.isVisible,
                messageCount = results.size,
            )
        }

        val gallery = ConversationAttachmentGallery.fromThreadRealmResults(results, threadId)
        var bindFailed = false
        runCatching {
            galleryBinder.bind(strip, gallery, onGalleryItemClick)
        }.onFailure { error ->
            bindFailed = true
            Timber.w(error, "gallery strip bind failed thread=$threadId")
            OnDeviceMemoryDiagnostics.logGalleryBindFailure(
                threadId = threadId,
                itemCount = gallery.size,
                throwable = error,
                capsuleRowChildCount = strip.memoryCapsuleRow.childCount,
            )
        }

        val show = gallery.isNotEmpty() && strip.memoryCapsuleRow.childCount > 0
        OnDeviceMemoryDiagnostics.logGalleryBind(
            threadId = threadId,
            itemCount = gallery.size,
            show = show,
            bindFailed = bindFailed,
        )
        return BindResult(
            galleryItems = gallery,
            show = show,
            messageCount = results.size,
        )
    }

    fun bind(
        strip: ConversationMemoryStripBinding,
        galleryBinder: ConversationAttachmentGalleryBinder,
        state: ComposeState,
        onGalleryItemClick: (ConversationAttachmentGallery.Item) -> Unit,
    ): BindResult = bindFromResults(
        strip = strip,
        galleryBinder = galleryBinder,
        threadId = state.threadId,
        results = state.messages?.second,
        loading = state.loading,
        onGalleryItemClick = onGalleryItemClick,
    )
}