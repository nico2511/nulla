/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.model.ComposeThreadBottomPolicy

/** Ancre le dernier item en bas du fil (stackFromEnd) ; le vide reste en haut. */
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
        applyShortThreadTopInset(list, lm)
    }

    private fun applyShortThreadTopInset(list: RecyclerView, lm: LinearLayoutManager) {
        val first = lm.findFirstVisibleItemPosition()
        val last = lm.findLastCompletelyVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION || last == RecyclerView.NO_POSITION) return

        var contentHeight = 0
        for (p in first..last) {
            val child = lm.findViewByPosition(p) ?: continue
            contentHeight += child.height
        }
        if (contentHeight <= 0) {
            list.post { applyShortThreadTopInset(list, lm) }
            return
        }

        val baseTop = baseListPadTop(list)
        val bottomPad = list.resources.getDimensionPixelSize(R.dimen.compose_dock_scroll_extra_gap)
        val layoutSpan = (list.height - bottomPad - baseTop).coerceAtLeast(0)
        val slackTop = (layoutSpan - contentHeight).coerceAtLeast(0)
        val shortThread = slackTop > 0
        if (shortThread) {
            lm.stackFromEnd = true
            lm.reverseLayout = false
        } else {
            lm.stackFromEnd = true
            lm.reverseLayout = false
        }
        val targetTop = if (shortThread) baseTop + slackTop else baseTop
        list.setPadding(
            list.paddingLeft,
            targetTop,
            list.paddingRight,
            bottomPad,
        )
        val bottom = ComposeThreadBottomPolicy.bottomAdapterPosition(list.adapter?.itemCount ?: 0)
        lm.scrollToPositionWithOffset(bottom, 0)
        list.requestLayout()
    }

    private fun baseListPadTop(list: RecyclerView): Int {
        val res = list.resources
        return if (ThreadChrome.SESSIONS_LAYOUT) {
            res.getDimensionPixelSize(R.dimen.thread_session_sticky_inset)
        } else {
            res.getDimensionPixelSize(R.dimen.compose_message_list_pad_top)
        }
    }
}