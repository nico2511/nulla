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

    /** Ne modifie pas le layout des enfants (pas de measure/layout sur la liste visible). */
    fun checkMessageList(parent: RecyclerView): List<Violation> {
        val res = parent.resources
        val out = ArrayList<Violation>()
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child.findViewById<View>(R.id.sessionRowRoot) == null) continue
            if (child.width < (parent.width * 0.85f).toInt()) continue
            val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.text.isNullOrBlank() && child.findViewById<View>(R.id.sessionAttachments)?.visibility != View.VISIBLE) {
                continue
            }
            if (body.layout == null) continue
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