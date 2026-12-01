/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import timber.log.Timber

object OnDeviceMemoryDiagnostics {

    private const val TAG = "NullaMemory"

    fun log(
        threadId: Long,
        snapshotCount: Int,
        capsuleCount: Int,
        detectionEnabled: Boolean,
    ) {
        val visible = detectionEnabled && capsuleCount > 0
        val line = "thread=$threadId enabled=$detectionEnabled snapshots=$snapshotCount capsules=$capsuleCount visible=$visible"
        Timber.tag(TAG).i(line)
        if (detectionEnabled && snapshotCount > 0 && capsuleCount == 0) {
            NullaCrashReporter.recordHandled("memory_strip", "empty_capsules $line")
        }
    }

    fun logError(threadId: Long, error: Throwable) {
        val line = "thread=$threadId detection_error=${error.javaClass.simpleName}:${error.message}"
        Timber.tag(TAG).w(error, line)
        NullaCrashReporter.recordHandled("memory_strip", line, error)
    }

    fun logBind(threadId: Long, capsuleCount: Int, show: Boolean, bindFailed: Boolean) {
        val line = "bind thread=$threadId capsules=$capsuleCount show=$show bindFailed=$bindFailed"
        Timber.tag(TAG).i(line)
    }
}