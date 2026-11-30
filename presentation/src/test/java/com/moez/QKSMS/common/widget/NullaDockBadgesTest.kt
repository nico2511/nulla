package dev.octoshrimpy.quik.common.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NullaDockBadgesTest {

    @Test
    fun badgeHidden_whenZero() {
        assertFalse(NullaDockBadges.shouldShowBadge(0))
    }

    @Test
    fun badgeVisible_whenUnread() {
        assertTrue(NullaDockBadges.shouldShowBadge(1))
        assertTrue(NullaDockBadges.shouldShowBadge(11))
    }
}