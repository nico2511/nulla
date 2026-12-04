/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.constraintlayout.widget.ConstraintLayout
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.model.Message
import io.realm.RealmResults

/** Chemin unique utilisé par [ComposeActivity.applyAttachmentGalleryStrip]. */
object ComposeAttachmentGalleryStripApplier {

    fun apply(
        content: ConstraintLayout,
        strip: ConversationMemoryStripBinding,
        galleryBinder: ConversationAttachmentGalleryBinder,
        coordinator: ConversationGalleryStripCoordinator,
        state: ComposeState,
        results: RealmResults<Message>?,
        onGalleryItemClick: (dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item) -> Unit,
        sendAsGroupBarVisible: Boolean,
    ): ConversationAttachmentGalleryStrip.BindResult {
        val stripBind = ConversationAttachmentGalleryStrip.bindFromResults(
            strip = strip,
            galleryBinder = galleryBinder,
            threadId = state.threadId,
            results = results,
            loading = state.loading,
            onGalleryItemClick = onGalleryItemClick,
            supplementalThreadParts = coordinator.threadPartsSnapshot(),
        )
        ComposeMemoryStripChrome.applyMessageListTop(
            content = content,
            showMemoryStrip = stripBind.show,
            showSendAsGroupBar = sendAsGroupBarVisible,
        )
        return stripBind
    }
}