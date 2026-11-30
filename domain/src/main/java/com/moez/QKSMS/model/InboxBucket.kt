/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 *
 * Nulla is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package dev.octoshrimpy.quik.model

/**
 * Tri local Personnes / Services pour l’inbox Nulla.
 *
 * [NONE] : pas de correction manuelle — on applique [classifyAutomatically].
 */
enum class InboxBucket(val persistedValue: Int) {
    NONE(0),
    PEOPLE(1),
    SERVICES(2);

    companion object {
        fun fromPersisted(value: Int): InboxBucket =
            values().firstOrNull { it.persistedValue == value } ?: NONE
    }
}

object ConversationInboxClassifier {

    const val SHORT_CODE_MAX_DIGITS = 6

    /**
     * Règle produit : les groupes restent toujours dans Personnes.
     */
    fun isGroupConversation(conversation: Conversation): Boolean =
        conversation.recipients.size > 1

    fun classifyAutomatically(conversation: Conversation): InboxBucket =
        classifyFromAddress(
            address = conversation.recipients.firstOrNull()?.address.orEmpty(),
            hasContact = conversation.recipients.firstOrNull()?.contact != null,
            recipientCount = conversation.recipients.size,
        )

    /**
     * Classement automatique sur [address] (expéditeur brut), indépendamment du nom affiché.
     */
    fun classifyFromAddress(
        address: String,
        hasContact: Boolean,
        recipientCount: Int = 1,
    ): InboxBucket {
        if (recipientCount > 1) {
            return InboxBucket.PEOPLE
        }
        if (recipientCount == 0) {
            return InboxBucket.SERVICES
        }
        if (isAlphanumericSender(address)) {
            return InboxBucket.SERVICES
        }
        if (isShortCode(address)) {
            return if (hasContact) InboxBucket.PEOPLE else InboxBucket.SERVICES
        }
        return InboxBucket.PEOPLE
    }

    /**
     * Bucket effectif affiché (correction manuelle sauf pour les groupes).
     */
    fun effectiveBucket(conversation: Conversation): InboxBucket {
        if (isGroupConversation(conversation)) {
            return InboxBucket.PEOPLE
        }
        val override = InboxBucket.fromPersisted(conversation.inboxBucketOverride)
        if (override != InboxBucket.NONE) {
            return override
        }
        return classifyAutomatically(conversation)
    }

    fun lastMessageIsIncoming(conversation: Conversation): Boolean =
        conversation.lastMessage != null && !conversation.me

    /**
     * Maintenant : non lu, ou dernier message reçu (la personne attend une réponse).
     */
    fun appearsInMaintenant(conversation: Conversation): Boolean {
        if (conversation.lastMessage == null) {
            return false
        }
        return appearsInMaintenant(conversation.unread, conversation.me)
    }

    fun appearsInMaintenant(unread: Boolean, lastMessageFromMe: Boolean): Boolean =
        unread || !lastMessageFromMe

    fun isAlphanumericSender(address: String): Boolean =
        address.any { it.isLetter() }

    fun isShortCode(address: String): Boolean {
        if (isAlphanumericSender(address)) {
            return false
        }
        val digits = address.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return false
        }
        return digits.length <= SHORT_CODE_MAX_DIGITS
    }
}