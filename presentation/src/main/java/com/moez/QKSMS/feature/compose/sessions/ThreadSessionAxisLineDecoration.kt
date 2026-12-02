/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R

/** Axe vertical à x ≈ 64 dp : trait plein sauf sur les lignes silence (pointillés). */
class ThreadSessionAxisLineDecoration(resources: Resources) : RecyclerView.ItemDecoration() {

    private val axisCenterFromRowStart = resources.getDimension(R.dimen.thread_session_axis_x)
    private val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.ramsBorder, null)
        strokeWidth = resources.displayMetrics.density
    }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.ramsBorder, null)
        strokeWidth = resources.displayMetrics.density
        pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
    }

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        if (parent.childCount == 0) return
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val isSilence = child.findViewById<View>(R.id.sessionSilenceRoot) != null
            val paint = if (isSilence) dashPaint else solidPaint
            val top = child.top.toFloat()
            val bottom = child.bottom.toFloat()
            if (bottom > top) {
                val axisX = child.left + axisCenterFromRowStart
                c.drawLine(axisX, top, axisX, bottom, paint)
            }
        }
    }
}