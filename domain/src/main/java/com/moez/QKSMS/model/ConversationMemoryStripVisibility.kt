/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

/**
 * Politique d'affichage du bandeau Mémoire dans un fil (sans bandeau vide).
 */
object ConversationMemoryStripVisibility {

    fun shouldShowStrip(capsules: List<ConversationMemoryExtractor.Capsule>): Boolean =
        capsules.isNotEmpty()
}