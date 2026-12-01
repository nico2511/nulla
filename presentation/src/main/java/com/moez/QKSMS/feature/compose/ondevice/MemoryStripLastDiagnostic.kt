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
    val stripHeightPx: Int = 0,
    val stripTopPx: Int = 0,
    val capsuleRowChildCount: Int = 0,
    val bindExceptionType: String? = null,
    val bindExceptionMessage: String? = null,
    val bindExceptionStack: String? = null,
    val threadBindMessageId: Long? = null,
    val threadBindAdapterPosition: Int? = null,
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
        appendLine("height=$stripHeightPx y=$stripTopPx children=$capsuleRowChildCount")
        threadBindMessageId?.let { appendLine("threadBindMessageId=$it pos=$threadBindAdapterPosition") }
        bindExceptionType?.let { appendLine("bindError=$it: $bindExceptionMessage") }
        bindExceptionStack?.let { appendLine(it) }
    }
}

fun formatBindFailureStack(throwable: Throwable, maxLines: Int = 12): String {
    val lines = throwable.stackTraceToString().lineSequence().take(maxLines).joinToString("\n")
    val cause = throwable.cause
    return if (cause != null && cause !== throwable) {
        "$lines\nCaused by: ${cause.javaClass.name}: ${cause.message}"
    } else {
        lines
    }
}

object MemoryStripLastDiagnostic {

    @Volatile
    var last: MemoryStripDiagnostic? = null
        private set

    fun record(diag: MemoryStripDiagnostic) {
        last = diag
    }

    /**
     * Échec de liaison d'une bulle (fil) : fusionne avec le dernier diagnostic Mémoire si présent.
     */
    fun recordThreadMessageBindFailure(
        threadId: Long,
        messageId: Long,
        adapterPosition: Int,
        error: Throwable,
    ) {
        val prev = last
        last = (prev ?: MemoryStripDiagnostic(
            threadId = threadId,
            messageCount = 0,
            entityCount = 0,
            capsuleCount = 0,
            detectionEnabled = false,
            viewVisible = false,
            bindFailed = true,
            usedRenderFallback = false,
        )).copy(
            threadId = threadId,
            bindFailed = true,
            bindExceptionType = error.javaClass.name,
            bindExceptionMessage = error.message,
            bindExceptionStack = formatBindFailureStack(error),
            threadBindMessageId = messageId,
            threadBindAdapterPosition = adapterPosition,
            lastUpdateMs = System.currentTimeMillis(),
        )
    }
}