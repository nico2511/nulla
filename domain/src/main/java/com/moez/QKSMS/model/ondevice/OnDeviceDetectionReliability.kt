/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

/**
 * Filtres « option A » : entités conservées pour cartes dans le fil uniquement.
 */
object OnDeviceDetectionReliability {

    fun keepInMessage(entity: DetectionEntity, messageText: String = ""): Boolean = when (entity.kind) {
        Kind.DIGICODE -> entity.labelKey == "digicode"
        Kind.ADDRESS -> OnDevicePlaceGuards.hasNavigablePostalAddress(entity.displayValue)
        Kind.LINK -> entity.showInThread &&
            OnDeviceLinkGuards.isUserFacingHttpUrl(entity.linkUrl ?: entity.copyPayload)
        Kind.APPOINTMENT -> OnDeviceAppointmentGuards.qualifiesForThreadCard(entity, messageText)
        Kind.OTP -> entity.labelKey == "code"
        Kind.PHONE, Kind.TRACKING -> false
    }
}