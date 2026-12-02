/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue

/** Aucune rangée ne chevauche la suivante (lecture seule sur la liste). */
object SessionRowStackingAcceptance {

    data class Violation(val index: Int, val message: String)

    fun check(list: RecyclerView, minRowHeightPx: Int = 24): List<Violation> {
        if (list.childCount < 2) return emptyList()
        val rows = (0 until list.childCount).map { list.getChildAt(it) }
        val out = ArrayList<Violation>()
        rows.forEachIndexed { i, row ->
            if (row.height < minRowHeightPx && row.findViewById<View>(R.id.sessionRowRoot) != null) {
                out += Violation(i, "hauteur rangée ${row.height}px < $minRowHeightPx")
            }
        }
        for (i in 0 until rows.size - 1) {
            val a = rows[i]
            val b = rows[i + 1]
            if (b.top < a.bottom - 1) {
                out += Violation(
                    i,
                    "chevauchement: bottom[$i]=${a.bottom} > top[${i + 1}]=${b.top}",
                )
            }
        }
        return out
    }

    fun assertNoOverlappingRows(list: RecyclerView) {
        val v = check(list)
        assertTrue(v.joinToString("; ") { "#${it.index} ${it.message}" }, v.isEmpty())
    }
}