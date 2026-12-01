/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ComposeMemoryStripLayoutPresenceTest {

    @Test
    fun composeActivityInflatesMemoryStripHost() {
        val layout = sequenceOf(
            File("/agent/repos/nulla/presentation/src/main/res/layout/compose_activity.xml"),
            File(System.getProperty("user.dir") ?: ".").resolve("presentation/src/main/res/layout/compose_activity.xml"),
        ).first { it.exists() }
        val text = layout.readText()
        assertTrue(text.contains("layout=\"@layout/conversation_memory_strip\""))
        assertTrue(text.contains("android:id=\"@+id/conversationMemory\""))
    }
}