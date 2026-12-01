/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.core.view.isVisible
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripDiagnostic
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripLastDiagnostic
import dev.octoshrimpy.quik.feature.compose.ondevice.OnDeviceDetectionService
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
        val realmMessages = state.messages?.second
        val loaded = realmMessages is RealmResults<*> && realmMessages.isLoaded && realmMessages.isValid
        var capsules = state.memoryCapsules
        var usedFallback = false
        var entityCount = 0

        if (loaded && capsules.isEmpty() && detectionService.enabled() &&
            !state.editingMode && state.selectedMessages == 0 && state.query.isEmpty()
        ) {
            val batch = OnDeviceMessageSnapshotFactory.fromMessages(realmMessages!!)
            entityCount = batch.snapshots.sumOf { snap ->
                detectionService.detectMessage(snap.messageId, snap.text, snap.dateMillis).size
            }
            val fromView = detectionService.memoryCapsules(batch.snapshots, batch.imageCount)
            if (fromView.isNotEmpty()) {
                capsules = fromView
                usedFallback = true
            }
        }

        val bindFailed = runCatching {
            memoryBinder.bind(strip, capsules)
        }.onFailure {
            if (ConversationMemoryStripVisibility.shouldShowStrip(capsules)) {
                strip.root.isVisible = true
            }
        }.isFailure

        val messageCount = if (loaded) OnDeviceMessageSnapshotFactory.fromMessages(realmMessages!!).messageCount
        else state.memoryCapsules.size

        val diag = MemoryStripDiagnostic(
            threadId = state.threadId,
            messageCount = messageCount,
            entityCount = entityCount,
            capsuleCount = capsules.size,
            detectionEnabled = detectionService.enabled(),
            viewVisible = strip.root.isVisible,
            bindFailed = bindFailed,
            usedRenderFallback = usedFallback,
        )
        MemoryStripLastDiagnostic.record(diag)

        return BindResult(
            capsules = capsules,
            show = strip.root.isVisible,
            bindFailed = bindFailed,
            usedFallback = usedFallback,
            messageCount = messageCount,
            entityCount = entityCount,
        )
    }
}