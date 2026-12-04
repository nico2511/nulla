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
        supplementalThreadParts: List<dev.octoshrimpy.quik.model.MmsPart> = emptyList(),
    ): BindResult {
        val tag = ConversationAttachmentGallery.GalleryIndexLog.TAG
        if (loading && (results == null || !results.isValid || !results.isLoaded)) {
            val retained = strip.memoryCapsuleRow.childCount > 0 && strip.root.isVisible
            logStripUi(tag, threadId, strip, "loading_defer retained=$retained", show = retained)
            return BindResult(show = retained, messageCount = results?.size ?: 0)
        }
        if (results == null || !results.isValid) {
            ComposeMemoryStripChrome.setAttachmentGalleryStripShown(strip, shown = false, step = "bind_invalid_results")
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
            val retained = strip.memoryCapsuleRow.childCount > 0 && strip.root.isVisible
            logStripUi(tag, threadId, strip, "messages_not_loaded", show = retained)
            return BindResult(
                show = retained,
                messageCount = results.size,
            )
        }

        val gallery = ConversationAttachmentGallery.fromThreadRealmResults(
            results,
            threadId,
            supplementalThreadParts = supplementalThreadParts,
        )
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
        ComposeMemoryStripChrome.setAttachmentGalleryStripShown(
            strip,
            shown = show,
            step = "bind_finalize items=${gallery.size} failed=$bindFailed",
        )
        logStripUi(tag, threadId, strip, "bind_done items=${gallery.size} failed=$bindFailed", show = show)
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

    private fun logStripUi(
        tag: String,
        threadId: Long,
        strip: ConversationMemoryStripBinding,
        step: String,
        show: Boolean,
    ) {
        val root = strip.root
        val parent = root.parent as? android.view.View
        Timber.tag(tag).i(
            "gallery_strip step=$step thread=$threadId show=$show " +
                "stripVis=${root.visibility} h=${root.height} childCapsules=${strip.memoryCapsuleRow.childCount} " +
                "parent=${parent?.javaClass?.simpleName} parentVis=${parent?.visibility}",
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