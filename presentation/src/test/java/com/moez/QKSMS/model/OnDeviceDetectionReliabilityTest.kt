/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnDeviceDetectionReliabilityTest {

    @Test
    fun year2022_noOtpOrCode() {
        val entities = OnDeviceFrenchRules.detect("Achat en 2022, tout est réglé.")
        assertEquals(emptyList<DetectionEntity>(), entities)
    }

    @Test
    fun mardi430_withoutRdvContext_noAppointment() {
        val entities = OnDeviceFrenchRules.detect("Mardi · 4:30 — on en parle.")
        val appt = entities.firstOrNull { it.kind == Kind.APPOINTMENT }
        assertNull(appt)
    }

    @Test
    fun cdnDiscordAttachmentUrl_noLinkEntity() {
        val text = "https://media.discordapp.net/attachments/maquette/photo.jpg"
        val entities = OnDeviceFrenchRules.detect(text)
        assertNull(entities.firstOrNull { it.kind == Kind.LINK })
    }

    @Test
    fun bnbHttps_keepsLink() {
        val entities = OnDeviceFrenchRules.detect("Voir https://bnb-dinan.fr/annonce pour le détail.")
        assertEquals(Kind.LINK, entities.firstOrNull { it.kind == Kind.LINK }?.kind)
    }

    @Test
    fun digicodeKeyword_keepsDigicode() {
        val entities = OnDeviceFrenchRules.detect("Digicode porte : 4821")
        assertEquals(Kind.DIGICODE, entities.firstOrNull()?.kind)
    }
}