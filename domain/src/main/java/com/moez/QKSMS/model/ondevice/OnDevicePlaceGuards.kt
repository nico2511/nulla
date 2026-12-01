/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import java.util.Locale

/**
 * Exclut les « lieux » conversationnels (pas des adresses cartographiables).
 */
object OnDevicePlaceGuards {

    private val FR = Locale.FRANCE

    private val COLLOQUIAL = listOf(
        "au téléphone",
        "à le téléphone",
        "par téléphone",
        "au tel",
        "par tel",
        "à la maison",
        "chez moi",
        "à moi",
        "à la maison",
        "au travail",
        "au bureau",
        "à l'appart",
        "à l'appartement",
        "à la place",
        "à la place de",
        "à ma place",
        "à ta place",
        "à sa place",
        "à notre place",
        "à votre place",
        "en visio",
        "en visioconférence",
        "en visioconference",
        "à distance",
        "en ligne",
        "sur skype",
        "sur zoom",
        "sur teams",
    )

    fun isColloquialPlace(raw: String): Boolean {
        val norm = raw.trim().lowercase(FR).replace(Regex("\\s+"), " ")
        if (norm.isEmpty()) return true
        return COLLOQUIAL.any { norm == it || norm.endsWith(" $it") || norm.startsWith("$it ") }
    }

    fun isStreetLike(raw: String): Boolean {
        val lower = raw.lowercase(FR)
        return Regex("(?i)\\b\\d{1,4}\\s").containsMatchIn(raw) ||
            listOf("rue", "avenue", "boulevard", "bd ", "allée", "impasse", "place", "chemin", "route")
                .any { lower.contains(it) }
    }
}