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

    fun logGalleryBind(threadId: Long, itemCount: Int, show: Boolean, bindFailed: Boolean) {
        val line = "gallery_bind thread=$threadId items=$itemCount show=$show bindFailed=$bindFailed"
        Timber.tag(dev.octoshrimpy.quik.model.ConversationAttachmentGallery.GalleryIndexLog.TAG).i(line)
        Timber.tag(TAG).i(line)
    }

    fun logGalleryBindFailure(
        threadId: Long,
        itemCount: Int,
        throwable: Throwable,
        capsuleRowChildCount: Int,
    ) {
        val line = buildString {
            append("gallery_bind_fail thread=$threadId items=$itemCount ")
            append("children=$capsuleRowChildCount ")
            append("${throwable.javaClass.name}: ${throwable.message}")
        }
        Timber.tag(TAG).w(throwable, line)
        NullaCrashReporter.recordHandled("gallery_strip_bind", line, throwable)
    }
}