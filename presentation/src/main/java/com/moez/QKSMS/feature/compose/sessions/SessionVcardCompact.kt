/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.view.View
import android.widget.TextView
import dev.octoshrimpy.quik.R

object SessionVcardCompact {

    fun bind(host: View) {
        host.findViewById<TextView>(R.id.sessionVcardInitials).text = "JM"
        host.findViewById<TextView>(R.id.sessionVcardName).text = "Julien Moreau"
        host.findViewById<TextView>(R.id.sessionVcardMeta).text = "Contact · 1 numéro · 1 e-mail"
    }
}