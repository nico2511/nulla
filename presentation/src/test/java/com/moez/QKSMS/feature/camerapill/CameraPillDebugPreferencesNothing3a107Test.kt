/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class CameraPillDebugPreferencesNothing3a107Test {

    private lateinit var context: Context
    private lateinit var prefs: CameraPillDebugPreferences

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(CameraPillDebugPreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        prefs = CameraPillDebugPreferences(context)
    }

    @Test
    fun nothing3aWithoutStoredOffsetY_defaultsMinus10Px() {
        assertEquals(
            CameraPillNothing3aDevice.DEFAULT_HOLE_CALIBRATION_OFFSET_Y_PX,
            prefs.resolveStoredOffsetPx(
                CameraPillDebugPreferences.KEY_OFFSET_Y,
                defaultWhenAbsent = 0,
                model = CameraPillNothing3aDevice.MODEL_A059,
                device = "other",
            ),
        )
        assertEquals(
            CameraPillNothing3aDevice.DEFAULT_HOLE_CALIBRATION_OFFSET_Y_PX,
            prefs.resolveStoredOffsetPx(
                CameraPillDebugPreferences.KEY_OFFSET_Y,
                defaultWhenAbsent = 0,
                model = "Pixel",
                device = CameraPillNothing3aDevice.DEVICE_ASTEROIDS,
            ),
        )
    }

    @Test
    fun nothing3aWithStoredOffsetY_usesPreference() {
        prefs.offsetY = 7
        assertEquals(7, prefs.offsetY)
        assertEquals(
            7,
            prefs.resolveStoredOffsetPx(
                CameraPillDebugPreferences.KEY_OFFSET_Y,
                defaultWhenAbsent = 0,
                model = CameraPillNothing3aDevice.MODEL_A059,
                device = CameraPillNothing3aDevice.DEVICE_ASTEROIDS,
            ),
        )
    }

    @Test
    fun otherModelWithoutStoredOffsetY_defaultsZeroPx() {
        assertEquals(
            0,
            prefs.resolveStoredOffsetPx(
                CameraPillDebugPreferences.KEY_OFFSET_Y,
                defaultWhenAbsent = 0,
                model = "Pixel 8",
                device = "shiba",
            ),
        )
    }
}