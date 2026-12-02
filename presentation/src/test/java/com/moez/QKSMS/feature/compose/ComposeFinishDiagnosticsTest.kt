/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertTrue
import org.junit.Test

class ComposeFinishDiagnosticsTest {

    @Test
    fun format_includesFlagAndThreadSnapshot() {
        val text = ComposeFinishDiagnostics.format(
            ComposeState(threadId = 48L, loading = true, messages = null),
            "compose_navigate_up",
        )
        assertTrue(text.contains("flag=compose_navigate_up"))
        assertTrue(text.contains("threadId=48"))
        assertTrue(text.contains("messagesPairNull=true"))
        assertTrue(text.contains("loading=true"))
    }
}