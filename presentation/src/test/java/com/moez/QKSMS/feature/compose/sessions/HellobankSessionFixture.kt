/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

object HellobankSessionFixture {

    /** ~3 semaines, 4 séances, silence nuit, silence >7 j, séance du jour, sans réponse. */
    fun messages(nowMillis: Long = System.currentTimeMillis()): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val hour = 3_600_000L
        val day = 24 * hour

        val session1 = nowMillis - 20 * day + 19 * hour
        val session2 = nowMillis - 12 * day + 10 * hour
        val session3 = nowMillis - 2 * day + 18 * hour
        val session4 = nowMillis - 45 * 60_000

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
                4, session2, incoming = true, text = "Votre relevé du mois est prêt.", showImagePart = true,
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                5, session2 + 15 * 60_000, incoming = false, text = "Bien reçu.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                6, session3, incoming = true, text = "Action requise sur votre compte.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                7, session3 + 3 * 60_000, incoming = true, text = "Voici le détail vocal.", showAudioPart = true,
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                8, session4, incoming = true, text = "Message du jour : opération en attente.",
            ),
        )
    }
}