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

    private const val SHORT_CODE_MAX_DIGITS = 6
    private val RECENT_SERVICE_WINDOW_MS = 7L * 24 * 60 * 60 * 1000

    /**
     * Règle produit : les groupes restent toujours dans Personnes.
     */
    fun isGroupConversation(conversation: Conversation): Boolean =
        conversation.recipients.size > 1

    fun classifyAutomatically(conversation: Conversation): InboxBucket {
        if (isGroupConversation(conversation)) {
            return InboxBucket.PEOPLE
        }
        val recipient = conversation.recipients.firstOrNull() ?: return InboxBucket.SERVICES
        val address = recipient.address
        if (isAlphanumericSender(address)) {
            return InboxBucket.SERVICES
        }
        if (isShortCode(address)) {
            return InboxBucket.SERVICES
        }
        if (recipient.contact == null) {
            return InboxBucket.SERVICES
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

    fun appearsInMaintenant(
        conversation: Conversation,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val bucket = effectiveBucket(conversation)
        return when (bucket) {
            InboxBucket.SERVICES -> {
                val date = conversation.date
                date > 0 && date >= nowMillis - RECENT_SERVICE_WINDOW_MS
            }
            InboxBucket.PEOPLE -> conversation.unread && !conversation.me
            InboxBucket.NONE -> false
        }
    }

    fun isAlphanumericSender(address: String): Boolean =
        address.any { it.isLetter() }

    fun isShortCode(address: String): Boolean {
        val digits = address.filter { it.isDigit() }
        if (digits.length != address.length || digits.isEmpty()) {
            return false
        }
        return digits.length <= SHORT_CODE_MAX_DIGITS
    }
}