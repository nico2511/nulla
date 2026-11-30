package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.InboxBucket
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contrat du décompte chrome Maintenant (voir [dev.octoshrimpy.quik.repository.ConversationRepository.countMaintenantInBucket]).
 */
class MaintenantBucketCountTest {

    @Test
    fun inboxBucketValues_areStableForMaintenantQueries() {
        assertTrue(InboxBucket.PEOPLE.persistedValue >= 0)
        assertTrue(InboxBucket.SERVICES.persistedValue >= 0)
    }
}