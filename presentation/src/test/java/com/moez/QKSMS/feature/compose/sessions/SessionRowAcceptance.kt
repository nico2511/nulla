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
        val out = ArrayList<Violation>()
        val widthSpec = View.MeasureSpec.makeMeasureSpec(parent.width, View.MeasureSpec.EXACTLY)
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            (child.layoutParams as? RecyclerView.LayoutParams)?.width = parent.width
            child.measure(widthSpec, heightSpec)
            if (child.measuredWidth < (parent.width * 0.98f).toInt()) continue
            child.layout(0, 0, child.measuredWidth, child.measuredHeight)
            child.findViewById<View>(R.id.sessionRowRoot)?.let { rowRoot ->
                val rowW = View.MeasureSpec.makeMeasureSpec(child.measuredWidth, View.MeasureSpec.EXACTLY)
                val rowH = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                rowRoot.measure(rowW, rowH)
                rowRoot.layout(0, 0, rowRoot.measuredWidth, rowRoot.measuredHeight)
            }
            if (child.findViewById<View>(R.id.sessionRowRoot) == null) continue
            val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.text.isNullOrBlank() && child.findViewById<View>(R.id.sessionAttachments)?.visibility != View.VISIBLE) {
                continue
            }
            val quoteExcerpt = child.findViewById<TextView>(R.id.sessionQuoteExcerpt)
            listOf(body, quoteExcerpt).forEach { textView ->
                if (textView == null || textView.visibility != View.VISIBLE) return@forEach
                if (textView.layout == null && !textView.text.isNullOrBlank()) {
                    val width = child.width - child.paddingLeft - child.paddingRight
                    val wSpec = View.MeasureSpec.makeMeasureSpec(width.coerceAtLeast(200), View.MeasureSpec.EXACTLY)
                    val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                    textView.measure(wSpec, hSpec)
                    textView.layout(
                        textView.left,
                        textView.top,
                        textView.left + textView.measuredWidth,
                        textView.top + textView.measuredHeight,
                    )
                }
            }
            val metrics = SessionRowLayoutMetrics.measureRow(parent, child, res, childOffsetX = 0) ?: continue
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