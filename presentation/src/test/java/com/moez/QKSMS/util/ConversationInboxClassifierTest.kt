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
        assertTrue(ConversationInboxClassifier.isAlphanumericSender("AMAZON"))
        assertTrue(ConversationInboxClassifier.isAlphanumericSender("Ameli"))
        assertFalse(ConversationInboxClassifier.isAlphanumericSender("+33601020304"))
    }

    @Test
    fun shortCode_isDetectedAfterNormalization() {
        assertTrue(ConversationInboxClassifier.isShortCode("38601"))
        assertTrue(ConversationInboxClassifier.isShortCode("38015"))
        assertTrue(ConversationInboxClassifier.isShortCode("+38015"))
        assertTrue(ConversationInboxClassifier.isShortCode("38 015"))
        assertFalse(ConversationInboxClassifier.isShortCode("33601020304"))
        assertFalse(ConversationInboxClassifier.isShortCode("+33612345678"))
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
    fun classifyFromAddress_productRules() {
        assertEquals(
            InboxBucket.SERVICES,
            ConversationInboxClassifier.classifyFromAddress("38015", hasContact = false),
        )
        assertEquals(
            InboxBucket.SERVICES,
            ConversationInboxClassifier.classifyFromAddress("AMAZON", hasContact = false),
        )
        assertEquals(
            InboxBucket.SERVICES,
            ConversationInboxClassifier.classifyFromAddress("Ameli", hasContact = false),
        )
        assertEquals(
            InboxBucket.PEOPLE,
            ConversationInboxClassifier.classifyFromAddress("+33612345678", hasContact = false),
        )
        assertEquals(
            InboxBucket.PEOPLE,
            ConversationInboxClassifier.classifyFromAddress("+33612345678", hasContact = true),
        )
        assertEquals(
            InboxBucket.PEOPLE,
            ConversationInboxClassifier.classifyFromAddress("38015", hasContact = true),
        )
    }

    @Test
    fun manualOverrideValue_roundTrips() {
        assertEquals(InboxBucket.SERVICES, InboxBucket.fromPersisted(2))
        assertEquals(InboxBucket.NONE, InboxBucket.fromPersisted(99))
    }
}