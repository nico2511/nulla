package dev.octoshrimpy.quik.theme

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tokens issus de docs/maquettes/sources/v5-rams-dock/dock.css et v5-univers/rams.css.
 */
class RamsMaquetteDockTokensTest {

    @Test
    fun dockPalette_matchesMaquetteCss() {
        assertEquals(0xFFE2E0D9.toInt(), RamsPalette.LIGHT_SURFACE_MUTED)
        assertEquals(0xFFC8C6BE.toInt(), RamsPalette.LIGHT_BORDER)
        assertEquals(0xFF1A1A18.toInt(), RamsPalette.LIGHT_INK)
        assertEquals(0xFFE8541E.toInt(), RamsPalette.ACCENT)
        assertEquals(0xFFF7F6F2.toInt(), RamsPalette.LIGHT_SURFACE)
    }
}