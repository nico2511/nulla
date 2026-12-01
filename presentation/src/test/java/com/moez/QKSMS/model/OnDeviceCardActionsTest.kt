/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import dev.octoshrimpy.quik.model.ondevice.ActionLabel
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnDeviceCardActionsTest {

    @Test
    fun cardActions_neverExposeCopyChip() {
        val samples = listOf(
            "Rdv demain 8h chez Paul",
            "12 rue des Lilas 75011",
            "Digicode 4829",
            "Code : 123456",
            "Suivi FR123456789FR",
            "Appelez au 06 12 34 56 78",
            "Voir https://example.com/page",
        )
        for (sample in samples) {
            val entities = OnDeviceFrenchRules.detect(sample)
            for (entity in entities) {
                val actions = OnDeviceDetectionEngine.cardActions(entity)
                assertFalse(
                    "COPY chip for «$sample» (${entity.kind})",
                    actions.any { it.labelResKey == ActionLabel.COPY },
                )
            }
        }
    }

    @Test
    fun cafe_de_la_gare_no_itinerary_chip() {
        val appt = OnDeviceFrenchRules.detect("demain 8h au café de la gare").first { it.kind == Kind.APPOINTMENT }
        val actions = OnDeviceDetectionEngine.cardActions(appt)
        assertTrue(actions.any { it.labelResKey == ActionLabel.ADD_AGENDA })
        assertFalse(actions.any { it.labelResKey == ActionLabel.ITINERARY })
    }

    @Test
    fun chez_medecin_no_itinerary_chip() {
        val appt = OnDeviceFrenchRules.detect("RDV 14h chez le médecin").first { it.kind == Kind.APPOINTMENT }
        assertFalse(OnDeviceDetectionEngine.cardActions(appt).any { it.labelResKey == ActionLabel.ITINERARY })
    }

    @Test
    fun rue_paix_itinerary_chip() {
        val appt = OnDeviceFrenchRules.detect("RDV 14h au 12 rue de la Paix 75002 Paris").first {
            it.kind == Kind.APPOINTMENT
        }
        assertTrue(OnDeviceDetectionEngine.cardActions(appt).any { it.labelResKey == ActionLabel.ITINERARY })
    }
}