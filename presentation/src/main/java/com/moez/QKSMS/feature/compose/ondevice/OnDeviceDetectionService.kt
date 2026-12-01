/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import android.util.LruCache
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.ThreadCard
import dev.octoshrimpy.quik.util.Preferences
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnDeviceDetectionService @Inject constructor(
    private val enricher: TextClassificationEnricher,
    private val prefs: Preferences,
) {

    private val cache = LruCache<Long, List<DetectionEntity>>(512)

    fun enabled(): Boolean = prefs.onDeviceDetection.get()

    fun detectMessage(
        messageId: Long,
        text: String,
        referenceTimeMillis: Long = System.currentTimeMillis(),
    ): List<DetectionEntity> = runCatching {
        if (!enabled() || text.isBlank()) return emptyList()
        synchronized(cache) {
            cache.get(messageId)?.let { return it }
        }
        val extra = enricher.enrich(text)
        val merged = OnDeviceDetectionEngine.detectInText(text, referenceTimeMillis, extra)
        synchronized(cache) {
            cache.put(messageId, merged)
        }
        merged
    }.getOrElse { error ->
        Timber.w(error, "On-device detect failed for messageId=%s", messageId)
        emptyList()
    }

    fun threadCards(snapshots: List<OnDeviceMessageSnapshot>): Map<Long, ThreadCard> {
        if (!enabled()) return emptyMap()
        val out = LinkedHashMap<Long, ThreadCard>()
        for (snapshot in snapshots) {
            runCatching {
                if (snapshot.text.isBlank()) return@runCatching
                val entities = detectMessage(snapshot.messageId, snapshot.text, snapshot.dateMillis)
                val card = OnDeviceDetectionEngine.threadCard(snapshot.messageId, entities) ?: return@runCatching
                out[snapshot.messageId] = card
            }.onFailure { error ->
                Timber.w(error, "On-device thread card failed for messageId=%s", snapshot.messageId)
            }
        }
        return out
    }

    fun memoryCapsules(
        snapshots: List<OnDeviceMessageSnapshot>,
        imageCount: Int,
        locale: Locale = Locale.getDefault(),
    ): List<ConversationMemoryExtractor.Capsule> = runCatching {
        if (!enabled()) {
            return ConversationMemoryExtractor.mergeWithMms(emptyList(), imageCount)
        }
        val entityLists = snapshots.map { snapshot ->
            detectMessage(snapshot.messageId, snapshot.text, snapshot.dateMillis)
        }
        val engineCaps = OnDeviceDetectionEngine.memoryCapsulesFromEntityLists(
            entityLists,
            imageCount = imageCount,
            locale = locale,
        )
        val base = ConversationMemoryExtractor.fromEngineMemoryCapsules(engineCaps)
        ConversationMemoryExtractor.mergeWithMms(base, imageCount)
    }.getOrElse { error ->
        Timber.w(error, "On-device memory capsules failed")
        ConversationMemoryExtractor.mergeWithMms(emptyList(), imageCount)
    }

    fun agendaChipTime(snapshots: List<OnDeviceMessageSnapshot>): String? = runCatching {
        if (!enabled()) return null
        val entities = snapshots.flatMap { snapshot ->
            detectMessage(snapshot.messageId, snapshot.text, snapshot.dateMillis)
        }
        OnDeviceDetectionEngine.agendaChipTime(emptyList(), entities)
    }.getOrElse { error ->
        Timber.w(error, "On-device agenda chip failed")
        null
    }

    fun invalidate(messageId: Long) {
        synchronized(cache) { cache.remove(messageId) }
    }
}