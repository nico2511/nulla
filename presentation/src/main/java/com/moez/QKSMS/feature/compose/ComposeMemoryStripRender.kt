/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripDiagnostic
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripLastDiagnostic
import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceMemoryDiagnostics
import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceDetectionService
import dev.octoshrimpy.quik.feature.compose.ondevice.formatBindFailureStack
import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceMessageSnapshotFactory
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ConversationMemoryStripVisibility
import io.realm.RealmResults
import dev.octoshrimpy.quik.model.Message

object ComposeMemoryStripRender {

    data class BindResult(
        val capsules: List<ConversationMemoryExtractor.Capsule>,
        val show: Boolean,
        val bindFailed: Boolean,
        val usedFallback: Boolean,
        val messageCount: Int,
        val entityCount: Int,
    )

    fun bind(
        strip: ConversationMemoryStripBinding,
        memoryBinder: ConversationMemoryBinder,
        detectionService: OnDeviceDetectionService,
        state: ComposeState,
    ): BindResult {
        if (!detectionService.enabled() || state.loading) {
            memoryBinder.bind(strip, emptyList())
            return BindResult(
                capsules = emptyList(),
                show = false,
                bindFailed = false,
                usedFallback = false,
                messageCount = 0,
                entityCount = 0,
            )
        }

        val realmMessages = state.messages?.second
        val loaded = realmMessages is RealmResults<*> && realmMessages.isLoaded && realmMessages.isValid
        var capsules = state.memoryCapsules
        var usedFallback = false
        var entityCount = 0
        var batchMessageCount = state.memoryCapsules.size

        if (loaded && detectionService.enabled()) {
            val batch = OnDeviceMessageSnapshotFactory.fromMessages(realmMessages!!)
            batchMessageCount = batch.messageCount
            entityCount = batch.snapshots.sumOf { snap ->
                detectionService.detectMessage(snap.messageId, snap.text, snap.dateMillis).size
            }
            if (capsules.isEmpty() &&
                !state.editingMode && state.selectedMessages == 0 && state.query.isEmpty()
            ) {
                val fromView = detectionService.memoryCapsules(batch.snapshots, batch.imageCount)
                if (fromView.isNotEmpty()) {
                    capsules = fromView
                    usedFallback = true
                }
            }
        }

        var bindError: Throwable? = null
        val bindFailed = runCatching {
            memoryBinder.bind(strip, capsules)
        }.onFailure { error ->
            bindError = error
            if (ConversationMemoryStripVisibility.shouldShowStrip(capsules)) {
                ComposeMemoryStripChrome.applyStripVisible(strip)
            } else {
                ComposeMemoryStripChrome.applyStripGone(strip)
            }
        }.isFailure

        val layout = measureStripLayout(strip)
        if (bindError != null) {
            OnDeviceMemoryDiagnostics.logBindFailure(
                threadId = state.threadId,
                capsuleCount = capsules.size,
                throwable = bindError!!,
                stripHeightPx = layout.heightPx,
                stripTopPx = layout.topPx,
                capsuleRowChildCount = layout.childCount,
            )
        }

        val messageCount = if (loaded) batchMessageCount else state.memoryCapsules.size

        val diag = MemoryStripDiagnostic(
            threadId = state.threadId,
            messageCount = messageCount,
            entityCount = entityCount,
            capsuleCount = capsules.size,
            detectionEnabled = detectionService.enabled(),
            viewVisible = strip.root.isVisible,
            bindFailed = bindFailed,
            usedRenderFallback = usedFallback,
            stripHeightPx = layout.heightPx,
            stripTopPx = layout.topPx,
            capsuleRowChildCount = layout.childCount,
            bindExceptionType = bindError?.javaClass?.name,
            bindExceptionMessage = bindError?.message,
            bindExceptionStack = bindError?.let { formatBindFailureStack(it) },
        )
        MemoryStripLastDiagnostic.record(diag)

        val show = strip.root.visibility == View.VISIBLE
        return BindResult(
            capsules = capsules,
            show = show,
            bindFailed = bindFailed,
            usedFallback = usedFallback,
            messageCount = messageCount,
            entityCount = entityCount,
        )
    }

    private data class StripLayoutSnapshot(
        val heightPx: Int,
        val topPx: Int,
        val childCount: Int,
    )

    private fun measureStripLayout(strip: ConversationMemoryStripBinding): StripLayoutSnapshot {
        val root = strip.root
        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        root.measure(width, height)
        return StripLayoutSnapshot(
            heightPx = root.measuredHeight,
            topPx = root.top,
            childCount = strip.memoryCapsuleRow.childCount,
        )
    }
}