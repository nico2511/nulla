/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.crash

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class, manifest = Config.NONE)
class NullaCrashReporterBannerTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        File(app.filesDir, "crash_reports").listFiles()?.forEach { it.delete() }
        app.getSharedPreferences("nulla_crash_reporter", 0).edit().clear().commit()
        NullaCrashReporter.installEarly(app)
        NullaCrashReporter.finishInstall(app)
    }

    @Test
    fun recordHandled_doesNotShowBanner() {
        NullaCrashReporter.recordHandled("memory_strip", "empty_capsules")
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }

    @Test
    fun recordComposeFinish_doesNotShowBanner() {
        NullaCrashReporter.recordComposeFinish("compose_no_recipients")
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }

    @Test
    fun processExit_other_doesNotShowBanner() {
        NullaCrashReporter.recordProcessExitForTests(app, "OTHER")
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }

    @Test
    fun processExit_userRequested_doesNotShowBanner() {
        NullaCrashReporter.recordProcessExitForTests(app, "USER_REQUESTED")
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }

    @Test
    fun processExit_packageUpdated_doesNotShowBanner() {
        NullaCrashReporter.recordProcessExitForTests(app, "PACKAGE_UPDATED")
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }

    @Test
    fun processExit_crash_showsBanner_untilDismissed() {
        NullaCrashReporter.recordProcessExitForTests(app, "CRASH")
        assertTrue(NullaCrashReporter.shouldShowCrashBanner(app))
        NullaCrashReporter.dismissCrashBanner(app)
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }

    @Test
    fun reconcile_clearsStaleBannerFlagWithoutWorthyReport() {
        app.getSharedPreferences("nulla_crash_reporter", 0)
            .edit()
            .putBoolean("show_crash_banner", true)
            .commit()
        NullaCrashReporter.recordProcessExitForTests(app, "OTHER")
        NullaCrashReporter.finishInstall(app)
        assertFalse(NullaCrashReporter.shouldShowCrashBanner(app))
    }
}