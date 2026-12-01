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
import javax.inject.Inject

class TextClassificationEnricher @Inject constructor(
    private val context: Context,
) {

    fun enrich(text: String): List<DetectionEntity> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || text.isBlank()) {
            return emptyList()
        }
        return classifyApi28(text)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun classifyApi28(text: String): List<DetectionEntity> {
        val manager = context.getSystemService(TextClassificationManager::class.java) ?: return emptyList()
        val classifier = manager.textClassifier ?: return emptyList()
        val request = TextLinks.Request.Builder(text).build()
        val links = try {
            classifier.generateLinks(request)
        } catch (_: Exception) {
            return emptyList()
        }
        val entities = mutableListOf<DetectionEntity>()
        for (span in links.links) {
            val slice = text.substring(span.start, span.end)
            if (slice.isBlank()) continue
            val entity = if (span.entityCount > 0) span.getEntity(0) else ""
            when (entity) {
                TextClassifier.TYPE_ADDRESS -> entities += DetectionEntity(
                    kind = Kind.ADDRESS,
                    labelKey = "adresse",
                    displayValue = slice,
                    copyPayload = slice,
                    geoQuery = slice,
                    showInThread = true,
                    score = 60,
                    threadSubtitle = slice,
                )
                TextClassifier.TYPE_DATE, TextClassifier.TYPE_DATE_TIME -> entities += DetectionEntity(
                    kind = Kind.APPOINTMENT,
                    labelKey = "date",
                    displayValue = slice,
                    copyPayload = slice,
                    showInThread = false,
                    score = 45,
                )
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
}