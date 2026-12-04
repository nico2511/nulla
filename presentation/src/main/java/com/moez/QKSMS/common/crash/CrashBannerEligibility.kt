/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.crash

/**
 * Le bandeau « Nulla a planté » ne concerne que les vrais plantages depuis la dernière session.
 */
object CrashBannerEligibility {

    private val bannerExitReasons = setOf(
        "CRASH",
        "CRASH_NATIVE",
        "ANR",
    )

    private val ignoredExitReasons = setOf(
        "EXIT_SELF",
        "OTHER",
        "LOW_MEMORY",
        "SIGNALED",
        "PERMISSION_CHANGE",
        "USER_REQUESTED",
        "USER_STOPPED",
        "PACKAGE_UPDATED",
        "PACKAGE_STATE_CHANGE",
        "FREEZER",
        "DEPENDENCY_DIED",
    )

    fun exitReasonLabelShowsBanner(label: String): Boolean = label in bannerExitReasons

    fun exitReasonLabelIgnored(label: String): Boolean = label in ignoredExitReasons

    fun reportTextShowsBanner(reportText: String): Boolean {
        val lines = reportText.lineSequence().take(24).toList()
        val kind = lines.firstOrNull { it.startsWith("kind=") }?.substringAfter("=")?.trim().orEmpty()
        return when (kind) {
            "uncaught" -> true
            "process_exit" -> {
                val reason = lines.firstOrNull { it.startsWith("exitReason=") }
                    ?.substringAfter("=")?.trim().orEmpty()
                exitReasonLabelShowsBanner(reason)
            }
            else -> false
        }
    }
}