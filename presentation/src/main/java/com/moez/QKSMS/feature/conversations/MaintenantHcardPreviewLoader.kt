/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.conversations

import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.model.RamsHcardPreviewPolicy
import dev.octoshrimpy.quik.repository.ConversationRepository
import dev.octoshrimpy.quik.repository.MessageRepository
import javax.inject.Inject

data class HcardPreviewLine(
    val sender: String,
    val timeLabel: String,
    val text: String,
)

class MaintenantHcardPreviewLoader @Inject constructor(
    private val conversationRepo: ConversationRepository,
    private val messageRepo: MessageRepository,
    private val dateFormatter: DateFormatter,
) {

    /**
     * Appeler depuis un worker thread (Realm sync).
     */
    fun loadLines(threadId: Long): List<HcardPreviewLine> {
        val conversation = conversationRepo.getConversation(threadId) ?: return emptyList()
        val addressNames = conversation.recipients.associate { recipient ->
            recipient.address to recipient.getDisplayName().orEmpty()
        }
        val messages = messageRepo.getMessagesSync(threadId)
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
                sender = senderLabel(input.fromMe, input.senderAddress, addressNames),
                timeLabel = dateFormatter.getConversationTimestamp(input.dateMillis),
                text = input.body.replace('\n', ' ').trim(),
            )
        }
    }

    private fun senderLabel(
        fromMe: Boolean,
        address: String,
        addressNames: Map<String, String>,
    ): String {
        if (fromMe) return "Moi"
        return addressNames[address]?.takeIf { it.isNotBlank() }
            ?: address.take(14)
    }
}