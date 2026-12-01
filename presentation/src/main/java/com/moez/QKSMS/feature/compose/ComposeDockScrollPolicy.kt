/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

object ComposeDockScrollPolicy {

    fun attach(list: RecyclerView, vararg dockParts: View) {
        val scroll = Runnable {
            val adapter = list.adapter ?: return@Runnable
            if (adapter.itemCount == 0) return@Runnable
            val lm = list.layoutManager as? LinearLayoutManager ?: return@Runnable
            if (!lm.stackFromEnd) return@Runnable
            list.post { list.scrollToPosition(0) }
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
}