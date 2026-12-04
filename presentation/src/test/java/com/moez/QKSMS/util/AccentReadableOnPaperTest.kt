/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentReadableOnPaperTest {

    private val lightPaper = 0xFFECEBE6.toInt()

    @Test
    fun alreadyReadable_accentUnchanged() {
        val cobalt = AccentPresets.COBALT and 0xFFFFFF
        val adjusted = accentReadableOnPaper(cobalt, lightPaper)
        assertEquals(0xFF000000.toInt() or cobalt, adjusted)
        assertTrue(accentContrastRatio(adjusted, lightPaper) >= WCAG_RAMS_MARKER_ON_PAPER_MIN_RATIO)
    }

    @Test
    fun tooLight_accentDarkenedToWcagAaOnPaper() {
        val pale = 0xFFD6E8FF.toInt()
        val adjusted = accentReadableOnPaper(pale, lightPaper)
        assertTrue(accentContrastRatio(adjusted, lightPaper) >= WCAG_RAMS_MARKER_ON_PAPER_MIN_RATIO)
        assertTrue((adjusted and 0xFFFFFF) < (pale and 0xFFFFFF))
    }

    @Test
    fun allPresets_meetContrastOnLightPaper() {
        for (preset in AccentPresets.colors) {
            val onPaper = accentReadableOnPaper(preset, lightPaper)
            assertTrue(
                "preset ${formatAccentHex(preset)}",
                accentContrastRatio(onPaper, lightPaper) >= WCAG_RAMS_MARKER_ON_PAPER_MIN_RATIO,
            )
        }
    }
}