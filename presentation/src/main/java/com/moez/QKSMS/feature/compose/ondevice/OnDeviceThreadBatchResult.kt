/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

data class OnDeviceThreadBatchResult(
    val capsules: List<ConversationMemoryExtractor.Capsule>,
    val threadCards: Map<Long, ThreadCard>,
    val agendaTime: String?,
    val entityCount: Int,
    val messageCount: Int,
)