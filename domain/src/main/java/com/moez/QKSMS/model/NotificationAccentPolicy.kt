/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

object NotificationAccentPolicy {

    /**
     * Orange Rams par défaut ; accent de fil si Pro actif (et enforcement Play).
     */
    fun resolveAccentColor(
        defaultRamsAccent: Int,
        threadAccentColor: Int,
        enforcementEnabled: Boolean,
        proUnlocked: Boolean,
    ): Int {
        val useThreadAccent = !enforcementEnabled || proUnlocked
        return if (useThreadAccent) threadAccentColor else defaultRamsAccent
    }
}