/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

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
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class SessionReadabilityContrastTest {

    @Test
    fun paperContrastMinimums() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.setTheme(R.style.AppTheme)
        SessionReadabilityAcceptance.assertContrastMinimums(ctx, "papier")
    }

    @Test
    fun graphiteContrastMinimums() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.setTheme(R.style.AppTheme_Graphite)
        SessionReadabilityAcceptance.assertContrastMinimums(ctx, "graphite")
    }

    @Test
    fun contrastReportValues() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.setTheme(R.style.AppTheme)
        val paper = SessionReadabilityAcceptance.measureContrasts(ctx)
        ctx.setTheme(R.style.AppTheme_Graphite)
        val graphite = SessionReadabilityAcceptance.measureContrasts(ctx)
        assertTrue(paper[0].ratio >= 7.0)
        assertTrue(paper[1].ratio >= 4.5)
        assertTrue(graphite[0].ratio >= 7.0)
        assertTrue(graphite[1].ratio >= 4.5)
    }
}