/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

/**
 * Sélection des messages affichés sous une carte Maintenant (aperçu Outlook).
 */
object RamsHcardPreviewPolicy {

    const val MAX_LINES = 3

    data class MessageInput(
        val messageId: Long,
        val fromMe: Boolean,
        val unreadIncoming: Boolean,
        val dateMillis: Long,
        val body: String,
        val senderAddress: String = "",
    )

  /**
   * @param messagesOldestToNewest messages du fil, du plus ancien au plus récent.
   */
    fun select(messagesOldestToNewest: List<MessageInput>): List<MessageInput> {
        if (messagesOldestToNewest.isEmpty()) return emptyList()
        val unread = messagesOldestToNewest.filter { it.unreadIncoming }
        val pool = if (unread.isNotEmpty()) unread else messagesOldestToNewest
        return pool.takeLast(MAX_LINES)
    }
}