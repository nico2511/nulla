/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ConversationMemoryStripVisibility
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryStripSampleIntegrationTest {

    @Test
    fun sampleTextsShouldShowMemoryStrip() {
        val text = "code AB12CD34 jusqu'au 30/11 exemple boutique.test"
        val capsules = ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        assertTrue(capsules.isNotEmpty())
        assertTrue(ConversationMemoryStripVisibility.shouldShowStrip(capsules))
    }
}