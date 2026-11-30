/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

/** Affichage des pastilles du dock (non lus ; masquées à 0). */
object NullaDockBadges {
    fun shouldShowBadge(count: Int): Boolean = count > 0
}