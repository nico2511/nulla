/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.crash

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class NullaCrashReporterTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        val dir = File(app.filesDir, "crash_reports")
        dir.listFiles()?.forEach { it.delete() }
        NullaCrashReporter.installEarly(app)
        NullaCrashReporter.setLastComposeThreadId(22L)
    }

    @Test
    fun recordHandled_writesReadableReportWithThreadId() {
        NullaCrashReporter.recordHandled(
            "test",
            "unit write",
            RuntimeException("boom"),
        )
        val text = NullaCrashReporter.latestReportText(app)
        assertNotNull(text)
        assertTrue(text!!.contains("kind=handled"))
        assertTrue(text.contains("composeThreadId=22"))
        assertTrue(text.contains("boom"))
        assertTrue(text.contains("unit write"))
    }
}