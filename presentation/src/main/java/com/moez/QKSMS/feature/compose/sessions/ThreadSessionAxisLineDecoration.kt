/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R

/** Axe, nœuds et filets sortants — une seule constante [R.dimen.thread_session_axis_x]. */
class ThreadSessionAxisLineDecoration(private val resources: Resources) : RecyclerView.ItemDecoration() {

    @Volatile
    var threadAccent: Int = resources.getColor(R.color.thread_session_node_out, null)
        private set

    fun setThreadAccent(accent: Int, night: Boolean) {
        threadAccent = accent
        solidPaint.color = ThreadSessionAccent.axisLine(accent, night)
        nodeOutPaint.color = ThreadSessionAccent.outgoingNode(accent)
        nodeInPaint.color = ThreadSessionAccent.incomingNode(accent, night)
        rulePaint.color = ThreadSessionAccent.outgoingRule(accent)
    }

    private val density = resources.displayMetrics.density
    private val axisXDimen = resources.getDimensionPixelSize(R.dimen.thread_session_axis_x)
    private val nodeHalf = resources.getDimensionPixelSize(R.dimen.thread_session_node_size) / 2
    private val shortDashPx = (24f * density).toInt()

    private val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.ramsBorder, null)
        strokeWidth = density
    }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.ramsBorder, null)
        strokeWidth = density
        pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
    }
    private val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.thread_session_rule, null)
        strokeWidth = density
    }
    private val nodeOutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.thread_session_node_out, null)
        style = Paint.Style.FILL
    }
    private val nodeInPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = resources.getColor(R.color.thread_session_node_in, null)
        style = Paint.Style.FILL
    }

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        if (parent.childCount == 0) return
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val isSilence = child.findViewById<View>(R.id.sessionSilenceRoot) != null
            val axisX = parent.paddingLeft + axisXDimen
            val paint = if (isSilence) dashPaint else solidPaint
            c.drawLine(axisX.toFloat(), child.top.toFloat(), axisX.toFloat(), child.bottom.toFloat(), paint)

            val rowRoot = child.findViewById<View>(R.id.sessionRowRoot) ?: continue
            val chromePair = SessionRowLayoutMetrics.chromeFromRow(rowRoot) ?: continue
            val (chrome, isOutgoing) = chromePair
            val metrics = SessionRowLayoutMetrics.measureRow(parent, child, resources) ?: continue
            val y = metrics.firstLineCenterYInParent.toFloat()

            if (chrome.showAxisNode) {
                if (isOutgoing) {
                    val rect = RectF(
                        (metrics.nodeCenterXInParent - nodeHalf).toFloat(),
                        y - nodeHalf,
                        (metrics.nodeCenterXInParent + nodeHalf).toFloat(),
                        y + nodeHalf,
                    )
                    c.drawRect(rect, nodeOutPaint)
                } else {
                    val rect = RectF(
                        (metrics.nodeCenterXInParent - nodeHalf).toFloat(),
                        y - nodeHalf,
                        (metrics.nodeCenterXInParent + nodeHalf).toFloat(),
                        y + nodeHalf,
                    )
                    c.drawRect(rect, nodeInPaint)
                }
            }

            if (isOutgoing && chrome.showOutgoingRule) {
                val startX = (metrics.nodeCenterXInParent + nodeHalf).toFloat()
                val endX = metrics.outgoingRuleEndInParent.toFloat()
                c.drawLine(startX, y, endX, y, rulePaint)
            } else if (isOutgoing && chrome.showOutgoingShortDash) {
                c.drawLine(
                    (metrics.nodeCenterXInParent + nodeHalf).toFloat(),
                    y,
                    (metrics.nodeCenterXInParent + shortDashPx).toFloat(),
                    y,
                    rulePaint,
                )
            }
        }
    }
}