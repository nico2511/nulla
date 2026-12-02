/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue

/** Mesures de rangée à largeur fixe (hors scroll RecyclerView). */
object SessionRowFixtureAcceptance {

    fun assertCamilleRowsAtWidth(context: Context, widthPx: Int) {
        val inflater = LayoutInflater.from(context)
        val violations = ArrayList<String>()
        CamilleRouxSessionFixture.messages().forEach { fake ->
            val item = inflater.inflate(R.layout.thread_session_message_row, FrameLayout(context), false)
            val wSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            val body = item.findViewById<TextView>(R.id.sessionRowBody)
            body.text = fake.text
            if (fake.showVcard) {
                item.findViewById<View>(R.id.sessionAttachments).visibility = View.VISIBLE
                item.findViewById<View>(R.id.sessionVcardHost).visibility = View.VISIBLE
                SessionVcardCompact.bind(item.findViewById(R.id.sessionVcardHost))
            }
            item.measure(wSpec, hSpec)
            item.layout(0, 0, item.measuredWidth, item.measuredHeight)
            if (!fake.incoming || fake.text.isBlank()) return@forEach
            val minCol = SessionRowLayoutMetrics.minContentColumnLeftPx(context.resources)
            val colLeft = SessionRowLayoutMetrics.contentColumnLeftInRow(item)
            if (colLeft < minCol - 2) {
                violations += "msg ${fake.id} colL=$colLeft (≥ $minCol)"
            }
        }
        assertTrue(violations.joinToString("; "), violations.isEmpty())
    }
}