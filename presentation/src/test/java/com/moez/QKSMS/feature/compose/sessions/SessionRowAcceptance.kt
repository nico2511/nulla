/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue

object SessionRowAcceptance {

    data class Violation(
        val position: Int,
        val message: String,
    )

    fun checkMessageList(parent: RecyclerView): List<Violation> {
        val res = parent.resources
        val dm = res.displayMetrics
        val textGapPx = res.getDimensionPixelSize(R.dimen.thread_session_content_gap)
        val out = ArrayList<Violation>()
        val widthSpec = View.MeasureSpec.makeMeasureSpec(parent.width, View.MeasureSpec.EXACTLY)
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            child.measure(
                widthSpec,
                View.MeasureSpec.makeMeasureSpec(child.height.coerceAtLeast(1), View.MeasureSpec.UNSPECIFIED),
            )
            child.layout(child.left, child.top, child.left + child.measuredWidth, child.top + child.measuredHeight)
            if (child.findViewById<View>(R.id.sessionRowRoot) == null) continue
            if (child.width < (parent.width * 0.85f).toInt()) continue
            val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.text.isNullOrBlank() && child.findViewById<View>(R.id.sessionAttachments)?.visibility != View.VISIBLE) {
                continue
            }
            if (body.layout == null && !body.text.isNullOrBlank()) {
                val width = child.width - child.paddingLeft - child.paddingRight
                val wSpec = View.MeasureSpec.makeMeasureSpec(width.coerceAtLeast(200), View.MeasureSpec.EXACTLY)
                val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                body.measure(wSpec, hSpec)
                body.layout(body.left, body.top, body.left + body.measuredWidth, body.top + body.measuredHeight)
            }
            val metrics = SessionRowLayoutMetrics.measureRow(parent, child, res) ?: continue
            val dx = kotlin.math.abs(metrics.nodeCenterXInParent - metrics.axisCenterXInParent)
            val dy = if (metrics.showNode) {
                kotlin.math.abs(metrics.nodeCenterYInParent - metrics.firstLineCenterYInParent)
            } else {
                0
            }
            if (metrics.showNode && dx > 2) {
                out += Violation(i, "Δx nœud/axe = $dx px (attendu ≤2)")
            }
            if (metrics.showNode && dy > 4) {
                out += Violation(i, "Δy nœud/1re ligne = $dy px (attendu ≤4)")
            }
            if (!metrics.isOutgoing && body.text.isNotBlank()) {
                val minLeft = metrics.axisCenterXInParent + textGapPx
                if (metrics.incomingTextLeftInParent < minLeft - 2) {
                    out += Violation(
                        i,
                        "texte entrant left=${metrics.incomingTextLeftInParent} < axe+gouttière ($minLeft)",
                    )
                }
            }
        }
        return out
    }

    fun assertMessageList(parent: RecyclerView) {
        val violations = checkMessageList(parent)
        assertTrue(
            violations.joinToString("; ") { "pos ${it.position}: ${it.message}" },
            violations.isEmpty(),
        )
    }
}