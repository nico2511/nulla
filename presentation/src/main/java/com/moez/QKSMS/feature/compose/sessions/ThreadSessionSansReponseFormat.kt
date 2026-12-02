/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import dev.octoshrimpy.quik.R

object ThreadSessionSansReponseFormat {

    fun formatWaitLabel(context: Context, waitMillis: Long): String {
        val minutes = (waitMillis / 60_000.0).coerceAtLeast(1.0)
        return when {
            minutes <= 59 -> context.getString(R.string.thread_sans_reponse_wait, minutes.toInt())
            minutes < 24 * 60 -> context.getString(
                R.string.thread_sans_reponse_wait_hours,
                (waitMillis / 3_600_000).coerceAtLeast(1).toInt(),
            )
            else -> context.getString(
                R.string.thread_sans_reponse_wait_days,
                (waitMillis / 86_400_000L).coerceAtLeast(1).toInt(),
            )
        }
    }
}