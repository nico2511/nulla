/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OnDeviceColisMaquette087Test {

    private val colisMaquette =
        "Votre colis Boutique Maquette arrive, répondez ici : https://exemple-maquette.fr/d/AbC123"

    @Test
    fun colisShortLink_noThreadCard() {
        val entities = OnDeviceDetectionEngine.detectInText(colisMaquette)
        assertNull(OnDeviceDetectionEngine.threadCard(87_001L, entities))
        assertNull(entities.firstOrNull { it.kind == Kind.APPOINTMENT && it.showInThread })
    }

    @Test
    fun colisShortLink_linkNotThreadCard_kind() {
        val link = OnDeviceFrenchRules.detect(colisMaquette).firstOrNull { it.kind == Kind.LINK }
        assertNotNull(link)
        assertEquals(false, link?.showInThread)
        assertNull(OnDeviceDetectionEngine.detectInText(colisMaquette).firstOrNull { it.kind == Kind.LINK })
    }

    @Test
    fun rdvExplicitDate_stillAppointment() {
        val text = "RDV mardi 12 décembre à 14h30 chez Boutique Maquette"
        val entities = OnDeviceDetectionEngine.detectInText(text)
        val appt = entities.firstOrNull { it.kind == Kind.APPOINTMENT }
        assertNotNull(appt)
        assertNotNull(appt?.calendarStartMillis)
        assertNotNull(OnDeviceDetectionEngine.threadCard(2L, entities))
    }
}