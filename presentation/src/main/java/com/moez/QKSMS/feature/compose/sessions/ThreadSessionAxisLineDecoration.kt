/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R

/** Axe vertical continu à x ≈ 64 dp (centre du gutter après la marge). */
class ThreadSessionAxisLineDecoration(resources: Resources) : RecyclerView.ItemDecoration() {

    private val axisX = resources.getDimension(R.dimen.thread_session_axis_x)
    private val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.ramsBorder, null)
        strokeWidth = resources.displayMetrics.density
    }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.ramsBorder, null)
        strokeWidth = resources.displayMetrics.density
        pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
    }

    var dottedBetween: Set<Int> = emptySet()

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        if (parent.childCount == 0) return
        var top = Float.MAX_VALUE
        var bottom = Float.MIN_VALUE
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            top = minOf(top, child.top.toFloat())
            bottom = maxOf(bottom, child.bottom.toFloat())
        }
        val paint = if (dottedBetween.isNotEmpty()) dashPaint else solidPaint
        c.drawLine(axisX, top, axisX, bottom, paint)
    }
}