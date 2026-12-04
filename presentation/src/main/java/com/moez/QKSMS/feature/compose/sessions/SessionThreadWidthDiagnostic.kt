/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R

/** Mesures de largeur pour diagnostiquer un débordement fil Rams (logs / rapports). */
object SessionThreadWidthDiagnostic {

    data class Snapshot(
        val screenWidthPx: Int,
        val rootWidthPx: Int,
        val listWidthPx: Int,
        val listPaddingStartPx: Int,
        val listPaddingEndPx: Int,
        val listInnerWidthPx: Int,
        val listClipToPadding: Boolean,
        val rowWidthPx: Int,
        val rowRightPx: Int,
        val columnWidthPx: Int,
        val columnRightPx: Int,
        val bodyRightPx: Int,
        val cardRightPx: Int,
        val buttonRightPx: Int,
    ) {
        fun exceedsScreen(marginEndPx: Int): List<String> {
            val issues = mutableListOf<String>()
            if (rowRightPx > screenWidthPx) issues.add("rowRight=$rowRightPx > screen=$screenWidthPx")
            if (columnRightPx > rowRightPx) issues.add("columnRight=$columnRightPx > rowRight=$rowRightPx")
            if (bodyRightPx > rowRightPx) issues.add("bodyRight=$bodyRightPx > rowRight=$rowRightPx")
            if (cardRightPx > rowRightPx) issues.add("cardRight=$cardRightPx > rowRight=$rowRightPx")
            if (buttonRightPx > rowRightPx) issues.add("buttonRight=$buttonRightPx > rowRight=$rowRightPx")
            val maxContentRight = screenWidthPx - marginEndPx
            if (bodyRightPx > maxContentRight) {
                issues.add("bodyRight=$bodyRightPx > screen-margin=$maxContentRight")
            }
            if (cardRightPx > maxContentRight) {
                issues.add("cardRight=$cardRightPx > screen-margin=$maxContentRight")
            }
            if (buttonRightPx > maxContentRight) {
                issues.add("buttonRight=$buttonRightPx > screen-margin=$maxContentRight")
            }
            return issues
        }

        fun toReport(marginEndPx: Int): String = buildString {
            appendLine("screenWidthPx=$screenWidthPx")
            appendLine("rootWidthPx=$rootWidthPx")
            appendLine("list w=$listWidthPx pad=[$listPaddingStartPx, $listPaddingEndPx] inner=$listInnerWidthPx clipPad=$listClipToPadding")
            appendLine("row w=$rowWidthPx rightOnScreen=$rowRightPx")
            appendLine("column w=$columnWidthPx right=$columnRightPx")
            appendLine("bodyRight=$bodyRightPx cardRight=$cardRightPx buttonRight=$buttonRightPx")
            appendLine("maxAllowedContentRight=${screenWidthPx - marginEndPx}")
            val issues = exceedsScreen(marginEndPx)
            if (issues.isEmpty()) appendLine("exceeds: none") else issues.forEach { appendLine("exceeds: $it") }
        }
    }

    fun capture(
        screenWidthPx: Int,
        root: View,
        list: RecyclerView,
        row: View,
    ): Snapshot {
        val rootInWindow = IntArray(2)
        root.getLocationInWindow(rootInWindow)
        fun rightInRoot(view: View): Int {
            if (view.visibility == View.GONE) return 0
            val loc = IntArray(2)
            view.getLocationInWindow(loc)
            return (loc[0] - rootInWindow[0]) + view.width
        }
        fun rightInRow(id: Int): Int {
            val v = row.findViewById<View>(id) ?: return 0
            return rightInRoot(v)
        }
        val column = row.findViewById<View>(R.id.sessionContentColumn)
        val rowRight = rightInRoot(row)
        return Snapshot(
            screenWidthPx = screenWidthPx,
            rootWidthPx = root.width,
            listWidthPx = list.width,
            listPaddingStartPx = list.paddingLeft,
            listPaddingEndPx = list.paddingRight,
            listInnerWidthPx = SessionRowListLayout.recyclerInnerWidth(list),
            listClipToPadding = list.clipToPadding,
            rowWidthPx = row.width,
            rowRightPx = rowRight,
            columnWidthPx = column?.width ?: 0,
            columnRightPx = rightInRow(R.id.sessionContentColumn),
            bodyRightPx = rightInRow(R.id.sessionRowBody),
            cardRightPx = rightInRow(R.id.sessionDetectedRoot),
            buttonRightPx = rightInRow(R.id.sessionDetectedAdd),
        )
    }
}