/*
 * Copyright (C) 2026 nico2511
 *
 * Rapport de plantage local uniquement (aucun envoi réseau).
 */
package dev.octoshrimpy.quik.common.crash

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.text.format.DateFormat
import dev.octoshrimpy.quik.BuildConfig
import io.reactivex.exceptions.UndeliverableException
import io.reactivex.plugins.RxJavaPlugins
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

object NullaCrashReporter {

    private const val PREFS = "nulla_crash_reporter"
    private const val KEY_BANNER = "show_crash_banner"
    private const val KEY_LAST_THREAD = "last_compose_thread_id"
    private const val KEY_IMPORTED_EXIT_TS = "imported_exit_reason_keys"
    private const val DIR = "crash_reports"
    private const val MAX_FILES = 8

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var lastComposeThreadId: Long = -1L
        private set

    /** Tout en début de [Application.onCreate], avant [Application.onCreate]. */
    fun installEarly(application: Application) {
        appContext = application.applicationContext
        installUncaughtHandler(application)
    }

    /** Après RxDogTag / Realm, en fin de [Application.onCreate]. */
    fun finishInstall(application: Application) {
        appContext = application.applicationContext
        installRxJavaErrorHandler()
        importProcessExitReasons(application)
        reconcileCrashBannerFlag(application.applicationContext)
    }

    fun install(application: Application) {
        installEarly(application)
        finishInstall(application)
    }

    fun setLastComposeThreadId(threadId: Long) {
        if (threadId <= 0L) return
        lastComposeThreadId = threadId
        val ctx = appContext ?: return
        prefs(ctx).edit().putLong(KEY_LAST_THREAD, threadId).commit()
    }

    fun shouldShowCrashBanner(context: Context): Boolean {
        if (!prefs(context).getBoolean(KEY_BANNER, false)) return false
        val file = latestBannerWorthyReportFile(context) ?: return false
        val text = runCatching { file.readText() }.getOrNull() ?: return false
        return CrashBannerEligibility.reportTextShowsBanner(text)
    }

    fun dismissCrashBanner(context: Context) {
        prefs(context).edit().putBoolean(KEY_BANNER, false).commit()
    }

    fun recordHandled(category: String, detail: String, throwable: Throwable? = null) {
        val ctx = appContext ?: return
        writeCrashSync(
            ctx,
            throwable ?: RuntimeException(detail),
            kind = "handled",
            extra = "$category: $detail",
        )
    }

    /** Fermeture voulue Compose — journal local seulement, pas de bandeau. */
    fun recordComposeFinish(reason: String) {
        val ctx = appContext ?: return
        writeCrashSync(ctx, RuntimeException(reason), kind = "compose_finish", extra = reason)
    }

    fun onRealmError(error: Throwable, context: String = "realm") {
        val ctx = appContext ?: return
        writeCrashSync(ctx, error, kind = "realm", extra = context)
    }

    fun latestReportText(context: Context): String? {
        val file = latestReportFile(context) ?: return null
        return runCatching { file.readText() }.getOrNull()
    }

    fun latestReportPreview(context: Context): String {
        val text = latestReportText(context) ?: return ""
        return text.lineSequence().filter { it.isNotBlank() }.take(4).joinToString(" · ")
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

    private fun installUncaughtHandler(application: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            writeCrashSync(
                application.applicationContext,
                throwable,
                kind = "uncaught",
                extra = "thread=${thread.name}",
            )
            prefs(application).edit().putBoolean(KEY_BANNER, true).commit()
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun installRxJavaErrorHandler() {
        RxJavaPlugins.setErrorHandler { error ->
            val root = unwrapRxError(error)
            val ctx = appContext
            if (ctx != null) {
                writeCrashSync(ctx, root, kind = "rxjava", extra = "RxJavaPlugins undeliverable")
            }
        }
    }

    private fun unwrapRxError(error: Throwable): Throwable =
        when (error) {
            is UndeliverableException -> error.cause ?: error
            else -> error
        }

    private fun importProcessExitReasons(application: Application) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val am = application.getSystemService(ActivityManager::class.java) ?: return
        val ctx = application.applicationContext
        val imported = prefs(ctx).getStringSet(KEY_IMPORTED_EXIT_TS, emptySet())?.toMutableSet()
            ?: mutableSetOf()
        val reasons = runCatching {
            am.getHistoricalProcessExitReasons(application.packageName, 0, 12)
        }.getOrNull() ?: return

        for (reason in reasons) {
            val key = "exit_${reason.timestamp}"
            if (key in imported) continue
            val reasonName = exitReasonLabel(reason.reason)
            val trace = if (reason.reason == ApplicationExitInfo.REASON_ANR) {
                runCatching {
                    reason.traceInputStream?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            } else {
                null
            }
            writeExitInfoSync(
                ctx,
                timestamp = reason.timestamp,
                reason = reasonName,
                description = reason.description ?: "",
                importance = reason.importance,
                pss = reason.pss,
                rss = reason.rss,
                trace = trace,
            )
            imported.add(key)
        }
        prefs(ctx).edit().putStringSet(KEY_IMPORTED_EXIT_TS, imported).commit()
    }

    private fun exitReasonLabel(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_CRASH -> "CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE"
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_OTHER -> "OTHER"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_FREEZER -> "FREEZER"
        ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
        else -> "REASON_$reason"
    }

    private fun writeCrashSync(
        context: Context,
        throwable: Throwable,
        kind: String,
        extra: String,
    ) {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val timestamp = System.currentTimeMillis()
        val file = File(dir, "crash_$timestamp.txt")
        val composeThreadId = resolveComposeThreadId(context)
        val body = buildString {
            appendLine("kind=$kind")
            appendLine("version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("build=${BuildConfig.BUILD_TYPE}")
            appendLine("model=${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("sdk=${Build.VERSION.SDK_INT}")
            appendLine("time=${DateFormat.format("yyyy-MM-dd HH:mm:ss", Date(timestamp))}")
            appendLine("composeThreadId=$composeThreadId")
            appendLine("detail=$extra")
            appendLine()
            appendLine(stackTrace(throwable))
        }
        writeTextSync(file, body)
        rotate(dir)
    }

    private fun writeExitInfoSync(
        context: Context,
        timestamp: Long,
        reason: String,
        description: String,
        importance: Int,
        pss: Long,
        rss: Long,
        trace: String?,
    ) {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val file = File(dir, "exit_${timestamp}.txt")
        val composeThreadId = resolveComposeThreadId(context)
        val body = buildString {
            appendLine("kind=process_exit")
            appendLine("version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("build=${BuildConfig.BUILD_TYPE}")
            appendLine("model=${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("sdk=${Build.VERSION.SDK_INT}")
            appendLine("time=${DateFormat.format("yyyy-MM-dd HH:mm:ss", Date(timestamp))}")
            appendLine("composeThreadId=$composeThreadId")
            appendLine("exitReason=$reason")
            appendLine("importance=$importance")
            appendLine("pss=$pss")
            appendLine("rss=$rss")
            if (description.isNotBlank()) appendLine("description=$description")
            if (!trace.isNullOrBlank()) {
                appendLine()
                appendLine("trace=")
                appendLine(trace)
            }
        }
        writeTextSync(file, body)
        if (CrashBannerEligibility.exitReasonLabelShowsBanner(reason)) {
            prefs(context).edit().putBoolean(KEY_BANNER, true).commit()
        }
        rotate(dir)
    }

    internal fun recordProcessExitForTests(
        context: Context,
        reasonLabel: String,
        timestamp: Long = System.currentTimeMillis(),
    ) {
        writeExitInfoSync(context, timestamp, reasonLabel, "", 0, 0, 0, null)
        reconcileCrashBannerFlag(context)
    }

    private fun reconcileCrashBannerFlag(context: Context) {
        val prefs = prefs(context)
        if (!prefs.getBoolean(KEY_BANNER, false)) return
        if (latestBannerWorthyReportFile(context) == null) {
            prefs.edit().putBoolean(KEY_BANNER, false).commit()
        }
    }

    private fun writeTextSync(file: File, body: String) {
        runCatching {
            file.outputStream().use { out ->
                out.write(body.toByteArray(Charsets.UTF_8))
                out.fd.sync()
            }
        }
    }

    private fun resolveComposeThreadId(context: Context): Long {
        val live = lastComposeThreadId
        if (live > 0L) return live
        return prefs(context).getLong(KEY_LAST_THREAD, -1L)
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

    private fun latestBannerWorthyReportFile(context: Context): File? {
        val dir = File(context.filesDir, DIR)
        return dir.listFiles()
            ?.filter { it.isFile }
            ?.filter { file ->
                val text = runCatching { file.readText() }.getOrNull() ?: return@filter false
                CrashBannerEligibility.reportTextShowsBanner(text)
            }
            ?.maxByOrNull { it.lastModified() }
    }

    private fun stackTrace(throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}