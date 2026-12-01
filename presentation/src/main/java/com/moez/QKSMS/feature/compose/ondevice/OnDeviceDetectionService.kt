/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import android.util.LruCache
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.getText
import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.ThreadCard
import dev.octoshrimpy.quik.util.Preferences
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

    fun detectMessage(messageId: Long, text: String, referenceTimeMillis: Long = System.currentTimeMillis()): List<DetectionEntity> {
        if (!enabled() || text.isBlank()) return emptyList()
        synchronized(cache) {
            cache.get(messageId)?.let { return it }
        }
        val extra = enricher.enrich(text)
        val merged = OnDeviceDetectionEngine.detectInText(text, referenceTimeMillis, extra)
        synchronized(cache) {
            cache.put(messageId, merged)
        }
        return merged
    }

    fun threadCards(messages: List<Message>): Map<Long, ThreadCard> {
        if (!enabled()) return emptyMap()
        val out = LinkedHashMap<Long, ThreadCard>()
        for (message in messages) {
            val text = message.getText()
            if (text.isBlank()) continue
            val entities = detectMessage(message.id, text, message.date)
            val card = OnDeviceDetectionEngine.threadCard(message.id, entities) ?: continue
            out[message.id] = card
        }
        return out
    }

    fun memoryCapsules(
        messages: List<Message>,
        imageCount: Int,
        locale: Locale = Locale.getDefault(),
    ): List<ConversationMemoryExtractor.Capsule> {
        if (!enabled()) {
            return ConversationMemoryExtractor.mergeWithMms(emptyList(), imageCount)
        }
        val texts = messages.map { it.getText() }.asReversed()
        val ref = messages.lastOrNull()?.date ?: System.currentTimeMillis()
        val base = ConversationMemoryExtractor.fromMessageTexts(texts, ref, locale)
        return ConversationMemoryExtractor.mergeWithMms(base, imageCount)
    }

    fun agendaChipTime(messages: List<Message>): String? {
        if (!enabled()) return null
        val texts = messages.map { it.getText() }.asReversed()
        val ref = messages.lastOrNull()?.date ?: System.currentTimeMillis()
        return ConversationMemoryExtractor.agendaTimeFromTexts(texts, ref)
    }

    fun invalidate(messageId: Long) {
        synchronized(cache) { cache.remove(messageId) }
    }
}