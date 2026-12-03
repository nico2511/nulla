/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import com.google.android.mms.ContentType

/**
 * Vignettes PJ du fil (bandeau galerie), plus récentes en premier (à gauche).
 */
object ConversationAttachmentGallery {

    private val SMIL_TYPES = setOf("application/smil", "application/smil+xml")
    private val TEXT_TYPES = setOf("text/plain", "text/html")
    private val IMAGE_EXT = Regex("(?i)\\.(jpe?g|png|gif|webp|heic|bmp)$")

    private fun isTextPart(part: MmsPart): Boolean =
        part.type.lowercase() in TEXT_TYPES

    private fun isSmilPart(part: MmsPart): Boolean =
        part.type.lowercase() in SMIL_TYPES

    private fun isMediaPart(part: MmsPart, message: Message): Boolean {
        val mime = part.type.lowercase()
        if (isSmilPart(part) || isTextPart(part)) return false
        if (mime.isNotBlank()) {
            return ContentType.isImageType(mime) ||
                ContentType.isVideoType(mime) ||
                ContentType.isAudioType(mime) ||
                mime == "text/vcard" || mime == "text/x-vcard"
        }
        val name = part.name.orEmpty()
        if (IMAGE_EXT.containsMatchIn(name)) return true
        return message.attachmentType == Message.AttachmentType.IMAGE ||
            message.attachmentType == Message.AttachmentType.VIDEO
    }

    enum class ThumbKind { IMAGE, VIDEO, AUDIO, VCARD, FILE }

    data class Item(
        val messageId: Long,
        val partId: Long?,
        val kind: ThumbKind,
        val label: String,
        val dateMillis: Long,
        val thumbUri: String? = null,
        val partName: String? = null,
    )

    fun fromMessages(messagesNewestFirst: List<Message>): List<Item> {
        val out = mutableListOf<Item>()
        for (message in messagesNewestFirst) {
            if (!message.isMms()) continue
            message.parts
                .filter { part -> isMediaPart(part, message) }
                .forEach { part ->
                    out += partToItem(message, part)
                }
        }
        return out.sortedByDescending { it.dateMillis }.distinctBy { it.messageId to (it.partId ?: 0L) }
    }

    private fun partToItem(message: Message, part: MmsPart): Item {
        val mime = part.type.lowercase()
        val kind = when {
            mime.startsWith("image/") -> ThumbKind.IMAGE
            mime.startsWith("video/") -> ThumbKind.VIDEO
            mime.startsWith("audio/") -> ThumbKind.AUDIO
            mime == "text/vcard" || mime == "text/x-vcard" -> ThumbKind.VCARD
            else -> ThumbKind.FILE
        }
        val label = when (kind) {
            ThumbKind.IMAGE -> "photo"
            ThumbKind.VIDEO -> "vidéo"
            ThumbKind.AUDIO -> "audio"
            ThumbKind.VCARD -> "carte"
            ThumbKind.FILE -> part.getBestFilename().substringBefore('.').take(12).ifBlank { "fichier" }
        }
        return Item(
            messageId = message.id,
            partId = part.id,
            kind = kind,
            label = label,
            dateMillis = message.date,
            thumbUri = runCatching { part.getUri().toString() }.getOrNull(),
            partName = part.getBestFilename(),
        )
    }
}