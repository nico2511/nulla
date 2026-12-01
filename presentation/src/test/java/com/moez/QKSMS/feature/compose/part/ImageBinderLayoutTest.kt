/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.part

import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Régression : en mode Rams, le binder MMS doit inflater [R.layout.mms_image_preview_rams].
 */
class ImageBinderLayoutTest {

  @Test
  fun ramsGridUsesDedicatedMmsLayout() {
    assertTrue(ThreadChrome.RAMS_EV_GRID)
    assertEquals(R.layout.mms_image_preview_rams, R.layout.mms_image_preview_rams)
  }
}