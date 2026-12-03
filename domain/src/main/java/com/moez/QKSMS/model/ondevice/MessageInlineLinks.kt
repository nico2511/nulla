/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import java.util.regex.Pattern

/** Détection locale de liens / tel / mail pour le corps de message (sans TextClassifier ni Linkify). */
object MessageInlineLinks {

    data class Match(
        val start: Int,
        val end: Int,
        val openUri: String,
    )

    private val HTTP_URL = Pattern.compile("(?i)\\b(https?://[^\\s<>\"']+)")
    private val WWW_URL = Pattern.compile("(?i)\\b(www\\.[^\\s<>\"']+)")
    private val BARE_DOMAIN_URL = Pattern.compile(
        "(?i)\\b((?:[a-z0-9][-a-z0-9]*\\.)+(?:fr|eu|com|net|org)(?:/[^\\s<>\"']*)?)",
    )
    private val EMAIL = Pattern.compile(
        "(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b",
    )
    private val FR_PHONE = Pattern.compile(
        "(?<!\\d)(?:(?:\\+33|0033)\\s*|0)\\s*[1-9](?:[\\s.-]?\\d{2}){4}(?!\\d)",
    )

    fun findAll(text: String): List<Match> {
        if (text.isBlank()) return emptyList()
        val occupied = BooleanArray(text.length)
        val out = ArrayList<Match>()
        collectHttp(text, occupied, out)
        collectPattern(WWW_URL, text, occupied, out) { raw ->
            val trimmed = trimTrailingPunct(raw)
            val url = "https://$trimmed"
            if (OnDeviceLinkGuards.isUserFacingHttpUrl(url)) "https://$trimmed" else null
        }
        collectPattern(BARE_DOMAIN_URL, text, occupied, out) { raw ->
            val trimmed = trimTrailingPunct(raw)
            val url = "https://$trimmed"
            if (OnDeviceLinkGuards.isUserFacingHttpUrl(url)) url else null
        }
        collectPattern(EMAIL, text, occupied, out) { raw ->
            "mailto:${raw.trim()}"
        }
        collectPattern(FR_PHONE, text, occupied, out) { raw ->
            val compact = raw.replace("\\s".toRegex(), "")
            when {
                compact.startsWith("+") -> "tel:$compact"
                compact.startsWith("0") -> "tel:+33${compact.drop(1)}"
                else -> "tel:$compact"
            }
        }
        return out.sortedBy { it.start }
    }

    private fun collectHttp(text: String, occupied: BooleanArray, out: MutableList<Match>) {
        val m = HTTP_URL.matcher(text)
        while (m.find()) {
            val start = m.start()
            val raw = trimTrailingPunct(m.group().orEmpty())
            if (raw.isEmpty() || !claim(occupied, start, start + raw.length)) continue
            if (!OnDeviceLinkGuards.isUserFacingHttpUrl(raw)) continue
            out += Match(start, start + raw.length, raw)
        }
    }

    private fun collectPattern(
        pattern: Pattern,
        text: String,
        occupied: BooleanArray,
        out: MutableList<Match>,
        toUri: (String) -> String?,
    ) {
        val m = pattern.matcher(text)
        while (m.find()) {
            val raw = m.group(1) ?: m.group()
            val trimmed = trimTrailingPunct(raw.orEmpty())
            if (trimmed.isEmpty()) continue
            val start = m.start(1).takeIf { it >= 0 } ?: m.start()
            val end = start + trimmed.length
            if (!claim(occupied, start, end)) continue
            val uri = toUri(trimmed) ?: continue
            out += Match(start, end, uri)
        }
    }

    private fun claim(occupied: BooleanArray, start: Int, end: Int): Boolean {
        if (start < 0 || end > occupied.size || start >= end) return false
        for (i in start until end) if (occupied[i]) return false
        for (i in start until end) occupied[i] = true
        return true
    }

    private fun trimTrailingPunct(raw: String): String =
        raw.trimEnd('.', ',', ';', ')', ']', '»', '"', '\'')
}