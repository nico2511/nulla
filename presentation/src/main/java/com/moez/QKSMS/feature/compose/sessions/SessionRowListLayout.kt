/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

/** Largeur des rangées séances = zone utile du RecyclerView (respecte le padding fin). */
object SessionRowListLayout {

    fun recyclerContentWidth(parent: ViewGroup): Int {
        val rv = parent as? RecyclerView ?: return ViewGroup.LayoutParams.MATCH_PARENT
        val measured = rv.measuredWidth.takeIf { it > 0 } ?: rv.width
        val rvInner = measured - rv.paddingLeft - rv.paddingRight
        val screenInner = rv.resources.displayMetrics.widthPixels - rv.paddingLeft - rv.paddingRight
        return minOf(rvInner, screenInner).coerceAtLeast(0)
    }

    fun attachRecyclerContentWidth(itemView: View, parent: ViewGroup) {
        val w = recyclerContentWidth(parent)
        if (w <= 0) {
            itemView.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            return
        }
        itemView.layoutParams = RecyclerView.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    fun applyMessageRowWidth(itemView: View) {
        val parent = itemView.parent as? RecyclerView ?: return
        attachRecyclerContentWidth(itemView, parent)
    }
}