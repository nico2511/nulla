package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeSendSlotPolicyTest {

    @Test
    fun micWhenEmptyRamsDock() {
        assertTrue(
            ComposeSendSlotPolicy.showsMic(
                ramsDock = true,
                canSend = false,
                attachmentCount = 0,
                scheduledMillis = 0L,
            ),
        )
    }

    @Test
    fun sendWhenTextOrAttachments() {
        assertFalse(
            ComposeSendSlotPolicy.showsMic(
                ramsDock = true,
                canSend = true,
                attachmentCount = 0,
                scheduledMillis = 0L,
            ),
        )
        assertFalse(
            ComposeSendSlotPolicy.showsMic(
                ramsDock = true,
                canSend = false,
                attachmentCount = 1,
                scheduledMillis = 0L,
            ),
        )
    }
}