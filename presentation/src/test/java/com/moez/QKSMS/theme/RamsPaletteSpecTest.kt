package dev.octoshrimpy.quik.theme

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Palette contract for Rams (clar / sombre) — valeurs alignées sur res/values/colors.xml.
 */
class RamsPaletteSpecTest {

    @Test
    fun lightRamsTokens() {
        assertEquals(0xFFECEBE6.toInt(), RamsPalette.LIGHT_BACKGROUND)
        assertEquals(0xFFF7F6F2.toInt(), RamsPalette.LIGHT_SURFACE)
        assertEquals(0xFFE2E0D9.toInt(), RamsPalette.LIGHT_SURFACE_MUTED)
        assertEquals(0xFF1A1A18.toInt(), RamsPalette.LIGHT_INK)
        assertEquals(0xFFC8C6BE.toInt(), RamsPalette.LIGHT_BORDER)
        assertEquals(0xFFE8541E.toInt(), RamsPalette.ACCENT)
        assertEquals(0xFF2E7D52.toInt(), RamsPalette.STATUS_POSITIVE)
    }

    @Test
    fun darkRamsTokens() {
        assertEquals(0xFF1C1C1A.toInt(), RamsPalette.DARK_BACKGROUND)
        assertEquals(0xFF262624.toInt(), RamsPalette.DARK_SURFACE)
        assertEquals(0xFF3A3936.toInt(), RamsPalette.DARK_BORDER)
        assertEquals(0xFFECEBE6.toInt(), RamsPalette.DARK_INK)
        assertEquals(0xFFB0B0B0.toInt(), RamsPalette.DARK_TEXT_META)
        assertEquals(0xFFECEBE6.toInt(), RamsPalette.DARK_DOCK_INK)
    }

    @Test
    fun lightMetaAndDockInk() {
        assertEquals(0xFF5F5E58.toInt(), RamsPalette.LIGHT_TEXT_META)
        assertEquals(0xFF1A1A18.toInt(), RamsPalette.LIGHT_DOCK_INK)
    }
}