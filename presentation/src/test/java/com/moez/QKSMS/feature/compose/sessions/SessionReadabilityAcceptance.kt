/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue

object SessionReadabilityAcceptance {

    data class ContrastSample(val label: String, val ratio: Double, val minRatio: Double)

    data class Violation(val position: Int, val message: String)

    fun measureContrasts(context: Context): List<ContrastSample> {
        val bg = SessionThemeReadableColors.threadBackground(context)
        val body = SessionThemeReadableColors.bodyInk(context)
        val meta = SessionThemeReadableColors.metaInk(context)
        return listOf(
            ContrastSample("corps", SessionWcagContrast.ratio(body, bg), 7.0),
            ContrastSample("méta", SessionWcagContrast.ratio(meta, bg), 4.5),
        )
    }

    fun formatContrastReport(context: Context, themeName: String): String {
        return buildString {
            appendLine("theme=$themeName background=#${hex(SessionThemeReadableColors.threadBackground(context))}")
            measureContrasts(context).forEach { s ->
                appendLine(
                    "${s.label}=${SessionWcagContrast.formatRatio(s.ratio)} (min ${s.minRatio}:1) " +
                        "fg=#${hex(if (s.label == "corps") SessionThemeReadableColors.bodyInk(context) else SessionThemeReadableColors.metaInk(context))}",
                )
            }
        }
    }

    fun assertContrastMinimums(context: Context, themeName: String) {
        val failures = measureContrasts(context).filter { it.ratio + 1e-6 < it.minRatio }
        assertTrue(
            "$themeName: ${failures.joinToString { "${it.label} ${SessionWcagContrast.formatRatio(it.ratio)}" }}",
            failures.isEmpty(),
        )
    }

    fun checkMessageList(parent: RecyclerView): List<Violation> {
        val res = parent.resources
        val out = ArrayList<Violation>()
        val widthSpec = View.MeasureSpec.makeMeasureSpec(parent.width, View.MeasureSpec.EXACTLY)
        val groupGap = res.getDimensionPixelSize(R.dimen.thread_session_row_gap_in_group)
        val authorGap = res.getDimensionPixelSize(R.dimen.thread_session_row_gap_between_authors)
        val ruleGap = res.getDimensionPixelSize(R.dimen.thread_session_outgoing_rule_gap)
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            child.measure(widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            if (child.measuredWidth < (parent.width * 0.92f).toInt()) continue
            child.layout(0, 0, child.measuredWidth, child.measuredHeight)
            val rowRoot = child.findViewById<View>(R.id.sessionRowRoot) ?: continue
            val body = child.findViewById<TextView>(R.id.sessionRowBody) ?: continue
            if (body.textSize != TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, res.displayMetrics)) {
                out += Violation(i, "corps ${body.textSize}px (attendu 16sp)")
            }
            if (body.lineSpacingMultiplier < 1.34f || body.lineSpacingMultiplier > 1.36f) {
                out += Violation(i, "interligne ${body.lineSpacingMultiplier} (attendu 1,35)")
            }
            if (body.maxEms > 0 && body.maxEms > 34) {
                out += Violation(i, "maxEms=${body.maxEms} (> 34)")
            }
            val metrics = SessionRowLayoutMetrics.measureRow(parent, child, res, childOffsetX = 0) ?: continue
            if (metrics.isOutgoing && metrics.showNode && body.layout != null && body.layout.lineCount > 0) {
                val bodyLineStart = metrics.outgoingBodyLineStartInParent
                if (metrics.outgoingRuleEndInParent > bodyLineStart - ruleGap) {
                    out += Violation(i, "filet sortant traverse le corps (fin=${metrics.outgoingRuleEndInParent} texte=$bodyLineStart)")
                }
            }
            val padBottom = child.paddingBottom
            if (padBottom > 0 && padBottom != groupGap && padBottom != authorGap) {
                out += Violation(i, "espacement bas ${padBottom}px (attendu $groupGap ou $authorGap)")
            }
        }
        return out
    }

    private fun hex(color: Int): String =
        String.format("%06X", 0xFFFFFF and color)
}