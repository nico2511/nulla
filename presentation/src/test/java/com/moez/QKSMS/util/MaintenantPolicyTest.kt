package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.MaintenantConversationSnapshot
import dev.octoshrimpy.quik.model.MaintenantPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class MaintenantPolicyTest {

    private val now = 1_700_000_000_000L

    @Test
    fun personUnread_appearsInMaintenant() {
        assertTrue(MaintenantPolicy.appearsInMaintenant(peopleSnapshot(unread = true, lastMessageFromMe = false), now))
        assertTrue(MaintenantPolicy.appearsInMaintenant(peopleSnapshot(unread = true, lastMessageFromMe = true), now))
    }

    @Test
    fun personRead_lastIncoming_excluded() {
        val snapshot = peopleSnapshot(unread = false, lastMessageFromMe = false)
        assertFalse(MaintenantPolicy.appearsInMaintenant(snapshot, now))
    }

    @Test
    fun personResponded_lastSentAndRead() {
        val snapshot = peopleSnapshot(unread = false, lastMessageFromMe = true)
        assertFalse(MaintenantPolicy.appearsInMaintenant(snapshot, now))
    }

    @Test
    fun serviceOtpRecent_appearsInMaintenant() {
        val snapshot = serviceOtpSnapshot(
            messageAgeMs = TimeUnit.MINUTES.toMillis(2),
            unread = true,
        )
        assertTrue(MaintenantPolicy.containsOtpCode(snapshot.lastMessageText))
        assertTrue(MaintenantPolicy.appearsInMaintenant(snapshot, now))
    }

    @Test
    fun serviceOtpFifteenMinutesOld_hiddenFromMaintenant() {
        val snapshot = serviceOtpSnapshot(
            messageAgeMs = TimeUnit.MINUTES.toMillis(15),
            unread = true,
        )
        assertFalse(MaintenantPolicy.appearsInMaintenant(snapshot, now))
    }

    @Test
    fun servicePackage_neverInMaintenant() {
        val snapshot = MaintenantConversationSnapshot(
            inboxBucket = InboxBucket.SERVICES,
            lastMessageId = 10L,
            lastMessageDate = now - TimeUnit.MINUTES.toMillis(1),
            lastMessageText = "Votre colis COLISSIMO arrivera demain.",
            lastMessageFromMe = false,
            unread = true,
        )
        assertFalse(MaintenantPolicy.containsOtpCode(snapshot.lastMessageText))
        assertFalse(MaintenantPolicy.appearsInMaintenant(snapshot, now))
    }

    private fun peopleSnapshot(unread: Boolean, lastMessageFromMe: Boolean) =
        MaintenantConversationSnapshot(
            inboxBucket = InboxBucket.PEOPLE,
            lastMessageId = 1L,
            lastMessageDate = now - TimeUnit.HOURS.toMillis(1),
            lastMessageText = "Salut",
            lastMessageFromMe = lastMessageFromMe,
            unread = unread,
        )

    private fun serviceOtpSnapshot(messageAgeMs: Long, unread: Boolean) =
        MaintenantConversationSnapshot(
            inboxBucket = InboxBucket.SERVICES,
            lastMessageId = 2L,
            lastMessageDate = now - messageAgeMs,
            lastMessageText = "Votre code de verification est 582914. Ne le partagez pas.",
            lastMessageFromMe = false,
            unread = unread,
        )
}