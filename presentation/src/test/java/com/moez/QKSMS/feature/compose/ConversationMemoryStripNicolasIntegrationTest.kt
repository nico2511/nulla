/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ConversationMemoryStripVisibility
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryStripNicolasIntegrationTest {

    @Test
    fun nicolasSampleShouldShowMemoryStrip() {
        val text = "code LM26BF15 jusqu'au 30/11 b-friday.fr"
        val capsules = ConversationMemoryExtractor.fromMessageTexts(listOf(text))
        assertTrue(capsules.isNotEmpty())
        assertTrue(ConversationMemoryStripVisibility.shouldShowStrip(capsules))
    }
}