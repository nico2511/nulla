/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.ThreadCard
import java.util.Calendar
import java.util.Locale

/** Données maquette A (PLAN) — Camille Roux. */
object CamilleRouxSessionFixture {

    const val TOOLBAR_SUBTITLE = "4 séances en 3 sem."

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(Locale.FRANCE).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

  private val year = 2026

    fun messages(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val dim29Start = at(year, Calendar.NOVEMBER, 29, 19, 42)
        val mar1Start = at(year, Calendar.DECEMBER, 1, 18, 2)
        val todayMsg = at(year, Calendar.DECEMBER, 2, 8, 15)

        val rdvCard = ThreadCard(
            messageId = 9_001,
            timeLabel = "Rendez-vous · jeu. 10:00",
            title = "Café de la gare — clés",
            entity = DetectionEntity(
                kind = Kind.APPOINTMENT,
                labelKey = "rendez-vous",
                displayValue = "jeu. 10:00",
                copyPayload = "jeu. 10:00 Café de la gare",
                calendarStartMillis = at(year, Calendar.DECEMBER, 4, 10, 0),
                calendarTitle = "Clés — café de la gare",
                showInThread = true,
                score = 92,
                threadTimeLabel = "jeu. 10:00",
                threadSubtitle = "Café de la gare",
            ),
        )

        return listOf(
            // Dim. 29 nov. — 11 msg (19:42 → 20:10)
            msg(1_01, dim29Start, true, "Tu as vu les photos du gîte ?"),
            msg(1_02, dim29Start + 2 * 60_000, true, "On part demain matin."),
            msg(1_03, dim29Start + 4 * 60_000, false, "Oui, je regarde."),
            msg(1_04, dim29Start + 6 * 60_000, true, "Salon et chambres refaites."),
            msg(1_05, dim29Start + 8 * 60_000, true, "Je t'envoie la mosaïque."),
            msg(
                1_06, dim29Start + 13 * 60_000, true, "",
                imageCount = 6,
            ),
            msg(1_07, dim29Start + 15 * 60_000, true, "Dis-moi ce que tu en penses."),
            msg(1_08, dim29Start + 18 * 60_000, false, "Je mate ça ce soir."),
            msg(1_09, dim29Start + 22 * 60_000, true, "La terrasse est au sud."),
            msg(1_10, dim29Start + 26 * 60_000, true, "Et le poêle à bois est neuf."),
            msg(1_11, dim29Start + 28 * 60_000, true, "Magnifique. La cuisine surtout."),

            // Mar. 1 déc. — 9 msg (18:02 → 18:31)
            msg(2_01, mar1Start, true, "Le propriétaire a confirmé !"),
            msg(2_02, mar1Start + 60_000, true, "Je t'envoie ses coordonnées.", showVcard = true),
            msg(2_03, mar1Start + 9 * 60_000, true, "5931", showCodeToken = true),
            msg(
                2_04, mar1Start + 17 * 60_000, false,
                "Parfait, je note le code.",
                quoteExcerpt = "Je t'envoie ses coordonnées.",
            ),
            msg(2_05, mar1Start + 19 * 60_000, true, "Il préfère un échange en main propre."),
            msg(2_06, mar1Start + 21 * 60_000, false, "OK pour jeudi."),
            msg(2_07, mar1Start + 24 * 60_000, true, "Je passe vers 18 h."),
            msg(2_08, mar1Start + 27 * 60_000, true, "", showAudioPart = true),
            msg(2_09, mar1Start + 29 * 60_000, false, "Reçu, merci !"),

            // Aujourd'hui — 1 msg 08:15
            msg(
                9_001,
                todayMsg,
                true,
                "On se retrouve demain 10 h au café de la gare pour les clés ?",
                threadCard = rdvCard,
            ),
        )
    }

    fun memoryCapsulesText(): List<String> = listOf(
        "Rendez-vous jeudi 10h café de la gare",
        "code 5931",
        "gîte Dinan bnb-dinan.fr",
    )

    fun captureNowMillis(): Long {
        val lastIn = messages().last { it.incoming }.dateMillis
        return lastIn + 26 * 60_000
    }

    private fun msg(
        id: Long,
        dateMillis: Long,
        incoming: Boolean,
        text: String,
        imageCount: Int = 0,
        showAudioPart: Boolean = false,
        showVcard: Boolean = false,
        showCodeToken: Boolean = false,
        quoteExcerpt: String? = null,
        threadCard: ThreadCard? = null,
    ) = SessionThreadScreenshotAdapter.SessionFakeMessage(
        id = id,
        dateMillis = dateMillis,
        incoming = incoming,
        text = text,
        showImagePart = imageCount > 0,
        imageCount = imageCount,
        showAudioPart = showAudioPart,
        showVcard = showVcard,
        showCodeToken = showCodeToken,
        quoteExcerpt = quoteExcerpt,
        threadCard = threadCard,
    )
}