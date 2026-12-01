/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationMemoryStripVisibilityTest {

    @Test
    fun hideWhenNoCapsules() {
        assertFalse(ConversationMemoryStripVisibility.shouldShowStrip(emptyList()))
    }

    @Test
    fun showWhenAtLeastOneCapsule() {
        val cap = ConversationMemoryExtractor.mmsCapsule(1)!!
        assertTrue(ConversationMemoryStripVisibility.shouldShowStrip(listOf(cap)))
    }
}