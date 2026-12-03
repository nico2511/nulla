/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model.ondevice

object OnDeviceLinkGuards {

    private val CDN_FRAGMENT = Regex(
        "(?i)(?:^|\\.)" +
            "(?:media|cdn|attachments|static)\\." +
            "|\\.(?:discordapp|discord)\\.net",
    )

    fun isUserFacingHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        if (CDN_FRAGMENT.containsMatchIn(trimmed)) return false
        return true
    }
}