/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

/**
 * Scroll du fil (tri Realm ascendant : le dernier message = index le plus haut).
 */
object ComposeThreadBottomPolicy {

    fun bottomAdapterPosition(itemCount: Int): Int =
        if (itemCount <= 0) 0 else itemCount - 1

    fun isAtBottom(
        lastVisiblePosition: Int,
        itemCount: Int,
        tolerance: Int = 1,
    ): Boolean {
        if (itemCount <= 0) return true
        return lastVisiblePosition >= itemCount - 1 - tolerance
    }

    /**
     * Affiche le bouton « retour en bas » si on est remonté d’au moins [minItemsFromBottom].
     */
    fun shouldShowJumpToBottom(
        lastCompletelyVisiblePosition: Int,
        itemCount: Int,
        minItemsFromBottom: Int,
    ): Boolean {
        if (itemCount <= 1) return false
        val gap = (itemCount - 1) - lastCompletelyVisiblePosition
        return gap > minItemsFromBottom
    }

    fun shouldAutoScrollOnNewMessage(userAtBottom: Boolean): Boolean = userAtBottom

    fun estimateItemsPerScreen(visibleChildCount: Int): Int =
        visibleChildCount.coerceAtLeast(5)
}