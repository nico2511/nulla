/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.util

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OnDeviceDetectionPreferenceDefaultTest {

    @Test
    fun preferenceKeyDefaultsToEnabled() {
        val prefsFile = sequenceOf(
            File("/agent/repos/nulla/domain/src/main/java/com/moez/QKSMS/util/Preferences.kt"),
            File(System.getProperty("user.dir") ?: ".").resolve("domain/src/main/java/com/moez/QKSMS/util/Preferences.kt"),
        ).first { it.exists() }
        val text = prefsFile.readText()
        assertTrue(text.contains("\"onDeviceDetection\""))
        assertTrue(text.contains("getBoolean(\"onDeviceDetection\", true)"))
    }
}