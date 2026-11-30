/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

object MaintenantOtpFormatting {

    fun formatCodeForDisplay(code: String): String {
        val digits = code.filter { it.isDigit() }
        return when {
            digits.length == 6 -> "${digits.take(3)} ${digits.takeLast(3)}"
            digits.length == 8 -> "${digits.take(4)} ${digits.takeLast(4)}"
            else -> code
        }
    }

    fun metaLine(messageText: String, timeLabel: String): String {
        val kind = when {
            messageText.contains("connexion", ignoreCase = true) -> "Code de connexion"
            messageText.contains("vérification", ignoreCase = true) ||
                messageText.contains("verification", ignoreCase = true) -> "Code de vérification"
            messageText.contains("otp", ignoreCase = true) -> "Code OTP"
            else -> "Code"
        }
        return "$kind · $timeLabel"
    }

    fun expiresLabel(expiresInMs: Long): String {
        val minutes = ((expiresInMs + 59_999) / 60_000).toInt().coerceAtLeast(0)
        return when (minutes) {
            0 -> "S'efface bientôt"
            1 -> "S'efface dans 1 min"
            else -> "S'efface dans $minutes min"
        }
    }
}