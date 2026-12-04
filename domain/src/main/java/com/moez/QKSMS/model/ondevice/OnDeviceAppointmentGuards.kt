/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import java.util.regex.Pattern

/** Garde-fous RDV : pas de domaine comme titre, date explicite obligatoire. */
object OnDeviceAppointmentGuards {

    private val HOST_LIKE = Pattern.compile(
        "(?i)^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+(?:[a-z]{2,24})(?::\\d+)?$",
    )

    private val DAY_MONTH = Pattern.compile(
        "(?i)\\b\\d{1,2}\\s+(?:janv(?:ier)?|févr(?:ier)?|fevr(?:ier)?|mars|avr(?:il)?|mai|" +
            "juin|juil(?:let)?|août|aout|sept(?:embre)?|oct(?:obre)?|nov(?:embre)?|" +
            "déc(?:embre)?|decembre)\\b",
    )

    fun isHostLikeLabel(label: String): Boolean {
        val trimmed = label.trim().removePrefix("www.")
        if (trimmed.isEmpty()) return false
        if (!trimmed.contains('.')) return false
        if (HOST_LIKE.matcher(trimmed).matches()) return true
        val host = trimmed.substringBefore('/').substringBefore(':')
        return HOST_LIKE.matcher(host).matches()
    }

    /** Date calendaire ou jour relatif explicite (pas une simple URL ou une livraison). */
    fun hasExplicitDateInText(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase()
        if (lower.contains("après-demain") || lower.contains("après demain")) return true
        if (lower.contains("demain")) return true
        if (lower.contains("aujourd'hui") || lower.contains("ce soir") || lower.contains("ce matin")) return true
        if (Pattern.compile("(?i)\\b\\d{1,2}/\\d{1,2}(?:/\\d{2,4})?\\b").matcher(text).find()) return true
        if (Pattern.compile(
                "(?i)\\ble\\s+\\d{1,2}\\s+(?:janv|févr|fevr|mars|avr|mai|juin|juil|août|aout|sept|oct|nov|déc|decembre|décembre)",
            ).matcher(text).find()
        ) {
            return true
        }
        if (DAY_MONTH.matcher(text).find()) return true
        val hasWeekday = Pattern.compile(
            "(?i)\\b(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche)\\b",
        ).matcher(text).find()
        if (hasWeekday && Pattern.compile("(?i)\\b(rdv|rendez-vous|retrouv|consultation|doctolib)\\b").matcher(text).find()) {
            return true
        }
        if (hasWeekday && Pattern.compile("(?i)\\b(?:midi|\\d{1,2}\\s*h(?:\\s*\\d{1,2})?|\\d{1,2}:\\d{2})\\b").matcher(text).find()) {
            return true
        }
        return false
    }

    fun qualifiesForThreadCard(entity: DetectionEntity, messageText: String): Boolean {
        if (entity.kind != Kind.APPOINTMENT) return true
        if (entity.calendarStartMillis == null) return false
        if (entity.threadTimeLabel.isNullOrBlank()) return false
        if (!hasExplicitDateInText(messageText)) return false
        val title = entity.calendarTitle.orEmpty()
        if (title.isNotBlank() && isHostLikeLabel(title)) return false
        return true
    }
}