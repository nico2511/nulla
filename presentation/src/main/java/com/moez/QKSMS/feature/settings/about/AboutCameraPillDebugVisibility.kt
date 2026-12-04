/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.settings.about

import dev.octoshrimpy.quik.BuildConfig

object AboutCameraPillDebugVisibility {
    fun showCameraPillDebugSection(isDebugBuild: Boolean = BuildConfig.DEBUG): Boolean = isDebugBuild
}