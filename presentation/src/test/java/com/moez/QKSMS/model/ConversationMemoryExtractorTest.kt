/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryExtractorTest {

    @Test
    fun detectsDigicodeFromTypicalSms() {
        val text = "La visite de l'appart est déplacée à demain. Digicode 4829B, 3ᵉ étage gauche."
        val capsules = ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        val digi = capsules.first { it.kind == ConversationMemoryExtractor.Kind.DIGICODE }
        assertEquals("4829B", digi.valueText)
        assertEquals(ConversationMemoryExtractor.TapAction.COPY, digi.tapAction)
    }

    @Test
    fun detectsRendezvousTimeAndPlace() {
        val text = "On se retrouve avant au café de la gare, demain 10 h, table au fond ?"
        val capsules = ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        val rdv = capsules.first { it.kind == ConversationMemoryExtractor.Kind.RENDEZ_VOUS }
        assertTrue(rdv.valueText.contains("10"))
        assertTrue(rdv.valueText.lowercase().contains("café") || rdv.valueText.lowercase().contains("gare"))
        assertEquals(ConversationMemoryExtractor.TapAction.OPEN_CALENDAR, rdv.tapAction)
        assertNotNull(rdv.calendarStartMillis)
    }

    @Test
    fun detectsHttpsLinkFromSms() {
        val text = "Suivez votre colis : https://amzn.eu/d/abc123 merci."
        val capsules = ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        val lien = capsules.first { it.kind == ConversationMemoryExtractor.Kind.LIEN }
        assertEquals("amzn.eu", lien.valueText)
        assertEquals(ConversationMemoryExtractor.TapAction.OPEN_LINK, lien.tapAction)
    }

    @Test
    fun mmsCapsuleShowsPhotoCount() {
        val cap = ConversationMemoryExtractor.mmsCapsule(2)!!
        assertEquals("2 photos", cap.valueText)
    }
}