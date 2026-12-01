/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.model.ComposeThreadBottomPolicy

object ComposeDockScrollPolicy {

    fun attach(
        list: RecyclerView,
        atBottom: () -> Boolean,
        scrollToBottom: () -> Unit,
        vararg dockParts: View,
    ) {
        val scroll = Runnable {
            if (!atBottom()) return@Runnable
            val adapter = list.adapter ?: return@Runnable
            if (adapter.itemCount == 0) return@Runnable
            val lm = list.layoutManager as? LinearLayoutManager ?: return@Runnable
            if (!lm.stackFromEnd) return@Runnable
            scrollToBottom()
        }
        dockParts.forEach { part ->
            part.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
                if (bottom != oldBottom) scroll.run()
            }
        }
        list.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom != oldBottom) scroll.run()
        }
    }

    fun scrollAdapterToBottom(list: RecyclerView) {
        val adapter = list.adapter ?: return
        val count = adapter.itemCount
        if (count == 0) return
        val lm = list.layoutManager as? LinearLayoutManager ?: return
        val position = ComposeThreadBottomPolicy.bottomAdapterPosition(count)
        lm.scrollToPositionWithOffset(position, 0)
    }
}