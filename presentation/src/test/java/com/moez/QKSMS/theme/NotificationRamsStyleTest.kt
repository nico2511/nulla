package dev.octoshrimpy.quik.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationRamsStyleTest {

    @Test
    fun notificationAccent_matchesMaquetteOrange() {
        assertEquals(RamsPalette.ACCENT, NotificationRamsStyle.ACCENT_COLOR)
    }
}