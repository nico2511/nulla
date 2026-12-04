/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import android.provider.Telephony
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockBadgeFiltersTest {

    @Test
    fun allReadIncoming_doNotCount() {
        val conv = Conversation(id = 1).apply {
            lastMessage = Message().apply {
                type = Message.TYPE_SMS
                boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
                read = true
            }
        }
        assertFalse(DockBadgeFilters.countsForPersonnesOrServicesBadge(conv))
    }

    @Test
    fun unreadOutgoing_doNotCount() {
        val conv = Conversation(id = 2).apply {
            lastMessage = Message().apply {
                type = Message.TYPE_SMS
                boxId = Telephony.Sms.MESSAGE_TYPE_SENT
                read = false
            }
        }
        assertFalse(DockBadgeFilters.countsForPersonnesOrServicesBadge(conv))
    }

    @Test
    fun unreadIncoming_counts() {
        val conv = Conversation(id = 3).apply {
            recipients.add(Recipient().apply { address = "+33600000001" })
            lastMessage = Message().apply {
                type = Message.TYPE_SMS
                boxId = Telephony.Sms.MESSAGE_TYPE_INBOX
                read = false
                body = "Code maquette boutique.test"
            }
        }
        assertTrue(DockBadgeFilters.countsForPersonnesOrServicesBadge(conv))
    }

    @Test
    fun servicesBucket_allReadYieldsZeroInFixture() {
        val fixtures = listOf(
            serviceConv(read = true, incoming = true),
            serviceConv(read = true, incoming = true),
            serviceConv(read = false, incoming = false),
        )
        val count = fixtures.count { DockBadgeFilters.countsForPersonnesOrServicesBadge(it) }
        assertEquals(0, count)
    }

    private fun serviceConv(read: Boolean, incoming: Boolean): Conversation =
        Conversation(id = 10).apply {
            inboxBucket = InboxBucket.SERVICES.persistedValue
            recipients.add(Recipient().apply { address = "bnb-dinan.fr" })
            lastMessage = Message().apply {
                type = Message.TYPE_SMS
                boxId = if (incoming) {
                    Telephony.Sms.MESSAGE_TYPE_INBOX
                } else {
                    Telephony.Sms.MESSAGE_TYPE_SENT
                }
                this.read = read
                body = "Maquette automate"
            }
        }
}