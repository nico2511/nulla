/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.model.ondevice.ActionLabel

internal object DetectedCardActionLabels {
    fun compactButtonText(context: Context, label: ActionLabel): String = when (label) {
        ActionLabel.ADD_AGENDA -> context.getString(R.string.thread_detected_add)
        ActionLabel.ITINERARY -> context.getString(R.string.thread_detected_itinerary)
        ActionLabel.CALL -> context.getString(R.string.thread_detected_call)
        ActionLabel.COPY -> context.getString(R.string.thread_detected_copy)
    }
}