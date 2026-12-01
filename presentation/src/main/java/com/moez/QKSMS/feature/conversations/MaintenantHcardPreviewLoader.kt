/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.conversations

import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.RamsHcardPreviewPolicy
import dev.octoshrimpy.quik.repository.MessageRepository
import javax.inject.Inject

data class HcardPreviewLine(
    val sender: String,
    val timeLabel: String,
    val text: String,
)

class MaintenantHcardPreviewLoader @Inject constructor(
    private val messageRepo: MessageRepository,
    private val dateFormatter: DateFormatter,
) {

    /**
     * Appeler depuis un worker thread (Realm sync).
     */
    fun loadLines(conversation: Conversation): List<HcardPreviewLine> {
        val messages = messageRepo.getMessagesSync(conversation.id)
            .filter { runCatching { it.getText() }.getOrElse { "" }.isNotBlank() }
        val inputs = messages.map { message ->
            val body = runCatching { message.getText() }.getOrElse { "" }
            RamsHcardPreviewPolicy.MessageInput(
                messageId = message.id,
                fromMe = message.isMe(),
                unreadIncoming = !message.isMe() && !message.read,
                dateMillis = message.date,
                body = body,
                senderAddress = message.address,
            )
        }
        return RamsHcardPreviewPolicy.select(inputs).map { input ->
            HcardPreviewLine(
                sender = senderLabel(conversation, input.fromMe, input.senderAddress),
                timeLabel = dateFormatter.getConversationTimestamp(input.dateMillis),
                text = input.body.replace('\n', ' ').trim(),
            )
        }
    }

    private fun senderLabel(conversation: Conversation, fromMe: Boolean, address: String): String {
        if (fromMe) return "Moi"
        val recipient = conversation.recipients.firstOrNull { it.address == address }
        return recipient?.getDisplayName()?.takeIf { it.isNotBlank() }
            ?: address.take(14)
    }
}