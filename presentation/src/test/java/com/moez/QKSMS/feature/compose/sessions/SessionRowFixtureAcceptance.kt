/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.TextView
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue

object SessionRowFixtureAcceptance {

    fun assertCamilleRowsAtWidth(context: Context, widthPx: Int) {
        val inflater = LayoutInflater.from(context)
        val violations = ArrayList<String>()
        CamilleRouxSessionFixture.messages().forEach { fake ->
            if (!fake.incoming || fake.text.isBlank()) return@forEach
            val item = inflater.inflate(R.layout.thread_session_message_row, FrameLayout(context), false)
            val wSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            item.findViewById<TextView>(R.id.sessionRowBody).text = fake.text
            val vcardHost = item.findViewById<View>(R.id.sessionVcardHost)
            if (fake.showVcard && vcardHost != null) {
                item.findViewById<View>(R.id.sessionAttachments).visibility = View.VISIBLE
                vcardHost.visibility = View.VISIBLE
                SessionVcardCompact.bind(vcardHost)
            }
            item.measure(wSpec, hSpec)
            item.layout(0, 0, item.measuredWidth, item.measuredHeight)
            val minCol = SessionRowLayoutMetrics.minContentColumnLeftPx(context.resources)
            val colLeft = SessionRowLayoutMetrics.contentColumnLeftInRow(item)
            if (colLeft < minCol - 2) {
                violations += "msg ${fake.id} colL=$colLeft (≥ $minCol)"
            }
        }
        assertTrue(violations.joinToString("; "), violations.isEmpty())
    }
}
