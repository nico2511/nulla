/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

/**
 * Détection locale de codes OTP / vérification (FR + EN), mot-clé avant ou après le nombre.
 */
object OtpMessageDetection {

    private val KEYWORD = Regex(
        "(?i)(?:code|otp|one[\\s-]?time|v[ée]rification|verification|" +
            "connexion|login|validation|password|mot\\s+de\\s+passe)",
    )

    /** G-123456 ou 123456 (4 à 8 chiffres). */
    private val CODE_TOKEN = Regex("(?i)\\b(?:G-)?(\\d{4,8})\\b")

    private const val WINDOW_CHARS = 72

    fun extractCode(text: String): String? {
        if (text.isBlank() || !KEYWORD.containsMatchIn(text)) return null
        val keywordRanges = KEYWORD.findAll(text).map { it.range }.toList()
        if (keywordRanges.isEmpty()) return null

        var best: Pair<String, Int>? = null
        for (match in CODE_TOKEN.findAll(text)) {
            val digits = match.groupValues[1]
            if (!isPlausibleCode(digits, text, match.range)) continue
            val dist = keywordRanges.minOf { distance(match.range, it) }
            if (dist > WINDOW_CHARS) continue
            if (best == null || dist < best.second) {
                best = digits to dist
            }
        }
        return best?.first
    }

    private fun distance(a: IntRange, b: IntRange): Int = when {
        a.last < b.first -> b.first - a.last
        b.last < a.first -> a.first - b.last
        else -> 0
    }

    private fun isPlausibleCode(digits: String, fullText: String, range: IntRange): Boolean {
        if (digits.length !in 4..8) return false
        if (digits.length == 4 && digits.toIntOrNull() in 1900..2100) {
            val ctx = contextWindow(fullText, range)
            if (!KEYWORD.containsMatchIn(ctx)) return false
            if (Regex("(?i)rendez-vous|rdv|année|year|en\\s+$digits").containsMatchIn(ctx)) {
                return false
            }
        }
        val ctx = contextWindow(fullText, range, pad = 12)
        if (Regex("""(?i)\d+\s*€""").containsMatchIn(ctx)) return false
        if (Regex("(?i)(?:commande|order|n°|ref|réf|#)\\s*#?\\s*\\d").containsMatchIn(ctx) &&
            !KEYWORD.containsMatchIn(ctx)
        ) {
            return false
        }
        return true
    }

    private fun contextWindow(text: String, range: IntRange, pad: Int = WINDOW_CHARS): String {
        val start = (range.first - pad).coerceAtLeast(0)
        val end = (range.last + pad + 1).coerceAtMost(text.length)
        return text.substring(start, end)
    }
}