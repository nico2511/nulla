/*
 * Copyright (C) 2026 nico2511
 *
 * This file is part of Nulla.
 */
package dev.octoshrimpy.quik.model

import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * Règle produit onglet **Maintenant** :
 * - **Personnes** : conversations non lues uniquement (lues = hors Maintenant, même si dernier message reçu).
 * - **Services** : pile OTP &lt; [OTP_MAX_AGE_MS] non acquitté ; autres SMS service jamais.
 */
object MaintenantPolicy {

    val OTP_MAX_AGE_MS: Long = TimeUnit.MINUTES.toMillis(10)

    private val OTP_KEYWORDS = Pattern.compile(
        "(?i)(code|otp|v[eé]rification|connexion|password|mot\\s*de\\s*passe)",
    )
    private val OTP_DIGITS = Pattern.compile("\\d{4,8}")

    fun containsOtpCode(text: String): Boolean {
        if (text.isBlank()) {
            return false
        }
        if (!OTP_KEYWORDS.matcher(text).find()) {
            return false
        }
        return OTP_DIGITS.matcher(text).find()
    }

    fun appearsInMaintenant(conversation: Conversation, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val message = conversation.lastMessage ?: return false
        return appearsInMaintenant(
            MaintenantConversationSnapshot(
                inboxBucket = InboxBucket.fromPersisted(conversation.inboxBucket),
                lastMessageId = message.id,
                lastMessageDate = message.date,
                lastMessageText = message.getText(),
                lastMessageFromMe = conversation.me,
                unread = conversation.unread,
                otpDismissedForMessageId = conversation.maintenantOtpDismissedMessageId,
            ),
            nowMillis,
        )
    }

    fun appearsInMaintenant(snapshot: MaintenantConversationSnapshot, nowMillis: Long): Boolean =
        when (snapshot.inboxBucket) {
            InboxBucket.PEOPLE -> appearsInMaintenantPeople(snapshot)
            InboxBucket.SERVICES -> appearsInMaintenantServices(snapshot, nowMillis)
            InboxBucket.NONE -> false
        }

    /** Personnes : non lues uniquement. */
    private fun appearsInMaintenantPeople(snapshot: MaintenantConversationSnapshot): Boolean =
        snapshot.unread

    /**
     * Services : uniquement OTP récent (< [OTP_MAX_AGE_MS]), non lu, non acquitté (lu / copie).
     */
    private fun appearsInMaintenantServices(
        snapshot: MaintenantConversationSnapshot,
        nowMillis: Long,
    ): Boolean {
        if (snapshot.lastMessageFromMe) {
            return false
        }
        if (!snapshot.unread) {
            return false
        }
        if (snapshot.otpDismissedForMessageId == snapshot.lastMessageId) {
            return false
        }
        if (!containsOtpCode(snapshot.lastMessageText)) {
            return false
        }
        val age = nowMillis - snapshot.lastMessageDate
        return age in 0 until OTP_MAX_AGE_MS
    }
}

data class MaintenantConversationSnapshot(
    val inboxBucket: InboxBucket,
    val lastMessageId: Long,
    val lastMessageDate: Long,
    val lastMessageText: String,
    val lastMessageFromMe: Boolean,
    val unread: Boolean,
    val otpDismissedForMessageId: Long = 0L,
)