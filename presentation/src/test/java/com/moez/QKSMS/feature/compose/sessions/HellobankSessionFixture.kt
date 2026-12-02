/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

object HellobankSessionFixture {

    /** ~3 semaines, 4 séances denses, remplissage écran capture 412×. */
    fun messages(nowMillis: Long = System.currentTimeMillis()): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val hour = 3_600_000L
        val day = 24 * hour

        val session1 = nowMillis - 20 * day + 19 * hour
        val session2 = nowMillis - 12 * day + 10 * hour
        val session3 = nowMillis - 2 * day + 18 * hour
        val session4 = nowMillis - 3 * hour

        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                1, session1, incoming = true, text = "Bonjour, votre solde est disponible.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                2, session1 + 9 * 60_000, incoming = false, text = "Merci, je vérifie.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                3, session1 + 11 * 60_000, incoming = true, text = "Rappel : paiement prévu vendredi.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                11, session1 + 14 * 60_000, incoming = true, text = "Votre carte expire fin du mois.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                12, session1 + 18 * 60_000, incoming = false, text = "Je m'en occupe cette semaine.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                4, session2, incoming = true, text = "Votre relevé du mois est prêt.", showImagePart = true,
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                5, session2 + 15 * 60_000, incoming = false, text = "Bien reçu.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                21, session2 + 22 * 60_000, incoming = true, text = "Frais de tenue : 2 € ce mois.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                22, session2 + 28 * 60_000, incoming = false, text = "Noté.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                6, session3, incoming = true, text = "Action requise sur votre compte.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                7, session3 + 3 * 60_000, incoming = true, text = "Voici le détail vocal.", showAudioPart = true,
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                31, session3 + 8 * 60_000, incoming = false, text = "J'écoute le message.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                32, session3 + 12 * 60_000, incoming = true, text = "Merci, dossier mis à jour.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                8, session4, incoming = true, text = "Message du jour : opération en attente.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                41, session4 + 25 * 60_000, incoming = true, text = "Rappel : validez avant ce soir.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                42, session4 + 40 * 60_000, incoming = false, text = "Compris, je valide.",
            ),
        )
    }

    fun captureNowMillis(nowMillis: Long = System.currentTimeMillis()): Long = nowMillis
}