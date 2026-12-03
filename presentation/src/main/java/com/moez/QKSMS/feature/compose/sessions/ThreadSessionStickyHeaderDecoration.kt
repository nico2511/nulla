/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import dev.octoshrimpy.quik.R
import androidx.recyclerview.widget.RecyclerView

class ThreadSessionStickyHeaderDecoration(
    private val headerLayoutRes: Int,
    private val isHeaderPosition: (Int) -> Boolean,
    private val bindHeader: (View, Int) -> Unit,
) : RecyclerView.ItemDecoration() {

    private var stickyView: View? = null

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val lm = parent.layoutManager as? LinearLayoutManager ?: return
        val firstVisible = lm.findFirstVisibleItemPosition()
        if (firstVisible == RecyclerView.NO_POSITION) return

        var headerPos = firstVisible
        while (headerPos >= 0 && !isHeaderPosition(headerPos)) {
            headerPos--
        }
        if (headerPos < 0) return

        val headerView = stickyView ?: LayoutInflater.from(parent.context)
            .inflate(headerLayoutRes, parent, false)
            .also { stickyView = it }

        bindHeader(headerView, headerPos)
        headerView.setBackgroundResource(R.drawable.thread_session_header_paper)
        headerView.findViewById<View>(R.id.sessionSquare)?.visibility = View.INVISIBLE

        val widthSpec = View.MeasureSpec.makeMeasureSpec(
            parent.width - parent.paddingLeft - parent.paddingRight,
            View.MeasureSpec.EXACTLY,
        )
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        headerView.measure(widthSpec, heightSpec)
        headerView.layout(0, 0, headerView.measuredWidth, headerView.measuredHeight)

        val padTop = parent.paddingTop
        val anchor = parent.findViewHolderForAdapterPosition(headerPos)?.itemView
        var top = padTop
        if (anchor != null) {
            top = when {
                anchor.top > padTop -> anchor.top
                anchor.bottom < padTop + headerView.measuredHeight ->
                    (anchor.bottom - headerView.measuredHeight).coerceAtLeast(0)
                else -> 0
            }
        } else {
            top = 0
        }

        c.save()
        c.translate(parent.paddingLeft.toFloat(), top.toFloat())
        headerView.draw(c)
        c.restore()
    }
}