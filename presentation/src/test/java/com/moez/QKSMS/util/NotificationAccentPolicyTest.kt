package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.NotificationAccentPolicy
import dev.octoshrimpy.quik.theme.NotificationRamsStyle
import dev.octoshrimpy.quik.theme.RamsPalette
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationAccentPolicyTest {

    private val threadBlue = 0xFF3366CC.toInt()

    @Test
    fun defaultOrange_whenFreeOnPlay() {
        assertEquals(
            NotificationRamsStyle.ACCENT_COLOR,
            NotificationAccentPolicy.resolveAccentColor(
                defaultRamsAccent = NotificationRamsStyle.ACCENT_COLOR,
                threadAccentColor = threadBlue,
                enforcementEnabled = true,
                proUnlocked = false,
            ),
        )
    }

    @Test
    fun threadAccent_whenProUnlockedOnPlay() {
        assertEquals(
            threadBlue,
            NotificationAccentPolicy.resolveAccentColor(
                defaultRamsAccent = RamsPalette.ACCENT,
                threadAccentColor = threadBlue,
                enforcementEnabled = true,
                proUnlocked = true,
            ),
        )
    }

    @Test
    fun threadAccent_whenFossNoEnforcement() {
        assertEquals(
            threadBlue,
            NotificationAccentPolicy.resolveAccentColor(
                defaultRamsAccent = RamsPalette.ACCENT,
                threadAccentColor = threadBlue,
                enforcementEnabled = false,
                proUnlocked = false,
            ),
        )
    }
}