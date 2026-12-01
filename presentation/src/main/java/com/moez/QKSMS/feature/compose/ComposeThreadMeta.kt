/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.content.Context
import dev.octoshrimpy.quik.R

object ComposeThreadMeta {

    fun subtitle(
        context: Context,
        simSlotOneBased: Int?,
    ): String = if (simSlotOneBased != null) {
        context.getString(R.string.compose_toolbar_meta_sim, simSlotOneBased)
    } else {
        context.getString(R.string.compose_toolbar_meta_sms)
    }
}