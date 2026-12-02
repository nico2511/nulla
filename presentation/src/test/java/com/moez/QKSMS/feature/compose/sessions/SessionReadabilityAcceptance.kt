/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import org.junit.Assert.assertTrue

object SessionReadabilityAcceptance {

    data class ContrastSample(val label: String, val ratio: Double, val minRatio: Double)

    fun measureContrasts(context: Context): List<ContrastSample> {
        val bg = SessionThemeReadableColors.threadBackground(context)
        val body = SessionThemeReadableColors.bodyInk(context)
        val meta = SessionThemeReadableColors.metaInk(context)
        return listOf(
            ContrastSample("corps", SessionWcagContrast.ratio(body, bg), 7.0),
            ContrastSample("méta", SessionWcagContrast.ratio(meta, bg), 4.5),
        )
    }

    fun formatContrastReport(context: Context, themeName: String): String {
        return buildString {
            appendLine("theme=$themeName background=#${hex(SessionThemeReadableColors.threadBackground(context))}")
            measureContrasts(context).forEach { s ->
                appendLine(
                    "${s.label}=${SessionWcagContrast.formatRatio(s.ratio)} (min ${s.minRatio}:1) " +
                        "fg=#${hex(if (s.label == "corps") SessionThemeReadableColors.bodyInk(context) else SessionThemeReadableColors.metaInk(context))}",
                )
            }
        }
    }

    fun assertContrastMinimums(context: Context, themeName: String) {
        val failures = measureContrasts(context).filter { it.ratio + 1e-6 < it.minRatio }
        assertTrue(
            "$themeName: ${failures.joinToString { "${it.label} ${SessionWcagContrast.formatRatio(it.ratio)}" }}",
            failures.isEmpty(),
        )
    }

    private fun hex(color: Int): String =
        String.format("%06X", 0xFFFFFF and color)
}