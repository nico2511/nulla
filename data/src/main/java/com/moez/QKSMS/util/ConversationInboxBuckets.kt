/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.ConversationInboxClassifier
import dev.octoshrimpy.quik.model.InboxBucket
import io.realm.Realm

object ConversationInboxBuckets {

    fun refreshBucket(realm: Realm, conversation: Conversation) {
        val effective = ConversationInboxClassifier.effectiveBucket(conversation)
        conversation.inboxBucket = effective.persistedValue
        MaintenantIndex.refresh(realm, conversation)
    }

    fun refreshAllWithoutOverride(realm: Realm) {
        realm.where(Conversation::class.java)
            .equalTo("inboxBucketOverride", InboxBucket.NONE.persistedValue)
            .findAll()
            .forEach { conversation -> refreshBucket(realm, conversation) }
        MaintenantIndex.refreshAll(realm)
    }

    fun setOverride(realm: Realm, conversationId: Long, override: InboxBucket) {
        val conversation = realm.where(Conversation::class.java)
            .equalTo("id", conversationId)
            .findFirst() ?: return
        conversation.inboxBucketOverride = override.persistedValue
        refreshBucket(realm, conversation)
    }
}