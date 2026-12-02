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
        val dim29Start = at(year, Calendar.NOVEMBER, 29, 19, 50)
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
            // Dim. 29 nov. — condensé : mosaïque + reprise
            msg(1_05, dim29Start, true, "Je t'envoie la mosaïque.", imageCount = 6),
            msg(1_11, dim29Start + 20 * 60_000, true, "Magnifique. La cuisine surtout."),

            // Mar. 1 déc. — 9 messages (18:02 → 18:31)
            msg(2_01, mar1Start, true, "Le propriétaire a confirmé !"),
            msg(2_02, mar1Start + 60_000, true, "Je t'envoie ses coordonnées.", showVcard = true),
            msg(
                2_03,
                mar1Start + 9 * 60_000,
                true,
                "Boîte à clés, code 5931 puis tourner à droite.",
                inlineCode = "5931",
            ),
            msg(
                2_04,
                mar1Start + 17 * 60_000,
                false,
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

    /** Fil maquette sans déclencheur mémoire (pas de rdv, code, lien). */
    fun messagesNoMemoryStrip(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val start = at(year, Calendar.DECEMBER, 1, 18, 40)
        return listOf(
            msg(
                70_01,
                start,
                incoming = true,
                text = "Bonjour, petite visite du gîte demain matin te va encore ?",
            ),
            msg(
                70_02,
                start + 4 * 60_000,
                incoming = false,
                text = "Oui, je serai là vers dix heures avec les clés.",
            ),
            msg(
                70_03,
                start + 10 * 60_000,
                incoming = true,
                text = "Parfait, je prépare le salon et la chambre du fond.",
            ),
            msg(70_04, start + 18 * 60_000, incoming = false, text = "Super, à demain."),
        )
    }

    fun captureNowMillisNoMemoryStrip(): Long =
        messagesNoMemoryStrip().last().dateMillis + 20 * 60_000

    /** Messages longs (univers maquette) pour lisibilité / libellés auteur. */
    fun messagesLongAlignment(): List<SessionThreadScreenshotAdapter.SessionFakeMessage> {
        val start = at(year, Calendar.DECEMBER, 1, 17, 30)
        val longOut =
            "Camille, je récapitule pour le gîte : on valide la visite avec Julien Moreau " +
                "demain matin, puis on pourra mettre en ligne les photos sur bnb-dinan.fr " +
                "une fois la cuisine et la terrasse rangées."
        val longIn =
            "Merci pour le récap — Julien m'a confirmé qu'il passe entre neuf et onze heures. " +
                "Je t'envoie les coordonnées du propriétaire dès que j'ai la feuille complète " +
                "avec l'adresse exacte du portail."
        return listOf(
            msg(80_01, start, incoming = false, text = longOut),
            msg(80_02, start + 5 * 60_000, incoming = true, text = longIn),
            msg(80_03, start + 12 * 60_000, incoming = false, text = longOut),
        )
    }

    fun captureNowMillisLongAlignment(): Long =
        messagesLongAlignment().last().dateMillis + 15 * 60_000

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
        inlineCode: String? = null,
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
        inlineCode = inlineCode,
        quoteExcerpt = quoteExcerpt,
        threadCard = threadCard,
    )
}