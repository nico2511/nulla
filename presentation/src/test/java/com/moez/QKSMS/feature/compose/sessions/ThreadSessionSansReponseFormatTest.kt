/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "fr-rFR", application = Application::class, manifest = Config.NONE)
class ThreadSessionSansReponseFormatTest {

    @Test
    fun waitLabel_minutesHoursDays() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        ctx.setTheme(R.style.AppTheme)
        assertEquals(
            "45 min",
            ThreadSessionSansReponseFormat.formatWaitLabel(ctx, 45 * 60_000L),
        )
        assertEquals(
            "14 h",
            ThreadSessionSansReponseFormat.formatWaitLabel(ctx, 875 * 60_000L),
        )
        assertEquals(
            "2 j",
            ThreadSessionSansReponseFormat.formatWaitLabel(ctx, 49 * 3_600_000L),
        )
    }
}