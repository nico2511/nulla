/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Fil court : pas de grand vide sous le bandeau (stackFromEnd désactivé, ancrage en haut).
 */
object ComposeThreadShortStackPolicy {

    const val SHORT_THREAD_ITEM_THRESHOLD = 14

    fun apply(list: RecyclerView, itemCount: Int) {
        val lm = list.layoutManager as? LinearLayoutManager ?: return
        val short = itemCount in 1..SHORT_THREAD_ITEM_THRESHOLD
        if (short) {
            if (lm.stackFromEnd) {
                lm.stackFromEnd = false
            }
            lm.scrollToPositionWithOffset(0, 0)
        } else if (!lm.stackFromEnd) {
            lm.stackFromEnd = true
        }
    }
}