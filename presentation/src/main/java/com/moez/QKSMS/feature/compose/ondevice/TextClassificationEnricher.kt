/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.ondevice

import android.content.Context
import android.os.Build
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextClassifier
import android.view.textclassifier.TextLinks
import androidx.annotation.RequiresApi
import dev.octoshrimpy.quik.model.ondevice.DetectionEntity
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDevicePlaceGuards
import timber.log.Timber
import javax.inject.Inject

class TextClassificationEnricher @Inject constructor(
    private val context: Context,
) {

    fun enrich(text: String): List<DetectionEntity> = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || text.isBlank()) {
            return emptyList()
        }
        classifyApi28(text)
    }.getOrElse { error ->
        Timber.w(error, "TextClassifier enrich failed")
        emptyList()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun classifyApi28(text: String): List<DetectionEntity> {
        val manager = context.getSystemService(TextClassificationManager::class.java) ?: return emptyList()
        val classifier = manager.textClassifier ?: return emptyList()
        val trimmed = text.truncateForClassifier(classifier)
        val request = TextLinks.Request.Builder(trimmed).build()
        val links = try {
            classifier.generateLinks(request)
        } catch (error: Exception) {
            Timber.w(error, "generateLinks failed")
            return emptyList()
        }
        val entities = mutableListOf<DetectionEntity>()
        for (span in links.links) {
            val start = span.start.coerceIn(0, trimmed.length)
            val end = span.end.coerceIn(start, trimmed.length)
            if (start >= end) continue
            val slice = trimmed.substring(start, end)
            if (slice.isBlank()) continue
            val entity = if (span.entityCount > 0) span.getEntity(0) else ""
            when (entity) {
                TextClassifier.TYPE_ADDRESS -> if (!OnDevicePlaceGuards.isColloquialPlace(slice)) {
                    entities += DetectionEntity(
                        kind = Kind.ADDRESS,
                        labelKey = "adresse",
                        displayValue = slice,
                        copyPayload = slice,
                        geoQuery = slice,
                        showInThread = true,
                        score = 60,
                        threadSubtitle = slice,
                    )
                }
                TextClassifier.TYPE_DATE, TextClassifier.TYPE_DATE_TIME -> {
                    // Dates brutes sans heure → pas de capsule mémoire (évite faux rendez-vous).
                }
                TextClassifier.TYPE_PHONE -> entities += DetectionEntity(
                    kind = Kind.PHONE,
                    labelKey = "téléphone",
                    displayValue = slice,
                    copyPayload = slice,
                    phoneUri = "tel:${slice.filter { it.isDigit() || it == '+' }}",
                    showInThread = false,
                    score = 50,
                )
                TextClassifier.TYPE_URL -> entities += DetectionEntity(
                    kind = Kind.LINK,
                    labelKey = "lien",
                    displayValue = slice,
                    copyPayload = slice,
                    linkUrl = slice,
                    showInThread = false,
                    score = 35,
                )
            }
        }
        return entities
    }

  private fun String.truncateForClassifier(classifier: TextClassifier): String {
        val max = runCatching { classifier.getMaxGenerateLinksTextLength() }
            .getOrDefault(DEFAULT_MAX_GENERATE_LINKS)
            .coerceAtLeast(1)
        if (length <= max) return this
        return substring(0, max)
    }

    companion object {
        private const val DEFAULT_MAX_GENERATE_LINKS = 8_000
    }
}