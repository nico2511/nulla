/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.util

import dev.octoshrimpy.quik.extensions.anyOf
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.MaintenantPolicy
import io.realm.Realm

object MaintenantIndex {

    fun refresh(realm: Realm, conversation: Conversation, nowMillis: Long = System.currentTimeMillis()) {
        conversation.inMaintenant = MaintenantPolicy.appearsInMaintenant(conversation, nowMillis)
    }

    fun refreshAll(realm: Realm, nowMillis: Long = System.currentTimeMillis()) {
        realm.where(Conversation::class.java)
            .findAll()
            .forEach { conversation -> refresh(realm, conversation, nowMillis) }
    }

    fun dismissOtpForLastMessage(realm: Realm, conversationId: Long) {
        val conversation = realm.where(Conversation::class.java)
            .equalTo("id", conversationId)
            .findFirst() ?: return
        conversation.lastMessage?.let { message ->
            conversation.maintenantOtpDismissedMessageId = message.id
        }
        refresh(realm, conversation)
    }

    fun refreshForConversationIds(realm: Realm, conversationIds: Collection<Long>, nowMillis: Long = System.currentTimeMillis()) {
        if (conversationIds.isEmpty()) return
        realm.where(Conversation::class.java)
            .anyOf("id", conversationIds.toLongArray())
            .findAll()
            .forEach { conversation -> refresh(realm, conversation, nowMillis) }
    }
}