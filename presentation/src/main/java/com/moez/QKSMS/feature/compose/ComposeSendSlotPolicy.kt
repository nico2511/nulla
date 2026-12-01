/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

object ComposeSendSlotPolicy {

    fun showsMic(
        ramsDock: Boolean,
        canSend: Boolean,
        attachmentCount: Int,
        scheduledMillis: Long,
    ): Boolean {
        if (!ramsDock) return !canSend && scheduledMillis == 0L
        return !canSend && attachmentCount == 0 && scheduledMillis == 0L
    }
}