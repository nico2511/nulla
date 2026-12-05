/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

@Singleton
class CameraPillDebugPreferences @Inject constructor(
    context: Context,
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var offsetX: Int
        get() = resolveStoredOffset(KEY_OFFSET_X, defaultWhenAbsent = 0)
        set(value) = prefs.edit().putInt(KEY_OFFSET_X, value.coerceIn(MIN_OFFSET, MAX_OFFSET)).apply()

    var offsetY: Int
        get() = resolveStoredOffset(
            KEY_OFFSET_Y,
            defaultWhenAbsent = CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx(),
        )
        set(value) = prefs.edit().putInt(KEY_OFFSET_Y, value.coerceIn(MIN_OFFSET, MAX_OFFSET)).apply()

    internal fun resolveStoredOffsetPx(
        key: String,
        defaultWhenAbsent: Int,
        model: String,
        device: String,
    ): Int {
        val absentDefault = when (key) {
            KEY_OFFSET_Y -> CameraPillNothing3aDevice.defaultHoleCalibrationOffsetYPx(model, device)
            else -> defaultWhenAbsent
        }
        val raw = if (prefs.contains(key)) prefs.getInt(key, absentDefault) else absentDefault
        return raw.coerceIn(MIN_OFFSET, MAX_OFFSET)
    }

    private fun resolveStoredOffset(key: String, defaultWhenAbsent: Int): Int =
        resolveStoredOffsetPx(key, defaultWhenAbsent, Build.MODEL, Build.DEVICE)

    var slowAnimations5x: Boolean
        get() = prefs.getBoolean(KEY_SLOW_ANIM_5X, false)
        set(value) = prefs.edit().putBoolean(KEY_SLOW_ANIM_5X, value).apply()

    fun nudgeOffset(deltaX: Int, deltaY: Int) {
        offsetX = (offsetX + deltaX).coerceIn(MIN_OFFSET, MAX_OFFSET)
        offsetY = (offsetY + deltaY).coerceIn(MIN_OFFSET, MAX_OFFSET)
    }

    fun resetOffset() {
        offsetX = 0
        offsetY = 0
    }

    companion object {
        const val PREFS_NAME = "camera_pill_debug"
        const val KEY_OFFSET_X = "hole_offset_x_px"
        const val KEY_OFFSET_Y = "hole_offset_y_px"
        const val KEY_SLOW_ANIM_5X = "slow_anim_5x"
        const val MIN_OFFSET = -40
        const val MAX_OFFSET = 40
    }
}