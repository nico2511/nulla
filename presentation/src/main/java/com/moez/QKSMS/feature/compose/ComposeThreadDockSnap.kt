/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.model.ComposeThreadBottomPolicy

/** Ancre le dernier item en bas du fil ; le vide reste en haut (stackFromEnd, sans paddingTop dynamique). */
object ComposeThreadDockSnap {

    fun snapToBottom(list: RecyclerView) {
        list.post { snapNow(list) }
    }

    fun snapNow(list: RecyclerView) {
        val adapter = list.adapter ?: return
        val count = adapter.itemCount
        if (count <= 0) return
        val lm = list.layoutManager as? LinearLayoutManager ?: return
        if (!lm.stackFromEnd) {
            lm.stackFromEnd = true
        }
        val bottom = ComposeThreadBottomPolicy.bottomAdapterPosition(count)
        lm.scrollToPositionWithOffset(bottom, 0)
        list.post {
            lm.scrollToPositionWithOffset(bottom, 0)
            list.requestLayout()
        }
    }
}