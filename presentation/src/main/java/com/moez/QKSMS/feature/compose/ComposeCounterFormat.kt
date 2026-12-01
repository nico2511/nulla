/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

object ComposeCounterFormat {

    fun ramsSingleSegment(length: Int): String = "$length/160"

    fun format(
        ramsCompose: Boolean,
        messages: Int,
        codeUnitCount: Int,
        remaining: Int,
    ): String {
        if (ramsCompose && messages <= 1) {
            return ramsSingleSegment(codeUnitCount)
        }
        return when {
            messages <= 1 && remaining > 10 -> ""
            messages <= 1 && remaining <= 10 -> "$remaining"
            else -> "$remaining / $messages"
        }
    }
}