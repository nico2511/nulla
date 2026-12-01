/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Corpus « SMS réels » et cas limites : aucun appel ne doit lever d'exception.
 */
class OnDeviceDetectionRobustnessTest {

    private val corpus = listOf(
        "",
        " ",
        "\n\t",
        "Amazon : votre colis 123-4567890-1234567 est en route",
        "La Poste : FR123456789FR",
        "BNP : virement de 10 € effectué",
        "Crédit Agricole : code 123456 ne le communiquez pas",
        "Doctolib RDV demain 9h30 12 rue des Lilas",
        "SNCF : train retardé, départ 25h ???",
        "OTP connexion : 445566",
        "Digicode 0000",
        "Voir www.amazon.fr sans https",
        "http://",
        "Call 06 12 34 56 78",
        "Demain 99:99 au café",
        "Le 31/02 à 10h",
        "Le 0 janvier",
        "livré en 3h",
        "Commande n° 10 h",
        "31/12 sans année → janvier",
        "Le 12 décembre à 25h",
        "🙂".repeat(200),
        "Texte avec emoji combinant \uD83D\uDE00 fin",
        "A".repeat(50_000),
        "MMS",
        "null",
        "<html>www.test.com</html>",
        "Après-demain après-demain 11h",
        "Chez Café-Gare demain 10h30",
        "Suivi : 1",
        "{\n\"code\":\"1234\"\n}",
    )

    @Test
    fun corpus_never_throws() {
        for (text in corpus) {
            val rules = OnDeviceFrenchRules.detect(text)
            assertNotNull(rules)
            val engine = OnDeviceDetectionEngine.detectInText(text)
            assertNotNull(engine)
            OnDeviceDetectionEngine.threadCard(1L, engine)
            ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        }
    }

    @Test
    fun invalid_hours_do_not_crash() {
        val invalid = listOf(
            "Demain 25h",
            "RDV 99:99",
            "À 30h45",
        )
        for (text in invalid) {
            OnDeviceFrenchRules.detect(text)
        }
    }

    @Test
    fun invalid_hours_rejected() {
        assertNull(OnDeviceFrenchRules.detect("Demain 25h").firstOrNull { it.kind == dev.octoshrimpy.quik.model.ondevice.Kind.APPOINTMENT && it.threadTimeLabel == "25:00" })
        val badColon = OnDeviceFrenchRules.detect("RDV 99:99")
        assertTrue(badColon.none { it.threadTimeLabel == "99:99" })
    }

    @Test
    fun merge_mms_on_empty() {
        val merged = ConversationMemoryExtractor.mergeWithMms(emptyList(), 3)
        assertTrue(merged.isNotEmpty())
    }
}