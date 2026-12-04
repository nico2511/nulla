/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpMessageDetection084Test {

    @Test fun code_leading_en_verification_after() {
        val code = OtpMessageDetection.extractCode(
            "847291 is your Boutique verification code.",
        )
        assertEquals("847291", code)
    }

    @Test fun code_leading_fr() {
        assertEquals(
            "847291",
            OtpMessageDetection.extractCode("847291 est votre code de vérification Boutique"),
        )
    }

    @Test fun votre_code_colon() {
        assertEquals("847291", OtpMessageDetection.extractCode("Votre code : 847291"))
    }

    @Test fun connexion_keyword() {
        assertEquals("847291", OtpMessageDetection.extractCode("Code de connexion 847291"))
    }

    @Test fun otp_en() {
        assertEquals("847291", OtpMessageDetection.extractCode("Your OTP is 847291"))
    }

    @Test fun g_prefix_validation() {
        assertEquals("847291", OtpMessageDetection.extractCode("G-847291 est votre code de validation"))
    }

    @Test fun french_rules_positive_cases() {
        val positives = listOf(
            "847291 is your Boutique verification code.",
            "847291 est votre code de vérification Boutique",
            "Votre code : 847291",
            "Code de connexion 847291",
            "Your OTP is 847291",
            "G-847291 est votre code de validation",
        )
        for (text in positives) {
            val viaRules = OnDeviceFrenchRules.detect(text).firstOrNull { it.kind == Kind.OTP }
            assertEquals("OTP manquant pour: $text", "847291", viaRules?.displayValue)
        }
    }

    @Test fun negatif_rdv_annee() {
        assertNull(OtpMessageDetection.extractCode("Rendez-vous en 2022 chez la maquette"))
    }

    @Test fun negatif_commande_sans_mot_cle() {
        assertNull(OtpMessageDetection.extractCode("Commande n° 847291 — merci pour votre achat"))
    }

    @Test fun negatif_prix() {
        assertNull(OtpMessageDetection.extractCode("Total aujourd'hui : 84 € seulement"))
    }
}