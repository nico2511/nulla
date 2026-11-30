package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.RamsHcardWaitMetaPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class RamsHcardWaitMetaPolicyTest {

    private val now = 1_700_000_000_000L

    @Test
    fun waitMeta_onlyForPeopleBucket() {
        assertTrue(RamsHcardWaitMetaPolicy.shouldShowWaitMeta(InboxBucket.PEOPLE))
        assertFalse(RamsHcardWaitMetaPolicy.shouldShowWaitMeta(InboxBucket.SERVICES))
    }

    @Test
    fun waitLabel_unreadIncomingWithinDay() {
        val recent = now - TimeUnit.MINUTES.toMillis(4)
        assertTrue(
            RamsHcardWaitMetaPolicy.shouldShowWaitLabel(
                unread = true,
                lastFromMe = false,
                lastMessageDate = recent,
                nowMillis = now,
            ),
        )
    }

    @Test
    fun waitLabel_hiddenForServicesStyleReadOrSent() {
        val recent = now - TimeUnit.MINUTES.toMillis(4)
        assertFalse(
            RamsHcardWaitMetaPolicy.shouldShowWaitLabel(
                unread = false,
                lastFromMe = false,
                lastMessageDate = recent,
                nowMillis = now,
            ),
        )
        assertFalse(
            RamsHcardWaitMetaPolicy.shouldShowWaitLabel(
                unread = true,
                lastFromMe = true,
                lastMessageDate = recent,
                nowMillis = now,
            ),
        )
    }
}