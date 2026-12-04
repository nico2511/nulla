/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

import java.util.Locale

object OnDeviceDetectionEngine {

    private val kindPriority = listOf(
        Kind.APPOINTMENT,
        Kind.DIGICODE,
        Kind.ADDRESS,
        Kind.OTP,
        Kind.TRACKING,
        Kind.PHONE,
        Kind.LINK,
    )

    fun detectInText(
        text: String,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        extraEntities: List<DetectionEntity> = emptyList(),
    ): List<DetectionEntity> {
        return (OnDeviceFrenchRules.detect(text, referenceTimeMillis) + extraEntities)
            .filter { OnDeviceDetectionReliability.keepInMessage(it) }
            .distinctBy { it.kind to it.copyPayload }
            .sortedByDescending { it.score }
    }

    fun threadCard(messageId: Long, entities: List<DetectionEntity>): ThreadCard? = runCatching {
        threadCardUnsafe(messageId, entities)
    }.getOrNull()

    private fun threadCardUnsafe(messageId: Long, entities: List<DetectionEntity>): ThreadCard? {
        val pick = entities.firstOrNull { it.showInThread && it.kind in threadKinds } ?: return null
        val time = when (pick.kind) {
            Kind.APPOINTMENT -> pick.threadTimeLabel ?: pick.displayValue.substringBefore(" ·").trim()
            Kind.DIGICODE, Kind.OTP -> pick.displayValue
            Kind.ADDRESS -> pick.displayValue.lineSequence().first().take(24)
            Kind.LINK -> pick.displayValue.take(40)
            else -> pick.displayValue.substringBefore(" ·").trim()
        }
        val title = when (pick.kind) {
            Kind.DIGICODE, Kind.OTP -> pick.threadSubtitle.orEmpty()
            else -> pick.threadSubtitle ?: pick.displayValue
        }
        return ThreadCard(messageId, time, title, pick)
    }

    private val threadKinds = setOf(
        Kind.APPOINTMENT,
        Kind.ADDRESS,
        Kind.DIGICODE,
        Kind.OTP,
        Kind.LINK,
    )

    fun memoryCapsules(
        messageTextsNewestFirst: List<String>,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        imageCount: Int = 0,
        locale: Locale = Locale.getDefault(),
    ): List<MemoryCapsule> {
        val entityLists = messageTextsNewestFirst.asReversed().map { text ->
            detectInText(text, referenceTimeMillis)
        }
        return memoryCapsulesFromEntityLists(entityLists, imageCount, locale)
    }

    fun memoryCapsulesFromEntityLists(
        entityListsOldestToNewest: List<List<DetectionEntity>>,
        imageCount: Int = 0,
        locale: Locale = Locale.getDefault(),
    ): List<MemoryCapsule> {
        val byKind = mutableMapOf<Kind, MemoryCapsule>()
        for (entities in entityListsOldestToNewest) {
            for (entity in entities.sortedByDescending { it.score }) {
                if (byKind.containsKey(entity.kind)) continue
                if (entity.kind == Kind.PHONE) continue
                if (!OnDeviceMemoryQuality.keepForMemoryStrip(entity)) continue
                val cap = entity.toMemoryCapsule() ?: continue
                byKind[entity.kind] = cap
            }
        }
        val caps = kindPriority.mapNotNull { byKind[it] }.toMutableList()
        mmsLabel(imageCount, locale)?.let { label ->
            caps.add(
                MemoryCapsule(
                    kind = Kind.LINK,
                    keyLabel = "mms",
                    valueText = label,
                    copyPayload = label,
                    tapAction = TapAction.COPY,
                ),
            )
        }
        return caps.distinctBy { it.keyLabel }.take(3)
    }

    fun mmsLabel(imageCount: Int, locale: Locale): String? {
        if (imageCount < 1) return null
        return when (imageCount) {
            1 -> if (locale.language == "fr") "1 photo" else "1 photo"
            else -> if (locale.language == "fr") "$imageCount photos" else "$imageCount photos"
        }
    }

    fun agendaChipTime(capsules: List<MemoryCapsule>, entitiesAcrossThread: List<DetectionEntity>): String? {
        val appt = entitiesAcrossThread.firstOrNull { it.kind == Kind.APPOINTMENT && it.calendarStartMillis != null }
            ?: return capsules.firstOrNull { it.kind == Kind.APPOINTMENT }?.valueText?.substringBefore(" ·")?.trim()
        val clock = appt.threadTimeLabel ?: return appt.displayValue.substringBefore(" ·").trim().takeIf { it.isNotEmpty() }
        return chipLabelFromClock(clock)
    }

    private fun chipLabelFromClock(clock: String): String {
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(clock) ?: return clock
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        return if (minute == 0) "$hour h" else "$hour h${minute.toString().padStart(2, '0')}"
    }

    private fun navigableMapsQuery(entity: DetectionEntity): String? {
        val candidates = listOfNotNull(entity.geoQuery, entity.copyPayload, entity.displayValue)
        return candidates.firstOrNull { OnDevicePlaceGuards.hasNavigablePostalAddress(it) }
    }

    fun cardActions(entity: DetectionEntity): List<CardAction> {
        return when (entity.kind) {
            Kind.APPOINTMENT -> buildList {
                add(
                    CardAction(
                        ActionLabel.ADD_AGENDA,
                        TapAction.OPEN_CALENDAR,
                        entity.copyPayload,
                        highlight = true,
                    ),
                )
                val mapsQuery = navigableMapsQuery(entity)
                if (mapsQuery != null) {
                    add(CardAction(ActionLabel.ITINERARY, TapAction.OPEN_MAPS, mapsQuery))
                }
            }
            Kind.ADDRESS -> {
                val mapsQuery = navigableMapsQuery(entity) ?: return emptyList()
                listOf(
                    CardAction(
                        ActionLabel.ITINERARY,
                        TapAction.OPEN_MAPS,
                        mapsQuery,
                        highlight = true,
                    ),
                )
            }
            Kind.DIGICODE, Kind.OTP, Kind.TRACKING -> emptyList()
            Kind.PHONE -> listOf(
                CardAction(
                    ActionLabel.CALL,
                    TapAction.DIAL,
                    entity.phoneUri ?: entity.copyPayload,
                    highlight = true,
                ),
            )
            Kind.LINK -> emptyList()
        }
    }

    private fun DetectionEntity.toMemoryCapsule(): MemoryCapsule? {
        val action = when (kind) {
            Kind.APPOINTMENT -> TapAction.OPEN_CALENDAR
            Kind.ADDRESS -> TapAction.OPEN_MAPS
            Kind.LINK -> TapAction.OPEN_LINK
            Kind.PHONE -> TapAction.DIAL
            Kind.DIGICODE, Kind.OTP, Kind.TRACKING -> TapAction.COPY
        }
        return MemoryCapsule(
            kind = kind,
            keyLabel = labelKey,
            valueText = displayValue,
            copyPayload = copyPayload,
            tapAction = action,
            calendarStartMillis = calendarStartMillis,
            calendarTitle = calendarTitle,
            linkUrl = linkUrl,
            geoQuery = geoQuery,
            phoneUri = phoneUri,
        )
    }
}