/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

data class DetectionEntity(
    val kind: Kind,
    val labelKey: String,
    val displayValue: String,
    val copyPayload: String,
    val calendarStartMillis: Long? = null,
    val calendarTitle: String? = null,
    val geoQuery: String? = null,
    val phoneUri: String? = null,
    val linkUrl: String? = null,
    val showInThread: Boolean,
    val score: Int,
    /** Grande heure fil Rams (ex. 10:00). */
    val threadTimeLabel: String? = null,
    /** Sous-titre fil (ex. Demain · Café de la gare). */
    val threadSubtitle: String? = null,
)

enum class Kind {
    APPOINTMENT,
    ADDRESS,
    DIGICODE,
    OTP,
    TRACKING,
    PHONE,
    LINK,
}

enum class TapAction {
    OPEN_CALENDAR,
    OPEN_MAPS,
    COPY,
    DIAL,
    OPEN_LINK,
}

data class MemoryCapsule(
    val kind: Kind,
    val keyLabel: String,
    val valueText: String,
    val copyPayload: String,
    val tapAction: TapAction,
    val calendarStartMillis: Long? = null,
    val calendarTitle: String? = null,
    val linkUrl: String? = null,
    val geoQuery: String? = null,
    val phoneUri: String? = null,
)

data class ThreadCard(
    val messageId: Long,
    val timeLabel: String,
    val title: String,
    val entity: DetectionEntity,
)

data class CardAction(
    val labelResKey: ActionLabel,
    val action: TapAction,
    val payload: String,
    val highlight: Boolean = false,
)

enum class ActionLabel {
    ADD_AGENDA,
    ITINERARY,
    COPY,
    CALL,
}