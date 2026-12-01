/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

object MaintenantHcardExpandState {

    fun isExpanded(expandedThreadIds: Set<Long>, threadId: Long): Boolean =
        expandedThreadIds.contains(threadId)

    fun toggle(expandedThreadIds: MutableSet<Long>, threadId: Long): Boolean {
        return if (expandedThreadIds.contains(threadId)) {
            expandedThreadIds.remove(threadId)
            false
        } else {
            expandedThreadIds.add(threadId)
            true
        }
    }
}