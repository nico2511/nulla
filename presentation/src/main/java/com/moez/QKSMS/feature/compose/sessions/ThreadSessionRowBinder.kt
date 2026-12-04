/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.updateLayoutParams
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ThreadSessionRowBinder(
    private val context: Context,
    private val dateFormatter: DateFormatter,
) {

    private val sessionDayFormat = SimpleDateFormat("EEE d MMM", Locale.getDefault())

    fun bindHeader(
        view: View,
        header: ThreadSessionEngine.Row.SessionHeader,
        accent: Int = ContextCompat.getColor(context, R.color.thread_session_header_today),
    ) {
        val square = view.findViewById<View>(R.id.sessionSquare)
        val title = view.findViewById<TextView>(R.id.sessionTitle)
        val meta = view.findViewById<TextView>(R.id.sessionMeta)

        if (header.isToday) {
            square.setBackgroundResource(R.drawable.thread_session_header_today)
            square.setBackgroundTint(ThreadSessionAccent.headerTodaySquare(accent))
            title.text = context.getString(R.string.thread_day_today)
        } else {
            square.setBackgroundResource(R.drawable.thread_session_square_outline)
            val raw = sessionDayFormat.format(header.startMillis)
            title.text = raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        }
        val start = dateFormatter.getThreadColumnTime(header.startMillis)
        val end = dateFormatter.getThreadColumnTime(header.endMillis)
        meta.text = context.getString(
            R.string.thread_session_meta,
            start,
            end,
            header.messageCount,
        )
        meta.setTextColor(ContextCompat.getColor(context, R.color.thread_session_label))
        meta.textSize = 13f
    }

    fun bindSilence(view: View, silence: ThreadSessionEngine.Row.Silence) {
        val label = view.findViewById<TextView>(R.id.silenceLabel)
        val zigzag = view.findViewById<ImageView>(R.id.silenceZigzag)
        label.text = silence.label
        label.setTextColor(ContextCompat.getColor(context, R.color.thread_session_label))
        label.textSize = 12f
        zigzag.visibility = if (silence.zigzag) View.VISIBLE else View.GONE
        val minHeight = silence.heightDp.dpToPx(context)
        view.minimumHeight = minHeight
        view.updateLayoutParams { height = minHeight }
    }

    fun bindSansReponse(
        view: View,
        row: ThreadSessionEngine.Row.SansReponse,
        accent: Int = ContextCompat.getColor(context, R.color.thread_session_header_today),
    ) {
        view.findViewById<TextView>(R.id.sansReponseWait).text =
            ThreadSessionSansReponseFormat.formatWaitLabel(context, row.waitMillis)
        view.findViewById<TextView>(R.id.sansReponseLabel).text =
            context.getString(R.string.thread_sans_reponse_label)
        view.findViewById<TextView>(R.id.sansReponseWait).setTextColor(
            ThreadSessionAccent.sansReponseInk(accent),
        )
    }

    fun silenceLabel(gapMillis: Long): String {
        return ThreadSessionEngine.defaultSilenceLabel(gapMillis)
    }

    fun toolbarSessionsSubtitle(summary: ThreadSessionEngine.ThreadSummary): String {
        return context.resources.getQuantityString(
            R.plurals.thread_toolbar_sessions,
            summary.sessionCount,
            summary.sessionCount,
            summary.spanWeeks,
        )
    }
}