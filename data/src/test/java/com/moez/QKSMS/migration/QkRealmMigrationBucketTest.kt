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
        assertEquals(
            InboxBucket.SERVICES,
            ConversationInboxClassifier.classifyFromAddress("BANQUE", hasContact = false),
        )
        assertEquals(
            InboxBucket.PEOPLE,
            ConversationInboxClassifier.classifyFromAddress("+33600000000", hasContact = true),
        )
        assertEquals(
            InboxBucket.PEOPLE,
            ConversationInboxClassifier.classifyFromAddress("+33600000000", hasContact = false),
        )
        assertEquals(
            InboxBucket.SERVICES,
            ConversationInboxClassifier.classifyFromAddress("38015", hasContact = false),
        )
    }
}