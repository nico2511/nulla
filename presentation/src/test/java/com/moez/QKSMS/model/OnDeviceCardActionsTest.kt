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
    fun appointment_keepsAddAgendaOnlyOrWithItinerary() {
        val appt = OnDeviceFrenchRules.detect("Demain 8h au café").first { it.kind == Kind.APPOINTMENT }
        val actions = OnDeviceDetectionEngine.cardActions(appt)
        assertTrue(actions.any { it.labelResKey == ActionLabel.ADD_AGENDA })
    }
}