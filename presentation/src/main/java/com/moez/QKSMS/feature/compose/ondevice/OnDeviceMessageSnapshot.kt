/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

/**
 * Copie hors Realm des champs nécessaires à la détection on-device.
 */
data class OnDeviceMessageSnapshot(
    val messageId: Long,
    val text: String,
    val dateMillis: Long,
)