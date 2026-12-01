/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

/**
 * Dernier fil conversation ouvert : diagnostic Mémoire (build debug / écran À propos).
 */
data class MemoryStripDiagnostic(
    val threadId: Long,
    val messageCount: Int,
    val entityCount: Int,
    val capsuleCount: Int,
    val detectionEnabled: Boolean,
    val viewVisible: Boolean,
    val bindFailed: Boolean,
    val usedRenderFallback: Boolean,
    val lastUpdateMs: Long = System.currentTimeMillis(),
) {
    fun formatForDebug(): String = buildString {
        appendLine("threadId=$threadId")
        appendLine("messages=$messageCount")
        appendLine("entities=$entityCount")
        appendLine("capsules=$capsuleCount")
        appendLine("detection=${if (detectionEnabled) "on" else "off"}")
        appendLine("view=${if (viewVisible) "visible" else "gone"}")
        appendLine("bindFailed=$bindFailed fallback=$usedRenderFallback")
    }
}

object MemoryStripLastDiagnostic {

    @Volatile
    var last: MemoryStripDiagnostic? = null
        private set

    fun record(diag: MemoryStripDiagnostic) {
        last = diag
    }
}