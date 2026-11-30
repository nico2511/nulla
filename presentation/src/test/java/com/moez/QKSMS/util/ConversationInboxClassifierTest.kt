package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.ConversationInboxClassifier
import dev.octoshrimpy.quik.model.InboxBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationInboxClassifierTest {

    @Test
    fun alphanumericSender_isDetected() {
        assertTrue(ConversationInboxClassifier.isAlphanumericSender("LaBanque"))
        assertFalse(ConversationInboxClassifier.isAlphanumericSender("+33601020304"))
    }

    @Test
    fun shortCode_isDetected() {
        assertTrue(ConversationInboxClassifier.isShortCode("38601"))
        assertFalse(ConversationInboxClassifier.isShortCode("33601020304"))
        assertFalse(ConversationInboxClassifier.isShortCode("LaBanque"))
    }

    @Test
    fun shortCode_maxSixDigits() {
        assertEquals(6, ConversationInboxClassifier.SHORT_CODE_MAX_DIGITS)
        assertTrue(ConversationInboxClassifier.isShortCode("123456"))
        assertFalse(ConversationInboxClassifier.isShortCode("1234567"))
    }

    @Test
    fun maintenant_unreadOrLastMessageReceived() {
        assertTrue(ConversationInboxClassifier.appearsInMaintenant(unread = true, lastMessageFromMe = true))
        assertTrue(ConversationInboxClassifier.appearsInMaintenant(unread = false, lastMessageFromMe = false))
        assertFalse(ConversationInboxClassifier.appearsInMaintenant(unread = false, lastMessageFromMe = true))
    }

    @Test
    fun classifyAddress_rules() {
        assertEquals(InboxBucket.SERVICES, classifyAddress("COLISSIMO", hasContact = false))
        assertEquals(InboxBucket.SERVICES, classifyAddress("38601", hasContact = false))
        assertEquals(InboxBucket.SERVICES, classifyAddress("+33601020304", hasContact = false))
        assertEquals(InboxBucket.PEOPLE, classifyAddress("+33601020304", hasContact = true))
    }

    @Test
    fun manualOverrideValue_roundTrips() {
        assertEquals(InboxBucket.SERVICES, InboxBucket.fromPersisted(2))
        assertEquals(InboxBucket.NONE, InboxBucket.fromPersisted(99))
    }

    private fun classifyAddress(address: String, hasContact: Boolean): InboxBucket {
        return when {
            ConversationInboxClassifier.isAlphanumericSender(address) -> InboxBucket.SERVICES
            ConversationInboxClassifier.isShortCode(address) -> InboxBucket.SERVICES
            !hasContact -> InboxBucket.SERVICES
            else -> InboxBucket.PEOPLE
        }
    }
}