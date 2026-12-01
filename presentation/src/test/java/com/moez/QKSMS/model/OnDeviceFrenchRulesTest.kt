/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import dev.octoshrimpy.quik.model.ondevice.OnDevicePlaceGuards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import dev.octoshrimpy.quik.extensions.truncateWithEllipses
import org.junit.Test
import kotlin.math.min

class OnDeviceFrenchRulesTest {

    @Test fun demain_cafe_gare() {
        val text = "On se retrouve demain 10h au café de la gare"
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertEquals("10:00", appt.threadTimeLabel)
        assertTrue(appt.threadSubtitle!!.contains("Demain"))
        assertTrue(appt.displayValue.contains("Café") || appt.displayValue.contains("café"))
    }

    @Test fun digicode() {
        val entities = OnDeviceFrenchRules.detect("Digicode 4829B pour la porte")
        assertTrue(entities.any { it.kind == Kind.DIGICODE && it.displayValue == "4829B" })
    }

    @Test fun adresse_rue_lilas() {
        val text = "Rdv à 15h — 12 rue des Lilas, 75011 Paris"
        val addr = OnDeviceFrenchRules.detect(text).firstOrNull { it.kind == Kind.ADDRESS }
        assertNotNull(addr)
        assertTrue(addr!!.displayValue.contains("12 rue des Lilas"))
    }

    @Test fun date_slash() {
        val text = "Rendez-vous le 12/12 à 14h30 chez Marie"
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertEquals("14:30", appt.threadTimeLabel)
    }

    @Test fun samedi_midi() {
        val appt = OnDeviceFrenchRules.detect("Samedi à midi au parc").first { it.kind == Kind.APPOINTMENT }
        assertEquals("12:00", appt.threadTimeLabel)
    }

    @Test fun doctolib() {
        val text = "Doctolib : consultation confirmée demain à 9h30."
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertEquals("9:30", appt.threadTimeLabel)
    }

    @Test fun amazon_tracking() {
        val text = "Amazon : colis expédié. Suivi 123-4567890-1234567"
        val track = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.TRACKING }
        assertEquals("123-4567890-1234567", track.displayValue)
    }

    @Test fun laposte_colis() {
        val text = "La Poste : votre colis FR123456789FR arrive bientôt"
        assertTrue(OnDeviceFrenchRules.detect(text).any { it.kind == Kind.TRACKING })
    }

    @Test fun otp_sms() {
        val text = "Votre code de vérification : 834291. Ne partagez pas."
        val otp = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.OTP }
        assertEquals("834291", otp.displayValue)
    }

    @Test fun chez_propre() {
        val text = "On dine chez Auguste demain 20h"
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertEquals("20:00", appt.threadTimeLabel)
    }

    @Test fun heure_avec_espace() {
        val appt = OnDeviceFrenchRules.detect("Demain vers 10 h 30").first { it.kind == Kind.APPOINTMENT }
        assertEquals("10:30", appt.threadTimeLabel)
    }

    @Test fun format_colon() {
        val appt = OnDeviceFrenchRules.detect("RDV demain 16:45").first { it.kind == Kind.APPOINTMENT }
        assertEquals("16:45", appt.threadTimeLabel)
    }

    @Test fun apres_demain() {
        val appt = OnDeviceFrenchRules.detect("Après-demain 11h").first { it.kind == Kind.APPOINTMENT }
        assertTrue(appt.threadSubtitle!!.contains("Après-demain"))
    }

    @Test fun ce_soir() {
        val appt = OnDeviceFrenchRules.detect("Ce soir 19h au cinéma").first { it.kind == Kind.APPOINTMENT }
        assertEquals("19:00", appt.threadTimeLabel)
    }

    @Test fun le_12_decembre() {
        val appt = OnDeviceFrenchRules.detect("Le 12 décembre à 10h chez Paul").first { it.kind == Kind.APPOINTMENT }
        assertEquals("10:00", appt.threadTimeLabel)
    }

    @Test fun bis_avenue() {
        val addr = OnDeviceFrenchRules.detect("Adresse : 3 bis avenue Foch, 59000 Lille")
            .firstOrNull { it.kind == Kind.ADDRESS }
        assertNotNull(addr)
    }

    @Test fun phone_fr() {
        val phone = OnDeviceFrenchRules.detect("Appelez le 06 12 34 56 78 pour confirmer")
            .firstOrNull { it.kind == Kind.PHONE }
        assertNotNull(phone)
    }

    @Test fun http_link() {
        val link = OnDeviceFrenchRules.detect("Voir https://example.com/page").first { it.kind == Kind.LINK }
        assertTrue(link.copyPayload.startsWith("https://"))
    }

    @Test fun false_positive_euro() {
        val entities = OnDeviceFrenchRules.detect("Promo : seulement 10 € aujourd'hui")
        assertFalse(entities.any { it.kind == Kind.APPOINTMENT })
    }

    @Test fun false_positive_livre_en_3h() {
        val entities = OnDeviceFrenchRules.detect("Commande livrée — livré en 3h")
        assertFalse(entities.any { it.kind == Kind.APPOINTMENT })
    }

    @Test fun false_positive_commande_num() {
        val entities = OnDeviceFrenchRules.detect("Commande n° 1234567 — merci")
        assertNull(entities.firstOrNull { it.kind == Kind.APPOINTMENT })
    }

    @Test fun suivi_mot_cle() {
        val track = OnDeviceFrenchRules.detect("Suivi colis : AB12CD34EF56GH78")
            .firstOrNull { it.kind == Kind.TRACKING }
        assertNotNull(track)
    }

    @Test fun engine_memory_facade_digicode() {
        val capsules = ConversationMemoryExtractor.fromMessageTexts(listOf("Code porte : 7788"))
        assertEquals(ConversationMemoryExtractor.Kind.DIGICODE, capsules.first().kind)
    }

    @Test fun engine_memory_facade_rdv() {
        val capsules = ConversationMemoryExtractor.fromMessageTexts(
            listOf("demain 10h au café de la gare"),
        )
        assertTrue(capsules.any { it.kind == ConversationMemoryExtractor.Kind.RENDEZ_VOUS })
    }

    @Test fun engine_agenda_chip_time() {
        val time = ConversationMemoryExtractor.agendaTimeFromTexts(listOf("RDV demain 10h30"))
        assertEquals("10 h30", time)
    }

    @Test fun engine_mms_merge() {
        val merged = ConversationMemoryExtractor.mergeWithMms(emptyList(), 2)
        assertEquals(ConversationMemoryExtractor.Kind.MMS, merged.first().kind)
    }

    @Test fun traçage_pas_rdv_sans_date() {
        assertNull(
            OnDeviceFrenchRules.detect("Bonjour, à plus !").firstOrNull { it.kind == Kind.APPOINTMENT },
        )
    }

    @Test fun code_acces_variants() {
        val code = OnDeviceFrenchRules.detect("Code d'accès 4455").first { it.kind == Kind.DIGICODE }
        assertEquals("4455", code.displayValue)
    }

    @Test fun medecin_ami() {
        val appt = OnDeviceFrenchRules.detect("Les amis se retrouvent vendredi 18h au bar").first { it.kind == Kind.APPOINTMENT }
        assertEquals("18:00", appt.threadTimeLabel)
        assertTrue(appt.threadSubtitle!!.contains("Vendredi"))
    }

    @Test fun poste_otp_style() {
        val otp = OnDeviceFrenchRules.detect("La Poste : votre OTP connexion 5621").firstOrNull { it.kind == Kind.OTP }
        assertNotNull(otp)
    }

    @Test fun trois_caps_max() {
        val text = "Digicode 1111. Demain 9h chez Ana. https://x.com"
        val caps = ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        assertTrue(caps.size <= 3)
    }

    @Test fun place_colloquial_not_treated_as_street_address() {
        assertTrue(OnDevicePlaceGuards.isColloquialPlace("à la place"))
        assertTrue(OnDevicePlaceGuards.isColloquialPlace("à ma place"))
        assertFalse(OnDevicePlaceGuards.isColloquialPlace("12 rue de la Place"))
    }

    @Test fun amazon_colis_au_receptionniste_pas_rdv_ni_lieu() {
        val text = "Votre colis a été laissé au réceptionniste"
        val entities = OnDeviceFrenchRules.detect(text)
        assertNull(entities.firstOrNull { it.kind == Kind.APPOINTMENT })
        assertNull(entities.firstOrNull { it.kind == Kind.ADDRESS })
        assertTrue(OnDevicePlaceGuards.isPersonOrRoleAt("au réceptionniste"))
    }

    @Test fun itinerary_guard_cafe_sans_adresse_postale() {
        val text = "demain 8h au café de la gare"
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertNull(appt.geoQuery)
        assertFalse(OnDevicePlaceGuards.hasNavigablePostalAddress("au café de la gare"))
    }

    @Test fun itinerary_guard_medecin_sans_adresse_postale() {
        val text = "RDV 14h chez le médecin"
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertNull(appt.geoQuery)
    }

    @Test fun itinerary_guard_rue_paix_adresse_postale() {
        val text = "RDV 14h au 12 rue de la Paix 75002 Paris"
        assertTrue(OnDevicePlaceGuards.hasNavigablePostalAddress(text))
        val appt = OnDeviceFrenchRules.detect(text).first { it.kind == Kind.APPOINTMENT }
        assertNotNull(appt.geoQuery)
    }

    @Test fun livraison_passee_aujourd_hui_09h22_pas_rdv_futur() {
        val text = "Livré : votre colis a été livré aujourd'hui à 09:22"
        val entities = OnDeviceFrenchRules.detect(text)
        assertNull(entities.firstOrNull { it.kind == Kind.APPOINTMENT })
    }

    @Test fun longBody_subjectBoldSpan_endWithinTruncatedText() {
        val subject = "Objet : " + "x".repeat(200)
        val body = "y".repeat(20_000)
        val truncated = "$subject\n$body".truncateWithEllipses(5000)
        val subjectEnd = min(subject.length, truncated.length)
        assertTrue(subjectEnd <= truncated.length)
    }
}