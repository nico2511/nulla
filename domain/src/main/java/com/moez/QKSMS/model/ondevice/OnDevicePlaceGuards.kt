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

    private val ROLE_AT = Regex(
        "(?i)\\b(?:au|à la|aux|chez|à l')\\s+" +
            "(réceptionniste|gardien|gardienne|voisin|voisine|concierge|accueil|" +
            "livreur|livreuse|facteur|factrice|porter|gérant|gérante|standard|standardiste)\\b",
    )

    private val ROLE_NOUNS = setOf(
        "réceptionniste",
        "gardien",
        "gardienne",
        "voisin",
        "voisine",
        "concierge",
        "accueil",
        "livreur",
        "livreuse",
        "facteur",
        "factrice",
        "porter",
        "gérant",
        "gérante",
        "standard",
        "standardiste",
    )

    fun isColloquialPlace(raw: String): Boolean {
        val norm = raw.trim().lowercase(FR).replace(Regex("\\s+"), " ")
        if (norm.isEmpty()) return true
        if (isPersonOrRoleAt(norm)) return true
        return COLLOQUIAL.any { norm == it || norm.endsWith(" $it") || norm.startsWith("$it ") }
    }

    /** « au réceptionniste », « chez le gardien » : personne/rôle, pas une adresse. */
    fun isPersonOrRoleAt(raw: String): Boolean {
        val norm = raw.trim().lowercase(FR).replace(Regex("\\s+"), " ")
        if (ROLE_AT.containsMatchIn(norm)) return true
        val stripped = norm.replace(Regex("(?i)^(au|à la|aux|chez|à l')\\s+"), "").trim()
        val head = stripped.split(Regex("\\s+")).firstOrNull().orEmpty()
        return head in ROLE_NOUNS
    }

    fun isStreetLike(raw: String): Boolean {
        val lower = raw.lowercase(FR)
        return Regex("(?i)\\b\\d{1,4}\\s").containsMatchIn(raw) ||
            listOf("rue", "avenue", "boulevard", "bd ", "allée", "impasse", "place", "chemin", "route")
                .any { lower.contains(it) }
    }

    /**
     * Adresse exploitable pour « Itinéraire » : numéro + type de voie + nom, et/ou CP 5 chiffres + ville.
     */
    fun hasNavigablePostalAddress(raw: String): Boolean {
        val text = raw.trim()
        if (text.isBlank()) return false
        if (isColloquialPlace(text) || isPersonOrRoleAt(text)) return false
        val streetBlock = Regex(
            "(?i)\\b\\d{1,4}\\s*(?:bis|ter)?\\s*" +
                "(?:rue|avenue|av\\.?|bd|boulevard|allée|impasse|place|chem\\.?|chemin|route)\\s+" +
                "[\\p{L}\\d'’\\- ]{2,}",
        )
        if (streetBlock.containsMatchIn(text)) return true
        val postalCity = Regex("(?i)\\b\\d{5}\\s+[\\p{L}\\- ]{2,}")
        return postalCity.containsMatchIn(text) && isStreetLike(text)
    }
}