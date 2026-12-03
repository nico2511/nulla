/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import com.moez.QKSMS.contentproviders.MmsPartProvider
import dev.octoshrimpy.quik.model.ConversationAttachmentGallery
import android.net.Uri
import dev.octoshrimpy.quik.util.GlideApp
import javax.inject.Inject

class ConversationAttachmentGalleryBinder @Inject constructor(
    private val context: Context,
) {

    fun bind(
        strip: ConversationMemoryStripBinding,
        items: List<ConversationAttachmentGallery.Item>,
        onItemClick: (ConversationAttachmentGallery.Item) -> Unit,
    ) {
        if (items.isEmpty()) {
            ComposeMemoryStripChrome.applyStripGone(strip)
            return
        }
        ComposeMemoryStripChrome.applyStripVisible(strip)
        strip.memoryLabel.setText(R.string.compose_gallery_label)
        strip.memoryRule.setVisible(true)
        strip.memoryCapsuleRow.removeAllViews()
        val inflater = LayoutInflater.from(context)
        val partUriResolver = MmsPartProvider()
        var added = 0
        for (item in items) {
            val cell = inflater.inflate(R.layout.conversation_attachment_gallery_item, strip.memoryCapsuleRow, false)
            val thumb = cell.findViewById<ImageView>(R.id.galleryThumb)
            val icon = cell.findViewById<ImageView>(R.id.galleryKindIcon)
            val fileLabel = cell.findViewById<TextView>(R.id.galleryFileLabel)
            when (item.kind) {
                ConversationAttachmentGallery.ThumbKind.IMAGE,
                ConversationAttachmentGallery.ThumbKind.VIDEO,
                -> {
                    fileLabel.isVisible = false
                    thumb.isVisible = true
                    icon.isVisible = item.kind == ConversationAttachmentGallery.ThumbKind.VIDEO
                    val loadUri = item.partId?.takeIf { it > 0L }?.let { partId ->
                        partUriResolver.getUriForMmsPartId(
                            context,
                            partId,
                            item.partName ?: "maquette.jpg",
                        )
                    } ?: item.thumbUri?.let(Uri::parse)
                    if (loadUri != null) {
                        GlideApp.with(context).load(loadUri).centerCrop().into(thumb)
                    }
                }
                else -> {
                    thumb.isVisible = false
                    icon.isVisible = false
                    fileLabel.isVisible = true
                    fileLabel.text = item.label
                }
            }
            cell.setOnClickListener { onItemClick(item) }
            strip.memoryCapsuleRow.addView(cell)
            added++
        }
        if (added == 0) {
            ComposeMemoryStripChrome.applyStripGone(strip)
        }
    }
}