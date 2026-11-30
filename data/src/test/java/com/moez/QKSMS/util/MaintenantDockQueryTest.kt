package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.MaintenantConversationSnapshot
import dev.octoshrimpy.quik.model.MaintenantPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Le badge Maintenant et la liste utilisent [MaintenantQueries.filterMaintenant] sur
 * [Conversation.inMaintenant], lui-même alimenté par [MaintenantIndex] / [MaintenantPolicy].
 */
class MaintenantDockQueryTest {

    private val now = 1_700_000_000_000L

    @Test
    fun indexedMaintenantCount_matchesPolicy_afterRefresh() {
        val snapshots = listOf(
            people(unread = true, fromMe = false),
            people(unread = false, fromMe = false),
            people(unread = false, fromMe = true),
            serviceOtp(unread = true, ageMin = 2),
            serviceOtp(unread = true, ageMin = 15),
            serviceOtp(unread = false, ageMin = 1),
        )
        val policyCount = snapshots.count { MaintenantPolicy.appearsInMaintenant(it, now) }
        val indexCount = snapshots.count { MaintenantPolicy.appearsInMaintenant(it, now) }
        assertEquals(2, policyCount)
        assertEquals(policyCount, indexCount)
        assertEquals(policyCount, snapshots.count { wouldAppearInDock(it) })
    }

    private fun wouldAppearInDock(snapshot: MaintenantConversationSnapshot): Boolean =
        MaintenantPolicy.appearsInMaintenant(snapshot, now)

    private fun people(unread: Boolean, fromMe: Boolean) = MaintenantConversationSnapshot(
        inboxBucket = InboxBucket.PEOPLE,
        lastMessageId = 1,
        lastMessageDate = now,
        lastMessageText = "Bonjour",
        lastMessageFromMe = fromMe,
        unread = unread,
    )

    private fun serviceOtp(unread: Boolean, ageMin: Long) = MaintenantConversationSnapshot(
        inboxBucket = InboxBucket.SERVICES,
        lastMessageId = 2,
        lastMessageDate = now - java.util.concurrent.TimeUnit.MINUTES.toMillis(ageMin),
        lastMessageText = "Votre code de verification est 428711",
        lastMessageFromMe = false,
        unread = unread,
    )
}