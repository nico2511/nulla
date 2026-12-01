/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import dev.octoshrimpy.quik.model.Message
import io.realm.RealmResults
import timber.log.Timber

data class OnDeviceSnapshotBatch(
    val threadId: Long,
    val snapshots: List<OnDeviceMessageSnapshot>,
    val imageCount: Int,
    val messageCount: Int,
)

object OnDeviceMessageSnapshotFactory {

    fun fromMessages(messageList: Iterable<Message>): OnDeviceSnapshotBatch {
        return runCatching {
            val realm = messageList as? RealmResults<*>
            if (realm != null && (!realm.isLoaded || !realm.isValid)) {
                return OnDeviceSnapshotBatch(0L, emptyList(), 0, 0)
            }
            var imageCount = 0
            var threadId = 0L
            var messageCount = 0
            val snapshots = mutableListOf<OnDeviceMessageSnapshot>()
            for (message in messageList) {
                messageCount++
                if (threadId == 0L) threadId = message.threadId
                val text = runCatching { message.getText() }.getOrElse { "" }
                imageCount += runCatching {
                    message.parts.count { part -> part.type.startsWith("image") }
                }.getOrDefault(0)
                snapshots += OnDeviceMessageSnapshot(
                    messageId = message.id,
                    text = text,
                    dateMillis = message.date,
                )
            }
            OnDeviceSnapshotBatch(threadId, snapshots, imageCount, messageCount)
        }.getOrElse { error ->
            Timber.w(error, "Failed to snapshot messages for on-device detection")
            OnDeviceSnapshotBatch(0L, emptyList(), 0, 0)
        }
    }
}