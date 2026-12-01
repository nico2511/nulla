/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

object OnDeviceMemoryQuality {

    fun keepForMemoryStrip(entity: DetectionEntity): Boolean = when (entity.kind) {
        Kind.ADDRESS ->
            !OnDevicePlaceGuards.isColloquialPlace(entity.displayValue) &&
                (entity.labelKey == "adresse" || OnDevicePlaceGuards.isStreetLike(entity.displayValue))
        Kind.APPOINTMENT ->
            entity.calendarStartMillis != null && !entity.threadTimeLabel.isNullOrBlank()
        else -> true
    }
}