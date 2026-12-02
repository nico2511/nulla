/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnDeviceMemorySampleTextsTest {

    @Test fun sampleLinkDomainsProduceMemoryCapsule() {
        val samples = listOf(
            "Consultez exemple-boutique.test pour valider",
            "https://demo-banque.test/espace",
            "Suivez sur suivi-colis.example/d/abc123",
        )
        for (text in samples) {
            val entities = OnDeviceFrenchRules.detect(text)
            assertTrue("link in: $text", entities.any { it.kind == Kind.LINK })
            val caps = OnDeviceDetectionEngine.memoryCapsules(listOf(text))
            assertFalse("capsules for: $text", caps.isEmpty())
        }
    }

    @Test fun sampleCodeAndDateProduceMemory() {
        val codeText = "Votre code XY99ZZ01 pour valider l'opération"
        assertTrue(
            OnDeviceFrenchRules.detect(codeText).any { it.kind == Kind.OTP },
        )
        val dateText = "Rappel important pour le 30/11"
        assertTrue(
            OnDeviceFrenchRules.detect(dateText).any { it.kind == Kind.APPOINTMENT },
        )
        val caps = OnDeviceDetectionEngine.memoryCapsules(listOf(codeText, dateText))
        assertTrue(caps.size >= 2)
    }
}