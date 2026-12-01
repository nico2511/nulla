/*
 * Copyright (C) 2026 nico2511
 *
 * Rapport de plantage local uniquement (aucun envoi réseau).
 */
package dev.octoshrimpy.quik.common.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.text.format.DateFormat
import dev.octoshrimpy.quik.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

object NullaCrashReporter {

    private const val PREFS = "nulla_crash_reporter"
    private const val KEY_BANNER = "show_crash_banner"
    private const val DIR = "crash_reports"
    private const val MAX_FILES = 5

    @Volatile
    private var appContext: Context? = null

    fun install(application: android.app.Application) {
        appContext = application.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            writeCrash(throwable, kind = "uncaught", extra = "thread=${thread.name}")
            prefs(application).edit().putBoolean(KEY_BANNER, true).apply()
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun shouldShowCrashBanner(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BANNER, false) && latestReportFile(context) != null

    fun dismissCrashBanner(context: Context) {
        prefs(context).edit().putBoolean(KEY_BANNER, false).apply()
    }

    fun recordHandled(category: String, detail: String, throwable: Throwable? = null) {
        val ctx = appContext ?: return
        writeCrash(
            throwable ?: RuntimeException(detail),
            kind = "handled",
            extra = "$category: $detail",
        )
    }

    fun recordComposeFinish(reason: String) {
        recordHandled("compose_finish", reason)
    }

    fun latestReportText(context: Context): String? {
        val file = latestReportFile(context) ?: return null
        return runCatching { file.readText() }.getOrNull()
    }

    fun copyLatestReport(context: Context): Boolean {
        val text = latestReportText(context) ?: return false
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Nulla crash report", text))
        return true
    }

    fun shareLatestReportIntent(context: Context): Intent? {
        val text = latestReportText(context) ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Nulla crash report")
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun writeCrash(throwable: Throwable, kind: String, extra: String) {
        val ctx = appContext ?: return
        val dir = File(ctx.filesDir, DIR).apply { mkdirs() }
        val timestamp = System.currentTimeMillis()
        val file = File(dir, "crash_$timestamp.txt")
        val body = buildString {
            appendLine("kind=$kind")
            appendLine("version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("build=${BuildConfig.BUILD_TYPE}")
            appendLine("model=${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("sdk=${Build.VERSION.SDK_INT}")
            appendLine("time=${DateFormat.format("yyyy-MM-dd HH:mm:ss", Date(timestamp))}")
            appendLine("detail=$extra")
            appendLine()
            appendLine(stackTrace(throwable))
        }
        runCatching {
            file.writeText(body)
            rotate(dir)
        }
    }

    private fun rotate(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }
            ?: return
        if (files.size <= MAX_FILES) return
        files.drop(MAX_FILES).forEach { it.delete() }
    }

    private fun latestReportFile(context: Context): File? {
        val dir = File(context.filesDir, DIR)
        return dir.listFiles()?.filter { it.isFile }?.maxByOrNull { it.lastModified() }
    }

    private fun stackTrace(throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}