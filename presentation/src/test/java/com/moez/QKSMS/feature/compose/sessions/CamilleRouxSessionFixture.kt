/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import java.util.Calendar
import java.util.Locale

/** Données maquette A — Camille Roux (Dim. 29 nov. / Mar. 1 déc. / Aujourd'hui). */
object CamilleRouxSessionFixture {

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(Locale.FRANCE).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun messages(year: Int = Calendar.getInstance().get(Calendar.YEAR)): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val dim29 = at(year, Calendar.NOVEMBER, 29, 16, 2)
        val mar1 = at(year, Calendar.DECEMBER, 1, 18, 2)
        val today = at(year, Calendar.DECEMBER, 2, 15, 24)

        return listOf(
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                101, dim29, incoming = true, text = "Bonjour, petite question sur le bail.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                102, dim29 + 7 * 60_000, incoming = true, text = "Le propriétaire a confirmé !",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                103, dim29 + 19 * 60_000, incoming = false, text = "Parfait, merci Camille.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                104, dim29 + 29 * 60_000, incoming = true, text = "Je t'envoie les papiers demain matin.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                201, mar1, incoming = true, text = "RDV demain 14h chez le médecin — pense à l'ordonnance.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                202, mar1 + 4 * 60_000, incoming = true, text = "Message vocal avec les détails.", showAudioPart = true,
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                203, mar1 + 12 * 60_000, incoming = true, text = "Le propriétaire a confirmé !",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                204, mar1 + 29 * 60_000, incoming = false, text = "Je t'envoie la confirmation ce soir.",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                301, today, incoming = true, text = "Tu viens à 19h pour la visite ?",
            ),
            SessionThreadScreenshotAdapter.SessionFakeMessage(
                302, today + 35 * 60_000, incoming = true, text = "Dernier rappel avant ce soir.",
            ),
        )
    }

    fun captureNowMillis(year: Int = Calendar.getInstance().get(Calendar.YEAR)): Long {
        val lastIn = messages(year).last { it.incoming }.dateMillis
        return lastIn + 26 * 60_000
    }
}