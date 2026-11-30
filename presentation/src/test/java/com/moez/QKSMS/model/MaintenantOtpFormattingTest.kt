/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MaintenantOtpFormattingTest {

    @Test
    fun formatsSixDigitCodeWithSpace() {
        assertEquals("482 917", MaintenantOtpFormatting.formatCodeForDisplay("482917"))
    }

    @Test
    fun expiresLabelUsesMinutes() {
        assertEquals("S'efface dans 4 min", MaintenantOtpFormatting.expiresLabel(4 * 60_000))
    }
}