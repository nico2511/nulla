/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.crash

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashBannerEligibilityTest {

    @Test
    fun exitReason_crash_andAnr_showBanner() {
        assertTrue(CrashBannerEligibility.exitReasonLabelShowsBanner("CRASH"))
        assertTrue(CrashBannerEligibility.exitReasonLabelShowsBanner("CRASH_NATIVE"))
        assertTrue(CrashBannerEligibility.exitReasonLabelShowsBanner("ANR"))
    }

    @Test
    fun exitReason_userOtherPackageUpdate_doNotShowBanner() {
        assertFalse(CrashBannerEligibility.exitReasonLabelShowsBanner("USER_REQUESTED"))
        assertFalse(CrashBannerEligibility.exitReasonLabelShowsBanner("OTHER"))
        assertFalse(CrashBannerEligibility.exitReasonLabelShowsBanner("PACKAGE_UPDATED"))
        assertFalse(CrashBannerEligibility.exitReasonLabelShowsBanner("EXIT_SELF"))
        assertFalse(CrashBannerEligibility.exitReasonLabelShowsBanner("LOW_MEMORY"))
    }

    @Test
    fun reportText_uncaught_showsBanner() {
        val text = """
            kind=uncaught
            version=0.2.80
        """.trimIndent()
        assertTrue(CrashBannerEligibility.reportTextShowsBanner(text))
    }

    @Test
    fun reportText_handledOrComposeFinish_doNotShowBanner() {
        assertFalse(
            CrashBannerEligibility.reportTextShowsBanner("kind=handled\ncompose_finish"),
        )
        assertFalse(
            CrashBannerEligibility.reportTextShowsBanner("kind=compose_finish\n"),
        )
        assertFalse(
            CrashBannerEligibility.reportTextShowsBanner("kind=process_exit\nexitReason=OTHER\n"),
        )
        assertFalse(
            CrashBannerEligibility.reportTextShowsBanner(
                "kind=process_exit\nexitReason=PACKAGE_UPDATED\n",
            ),
        )
    }

    @Test
    fun reportText_processExitCrash_showsBanner() {
        val text = """
            kind=process_exit
            exitReason=CRASH
        """.trimIndent()
        assertTrue(CrashBannerEligibility.reportTextShowsBanner(text))
    }
}