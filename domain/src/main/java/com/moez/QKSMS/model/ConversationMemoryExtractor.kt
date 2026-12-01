/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.TapAction as EngineTap
import dev.octoshrimpy.quik.model.ondevice.Kind as DetectKind
import java.util.Locale

/**
 * Façade UI : détection locale de capsules MÉMOIRE (sans réseau).
 */
object ConversationMemoryExtractor {

    enum class Kind { DIGICODE, RENDEZ_VOUS, ADRESSE, CODE, MMS, LIEN, TELEPHONE }

    enum class TapAction { COPY, OPEN_CALENDAR, OPEN_LINK, OPEN_MAPS, DIAL }

    data class Capsule(
        val kind: Kind,
        val keyLabel: String,
        val valueText: String,
        val copyPayload: String,
        val tapAction: TapAction,
        val calendarStartMillis: Long? = null,
        val calendarTitle: String? = null,
        val geoQuery: String? = null,
        val phoneUri: String? = null,
        val linkUrl: String? = null,
    )

    fun fromMessageTexts(
        textsNewestFirst: List<String>,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
    ): List<Capsule> {
        val engineCaps = OnDeviceDetectionEngine.memoryCapsules(
            textsNewestFirst,
            referenceTimeMillis,
            imageCount = 0,
            locale = locale,
        )
        return fromEngineMemoryCapsules(engineCaps)
    }

    fun fromEngineMemoryCapsules(
        engineCaps: List<dev.octoshrimpy.quik.model.ondevice.MemoryCapsule>,
    ): List<Capsule> = engineCaps.mapNotNull { it.toCapsule() }

    fun mergeWithMms(textCapsules: List<Capsule>, imageCount: Int): List<Capsule> {
        if (imageCount < 1) return textCapsules.filter { it.kind != Kind.MMS }.take(3)
        val mms = mmsCapsule(imageCount) ?: return textCapsules.filter { it.kind != Kind.MMS }.take(3)
        val without = textCapsules.filter { it.kind != Kind.MMS }
        return (without + mms).take(3)
    }

    fun mmsCapsule(imageCount: Int, locale: Locale = Locale.getDefault()): Capsule? {
        val label = OnDeviceDetectionEngine.mmsLabel(imageCount, locale) ?: return null
        return Capsule(
            kind = Kind.MMS,
            keyLabel = "mms",
            valueText = label,
            copyPayload = label,
            tapAction = TapAction.COPY,
        )
    }

    fun agendaTimeFromTexts(
        textsNewestFirst: List<String>,
        referenceTimeMillis: Long = System.currentTimeMillis(),
    ): String? {
        val all = textsNewestFirst.flatMap {
            OnDeviceDetectionEngine.detectInText(it, referenceTimeMillis)
        }
        return OnDeviceDetectionEngine.agendaChipTime(emptyList(), all)
    }

    private fun dev.octoshrimpy.quik.model.ondevice.MemoryCapsule.toCapsule(): Capsule? {
        if (keyLabel == "mms") {
            return Capsule(Kind.MMS, keyLabel, valueText, copyPayload, TapAction.COPY)
        }
        val kind = when (this.kind) {
            DetectKind.APPOINTMENT -> Kind.RENDEZ_VOUS
            DetectKind.ADDRESS -> Kind.ADRESSE
            DetectKind.DIGICODE -> Kind.DIGICODE
            DetectKind.OTP, DetectKind.TRACKING -> Kind.CODE
            DetectKind.LINK -> Kind.LIEN
            DetectKind.PHONE -> Kind.TELEPHONE
            else -> return null
        }
        val tap = when (tapAction) {
            EngineTap.OPEN_CALENDAR -> TapAction.OPEN_CALENDAR
            EngineTap.OPEN_MAPS -> TapAction.OPEN_MAPS
            EngineTap.OPEN_LINK -> TapAction.OPEN_LINK
            EngineTap.DIAL -> TapAction.DIAL
            EngineTap.COPY -> TapAction.COPY
        }
        return Capsule(
            kind = kind,
            keyLabel = keyLabel,
            valueText = valueText,
            copyPayload = copyPayload,
            tapAction = tap,
            calendarStartMillis = calendarStartMillis,
            calendarTitle = calendarTitle,
            geoQuery = geoQuery,
            phoneUri = phoneUri,
            linkUrl = linkUrl,
        )
    }
}