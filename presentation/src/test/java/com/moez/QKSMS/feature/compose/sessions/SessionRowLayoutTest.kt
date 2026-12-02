/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class SessionRowLayoutTest {

    @Test
    fun contentColumnStartsRightOfAxis() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dm = ctx.resources.displayMetrics
        dm.density = 1080f / 412f
        dm.densityDpi = (dm.density * 160).toInt()
        val row = android.view.LayoutInflater.from(ctx).inflate(
            R.layout.thread_session_message_row,
            FrameLayout(ctx),
            false,
        )
        val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        row.measure(wSpec, hSpec)
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)
        val col = row.findViewById<View>(R.id.sessionContentColumn)
        val expected =
            ctx.resources.getDimensionPixelSize(R.dimen.thread_session_margin_width) +
                ctx.resources.getDimensionPixelSize(R.dimen.thread_session_axis_column) +
                ctx.resources.getDimensionPixelSize(R.dimen.thread_session_content_gap)
        assertTrue("col.left=${col.left} expected~$expected", col.left >= expected - 3)
    }
}