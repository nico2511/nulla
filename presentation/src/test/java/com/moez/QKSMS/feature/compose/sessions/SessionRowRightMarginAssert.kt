/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.graphics.Rect
import android.view.View
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue

object SessionRowRightMarginAssert {

    /** Marge droite attendue quand la rangée occupe toute la largeur utile du fil. */
    fun assertOtpRowContainedInRow(row: View) {
        val maxRight = maxRightInRow(row)
        assertViewRightWithin(row.findViewById(R.id.sessionDetectedRoot), maxRight, "carte OTP")
        assertViewRightWithin(row.findViewById(R.id.sessionDetectedAdd), maxRight, "bouton Copier")
        assertViewRightWithin(row.findViewById(R.id.sessionContentColumn), maxRight, "colonne contenu")
    }

    fun assertContentColumnWithinMargin(row: View, label: String = "colonne contenu") {
        assertViewRightWithin(row.findViewById(R.id.sessionContentColumn), maxRightInRow(row), label)
    }

    private fun maxRightInRow(row: View): Int {
        val marginEnd = row.resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        return row.width - marginEnd
    }

    fun assertWithinScreenMargin(view: View, screenWidthPx: Int, label: String) {
        val bounds = Rect()
        val visible = view.getGlobalVisibleRect(bounds)
        assertTrue("$label invisible", visible)
        val marginEnd = view.resources.getDimensionPixelSize(R.dimen.thread_session_screen_margin_end)
        val maxRight = screenWidthPx - marginEnd
        assertTrue(
            "$label déborde: right=${bounds.right} > max=$maxRight",
            bounds.right <= maxRight + 1,
        )
    }

    private fun assertViewRightWithin(view: View?, maxRight: Int, label: String) {
        if (view == null || view.visibility == View.GONE) return
        assertTrue(
            "$label déborde: right=${view.right} > max=$maxRight (rowW=${view.rootView.width})",
            view.right <= maxRight + 1,
        )
    }
}