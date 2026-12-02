/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.LayoutInflater
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ConversationMemoryStripVisibility
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConversationMemoryStripInstrumentedTest {

    private val sampleText = "code AB12CD34 jusqu'au 30/11 exemple boutique.test"

    @Test
    fun bindShowsVisibleStripWithCapsules() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val strip = ConversationMemoryStripBinding.inflate(LayoutInflater.from(context))
        assertEquals(View.GONE, strip.root.visibility)

        val engineCaps = OnDeviceDetectionEngine.memoryCapsules(listOf(sampleText))
        val uiCapsules = ConversationMemoryExtractor.fromEngineMemoryCapsules(engineCaps)
        assertTrue(ConversationMemoryStripVisibility.shouldShowStrip(uiCapsules))
        assertTrue(uiCapsules.isNotEmpty())

        ConversationMemoryBinder(context).bind(strip, uiCapsules)
        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.memoryCapsuleRow.childCount >= 1)
    }
}