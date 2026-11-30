/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

/**
 * Carte OTP de la pile Maintenant (services &lt; 10 min, non acquittés).
 */
data class MaintenantOtpCard(
    val conversationId: Long,
    val title: String,
    val initials: String,
    val metaLine: String,
    val code: String,
    val codeDisplay: String,
    val messageDate: Long,
    val expiresInMs: Long,
    val elapsedFraction: Float,
    val indexOneBased: Int,
    val stackTotal: Int,
    val behindHint: String?,
)

data class MaintenantCalmTile(
    val conversationId: Long,
    val name: String,
    val lastMessageDate: Long,
)