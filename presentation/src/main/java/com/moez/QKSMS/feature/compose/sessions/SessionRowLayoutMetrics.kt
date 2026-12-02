/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Rect
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.R

/** Métriques de rangée séances pour la décoration et les tests d'acceptation. */
object SessionRowLayoutMetrics {

    data class RowMetrics(
        val axisCenterXInParent: Int,
        val nodeCenterXInParent: Int,
        val nodeCenterYInParent: Int,
        val firstLineCenterYInParent: Int,
        val incomingTextLeftInParent: Int,
        val outgoingRuleEndInParent: Int,
        val outgoingBodyLineStartInParent: Int,
        val showNode: Boolean,
        val isOutgoing: Boolean,
    )

    private const val TAG_KEY = 0x73657373 // 'sess'

    fun storeChromeOnRow(rowRoot: View, chrome: ThreadSessionEngine.MessageChrome, isOutgoing: Boolean) {
        rowRoot.setTag(TAG_KEY, chrome to isOutgoing)
    }

    fun chromeFromRow(rowRoot: View): Pair<ThreadSessionEngine.MessageChrome, Boolean>? {
        @Suppress("UNCHECKED_CAST")
        return rowRoot.getTag(TAG_KEY) as? Pair<ThreadSessionEngine.MessageChrome, Boolean>
    }

    fun axisCenterX(parent: View, resources: android.content.res.Resources): Int {
        return parent.left + parent.paddingLeft + resources.getDimensionPixelSize(R.dimen.thread_session_axis_x)
    }

    fun measureRow(
        parent: View,
        child: View,
        resources: android.content.res.Resources,
        childOffsetX: Int? = null,
    ): RowMetrics? {
        val rowRoot = child.findViewById<View>(R.id.sessionRowRoot) ?: return null
        val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: return null
        val chromePair = chromeFromRow(rowRoot) ?: return null
        val (chrome, isOutgoing) = chromePair

        val axisDimen = resources.getDimensionPixelSize(R.dimen.thread_session_axis_x)
        val axisX = parent.paddingLeft + axisDimen
        val column = child.findViewById<View>(R.id.sessionContentColumn)
        val baseX = childOffsetX ?: child.left
        val textLeft = baseX + rowRoot.left + column.left
        val nodeAnchor = nodeAnchorText(child, isOutgoing, body)
        val firstLineCenterY = firstLineCenterYInChild(child, rowRoot, column, nodeAnchor)
        val ruleGap = resources.getDimensionPixelSize(R.dimen.thread_session_outgoing_rule_gap)
        val ruleEnd = outgoingRuleEndInParent(child, rowRoot, column, body, ruleGap, baseX)
        val bodyLineStart = outgoingBodyLineStartInParent(child, rowRoot, column, body, baseX)

        return RowMetrics(
            axisCenterXInParent = axisX,
            nodeCenterXInParent = axisX,
            nodeCenterYInParent = firstLineCenterY,
            firstLineCenterYInParent = firstLineCenterY,
            incomingTextLeftInParent = textLeft,
            outgoingRuleEndInParent = ruleEnd,
            outgoingBodyLineStartInParent = bodyLineStart,
            showNode = chrome.showAxisNode,
            isOutgoing = isOutgoing,
        )
    }

    fun alignMarginTimeToFirstLine(rowRoot: View) {
        val margin = rowRoot.findViewById<TextView>(R.id.sessionMarginTime) ?: return
        val body = rowRoot.findViewById<TextView>(R.id.sessionRowBody) ?: return
        val layout = body.layout ?: return
        if (layout.lineCount == 0) return
        val bodyTop = body.top + body.paddingTop + layout.getLineTop(0)
        val baseline = bodyTop + layout.getLineBaseline(0) - margin.textSize * 0.25f
        val marginTop = (baseline - margin.textSize).toInt().coerceAtLeast(0)
        val lp = margin.layoutParams as? android.view.ViewGroup.MarginLayoutParams ?: return
        if (lp.topMargin != marginTop) {
            lp.topMargin = marginTop
            margin.layoutParams = lp
        }
    }

    private fun firstLineCenterYInChild(row: View, rowRoot: View, column: View, body: TextView): Int {
        val layout = body.layout ?: return row.top + rowRoot.top + column.top + body.top + body.height / 2
        if (layout.lineCount == 0) return row.top + rowRoot.top + column.top + body.top + body.height / 2
        val top = row.top + rowRoot.top + column.top + body.top + body.paddingTop + layout.getLineTop(0)
        val bottom = row.top + rowRoot.top + column.top + body.top + body.paddingTop + layout.getLineBottom(0)
        return (top + bottom) / 2
    }

    private fun nodeAnchorText(row: View, isOutgoing: Boolean, body: TextView): TextView {
        if (!isOutgoing) return body
        val quote = row.findViewById<View>(R.id.sessionQuote)
        val excerpt = row.findViewById<TextView>(R.id.sessionQuoteExcerpt)
        return if (quote.isVisible && !excerpt.text.isNullOrBlank()) excerpt else body
    }

    private fun outgoingRuleEndInParent(
        row: View,
        rowRoot: View,
        column: View,
        body: TextView,
        ruleGapPx: Int,
        baseX: Int,
    ): Int = outgoingBodyLineStartInParent(row, rowRoot, column, body, baseX) - ruleGapPx

    private fun outgoingBodyLineStartInParent(
        row: View,
        rowRoot: View,
        column: View,
        body: TextView,
        baseX: Int,
    ): Int {
        val layout = body.layout ?: return baseX + rowRoot.left + column.left + body.left
        if (layout.lineCount == 0) return baseX + rowRoot.left + column.left + body.left
        val lineLeft = layout.getLineLeft(0)
        return baseX + rowRoot.left + column.left + body.left + body.paddingLeft + lineLeft.toInt()
    }

    fun contentColumnLeftInRow(child: View): Int {
        val rowRoot = child.findViewById<View>(R.id.sessionRowRoot) ?: return 0
        val column = child.findViewById<View>(R.id.sessionContentColumn) ?: return 0
        return rowRoot.left + column.left
    }

    fun minContentColumnLeftPx(resources: android.content.res.Resources): Int {
        return resources.getDimensionPixelSize(R.dimen.thread_session_margin_width) +
            resources.getDimensionPixelSize(R.dimen.thread_session_axis_column) +
            resources.getDimensionPixelSize(R.dimen.thread_session_content_gap)
    }

    fun contentColumnBoundsInParent(row: View): Rect {
        val column = row.findViewById<View>(R.id.sessionContentColumn) ?: return Rect()
        return Rect(
            row.left + column.left,
            row.top + column.top,
            row.left + column.right,
            row.top + column.bottom,
        )
    }
}