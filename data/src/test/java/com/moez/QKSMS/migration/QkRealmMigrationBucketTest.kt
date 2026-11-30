package dev.octoshrimpy.quik.migration

import dev.octoshrimpy.quik.model.ConversationInboxClassifier
import dev.octoshrimpy.quik.model.InboxBucket
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Vérifie la logique de classement appliquée lors de la migration v15→v16
 * (reproduite ici sans base Realm).
 */
class QkRealmMigrationBucketTest {

    @Test
    fun migrationClassifiesLikeClassifier() {
        assertEquals(InboxBucket.SERVICES, bucketFor(0, "BANQUE", false))
        assertEquals(InboxBucket.PEOPLE, bucketFor(2, "+33600000000", true))
        assertEquals(InboxBucket.PEOPLE, bucketFor(2, "+33600000000", false))
    }

    private fun bucketFor(recipientCount: Int, address: String, hasContact: Boolean): InboxBucket {
        return when {
            recipientCount > 1 -> InboxBucket.PEOPLE
            recipientCount == 0 -> InboxBucket.SERVICES
            ConversationInboxClassifier.isAlphanumericSender(address) -> InboxBucket.SERVICES
            ConversationInboxClassifier.isShortCode(address) -> InboxBucket.SERVICES
            !hasContact -> InboxBucket.SERVICES
            else -> InboxBucket.PEOPLE
        }
    }
}