/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

/** Largeur des rangées séances = zone utile du RecyclerView (respecte le padding fin). */
object SessionRowListLayout {

    fun recyclerInnerWidth(list: RecyclerView): Int {
        val outer = list.width.takeIf { it > 0 } ?: list.measuredWidth
        return (outer - list.paddingLeft - list.paddingRight).coerceAtLeast(0)
    }

    fun attachRecyclerContentWidth(itemView: View, parent: ViewGroup) {
        itemView.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
    }

    fun applyMessageRowWidth(itemView: View) {
        val parent = itemView.parent as? RecyclerView ?: return
        attachRecyclerContentWidth(itemView, parent)
    }
}