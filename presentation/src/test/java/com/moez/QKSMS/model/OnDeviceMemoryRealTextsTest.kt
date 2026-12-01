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

class OnDeviceMemoryRealTextsTest {

    @Test fun nicolasLinkDomainsProduceMemoryCapsule() {
        val samples = listOf(
            "Consultez b-friday.fr pour valider",
            "https://hellobank.fr/espace",
            "Suivez sur amzn.eu/d/abc123",
        )
        for (text in samples) {
            val entities = OnDeviceFrenchRules.detect(text)
            assertTrue("link in: $text", entities.any { it.kind == Kind.LINK })
            val caps = OnDeviceDetectionEngine.memoryCapsules(listOf(text))
            assertFalse("capsules for: $text", caps.isEmpty())
        }
    }

    @Test fun nicolasCodeAndDateProduceMemory() {
        val codeText = "Votre code LM26BF15 pour valider l'opération"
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