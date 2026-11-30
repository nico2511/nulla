package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.MaintenantCalmStripPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenantCalmStripPolicyTest {

    @Test
    fun shown_onlyWhenMaintenantEmpty() {
        assertTrue(MaintenantCalmStripPolicy.shouldShowCalmStrip(peopleWaiting = 0, otpCardCount = 0))
    }

    @Test
    fun hidden_whenPeopleWaiting() {
        assertFalse(MaintenantCalmStripPolicy.shouldShowCalmStrip(peopleWaiting = 1, otpCardCount = 0))
    }

    @Test
    fun hidden_whenOtpPresent() {
        assertFalse(MaintenantCalmStripPolicy.shouldShowCalmStrip(peopleWaiting = 0, otpCardCount = 1))
    }

    @Test
    fun hidden_whenBothSignals() {
        assertFalse(MaintenantCalmStripPolicy.shouldShowCalmStrip(peopleWaiting = 2, otpCardCount = 3))
    }
}