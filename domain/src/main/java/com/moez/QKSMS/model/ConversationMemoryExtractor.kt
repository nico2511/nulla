/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import java.util.Calendar
import java.util.Locale
import java.util.regex.Pattern

/**
 * Détection locale de « capsules » MÉMOIRE dans le fil SMS (sans réseau).
 */
object ConversationMemoryExtractor {

    enum class Kind { DIGICODE, RENDEZ_VOUS, MMS, LIEN }

    enum class TapAction { COPY, OPEN_CALENDAR, OPEN_LINK }

    data class Capsule(
        val kind: Kind,
        val keyLabel: String,
        val valueText: String,
        val copyPayload: String,
        val tapAction: TapAction,
        val calendarStartMillis: Long? = null,
        val calendarTitle: String? = null,
    )

    private val DIGICODE = Pattern.compile(
        "(?i)(?:digicode|code d['']accès|code d accès|code porte)" +
            "\\s*[:\\-]?\\s*([A-Za-z0-9#]{3,12})",
    )
    private val DIGICODE_SHORT = Pattern.compile(
        "(?i)\\bdigicode\\s+([A-Za-z0-9#]{3,12})\\b",
    )
  private val HOUR = Pattern.compile(
        "(?i)\\b(\\d{1,2})\\s*h(?:\\s*(\\d{1,2}))?\\b",
    )
    private val RENDEZ_VOUS_HINT = Pattern.compile(
        "(?i)(retrouv|rendez-vous|rdv|demain|au café|à la gare|gare)",
    )
    private val PLACE = Pattern.compile(
        "(?i)(?:au |à l'|chez )(cafe|café|gare)[^,.?\\n]{0,40}|" +
            "(?i)café de la gare",
    )

    fun fromMessageTexts(
        textsNewestFirst: List<String>,
        referenceTimeMillis: Long = System.currentTimeMillis(),
    ): List<Capsule> {
        val ordered = textsNewestFirst.asReversed()
        val capsules = mutableListOf<Capsule>()

        findDigicode(ordered)?.let(capsules::add)
        findRendezvous(ordered, referenceTimeMillis)?.let(capsules::add)
        findLink(ordered)?.let(capsules::add)

        return capsules.distinctBy { it.kind }.take(3)
    }

    fun mmsCapsule(imageCount: Int, locale: Locale = Locale.getDefault()): Capsule? {
        if (imageCount < 1) return null
        val value = when (imageCount) {
            1 -> if (locale.language == "fr") "1 photo" else "1 photo"
            else -> if (locale.language == "fr") "$imageCount photos" else "$imageCount photos"
        }
        return Capsule(
            kind = Kind.MMS,
            keyLabel = "mms",
            valueText = value,
            copyPayload = value,
            tapAction = TapAction.COPY,
        )
    }

    fun mergeWithMms(textCapsules: List<Capsule>, imageCount: Int): List<Capsule> {
        val mms = mmsCapsule(imageCount) ?: return textCapsules
        val without = textCapsules.filter { it.kind != Kind.MMS }
        return (without + mms).take(3)
    }

    private val HTTP_URL = Pattern.compile(
        "(?i)\\b(https?://[^\\s<>\"']+)",
    )

    private fun findLink(texts: List<String>): Capsule? {
        for (text in texts.asReversed()) {
            val matcher = HTTP_URL.matcher(text)
            if (!matcher.find()) continue
            val url = matcher.group(1)?.trimEnd('.', ',', ';', ')').orEmpty()
            if (url.isEmpty()) continue
            val host = runCatching {
                java.net.URI(url).host?.removePrefix("www.").orEmpty()
            }.getOrDefault("")
            val value = host.ifBlank { url }
            return Capsule(
                kind = Kind.LIEN,
                keyLabel = "lien",
                valueText = value,
                copyPayload = url,
                tapAction = TapAction.OPEN_LINK,
            )
        }
        return null
    }

    private fun findDigicode(texts: List<String>): Capsule? {
        for (text in texts.asReversed()) {
            DIGICODE.matcher(text).let { matcher ->
                if (matcher.find()) {
                    val code = matcher.group(1)?.trim().orEmpty()
                    if (code.isNotEmpty()) {
                        return Capsule(
                            kind = Kind.DIGICODE,
                            keyLabel = "digicode",
                            valueText = code,
                            copyPayload = code,
                            tapAction = TapAction.COPY,
                        )
                    }
                }
            }
            DIGICODE_SHORT.matcher(text).let { matcher ->
                if (matcher.find()) {
                    val code = matcher.group(1)?.trim().orEmpty()
                    if (code.isNotEmpty()) {
                        return Capsule(
                            kind = Kind.DIGICODE,
                            keyLabel = "digicode",
                            valueText = code,
                            copyPayload = code,
                            tapAction = TapAction.COPY,
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findRendezvous(texts: List<String>, referenceTimeMillis: Long): Capsule? {
        for (text in texts.asReversed()) {
            if (!RENDEZ_VOUS_HINT.matcher(text).find()) {
                continue
            }
            val hourMatcher = HOUR.matcher(text)
            if (!hourMatcher.find()) continue
            val hour = hourMatcher.group(1)?.toIntOrNull() ?: continue
            val minute = hourMatcher.group(2)?.toIntOrNull() ?: 0
            val timeLabel = if (minute == 0) "$hour h" else "$hour h${minute.toString().padStart(2, '0')}"
            val place = extractPlace(text)
            val value = when {
                place.isNotBlank() -> "$timeLabel · $place"
                else -> timeLabel
            }
            val startMs = resolveStartMillis(text, hour, minute, referenceTimeMillis)
            val title = place.ifBlank { timeLabel }
            return Capsule(
                kind = Kind.RENDEZ_VOUS,
                keyLabel = "rendez-vous",
                valueText = value,
                copyPayload = value,
                tapAction = TapAction.OPEN_CALENDAR,
                calendarStartMillis = startMs,
                calendarTitle = title,
            )
        }
        return null
    }

    private fun extractPlace(text: String): String {
        if (text.contains("café de la gare", ignoreCase = true)) {
            return "Café de la gare"
        }
        PLACE.matcher(text).let { m ->
            if (m.find()) {
                return m.group().trim()
                    .replace(Regex("(?i)^(au |à l'|chez )"), "")
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            }
        }
        return ""
    }

    private fun resolveStartMillis(
        text: String,
        hour: Int,
        minute: Int,
        referenceTimeMillis: Long,
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceTimeMillis
            if (text.contains("demain", ignoreCase = true)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}