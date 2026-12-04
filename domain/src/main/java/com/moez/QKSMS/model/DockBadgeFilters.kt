/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

/**
 * Compteurs de badge dock : uniquement conversations avec dernier message entrant non lu.
 */
object DockBadgeFilters {

    fun countsForPersonnesOrServicesBadge(conversation: Conversation): Boolean {
        if (!conversation.isValid) return false
        if (conversation.archived || conversation.blocked) return false
        if (conversation.recipients.isEmpty()) return false
        val last = conversation.lastMessage?.takeIf { it.isValid } ?: return false
        if (last.read) return false
        if (last.isMe()) return false
        return true
    }
}