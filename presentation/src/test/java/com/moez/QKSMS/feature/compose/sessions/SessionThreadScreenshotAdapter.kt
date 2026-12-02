/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding
import dev.octoshrimpy.quik.feature.compose.ThreadChrome

/**
 * Réplique les types de vue et le chrome séances de [MessagesAdapter] pour les captures Robolectric,
 * sans Realm.
 */
class SessionThreadScreenshotAdapter(
    private val context: Context,
    dateFormatter: DateFormatter,
    messages: List<SessionFakeMessage>,
    nowMillis: Long = System.currentTimeMillis(),
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    data class SessionFakeMessage(
        val id: Long,
        val dateMillis: Long,
        val incoming: Boolean,
        val text: String,
        val showImagePart: Boolean = false,
        val showAudioPart: Boolean = false,
    )

    companion object {
        const val VIEW_TYPE_MESSAGE_IN = 0
        const val VIEW_TYPE_MESSAGE_OUT = 1
        const val VIEW_TYPE_SESSION_HEADER = 2
        const val VIEW_TYPE_SESSION_SILENCE = 3
        const val VIEW_TYPE_SANS_REPONSE = 4
    }

    private val inflater = LayoutInflater.from(context)
    private val rowBinder = ThreadSessionRowBinder(context, dateFormatter)
    private val slices = messages.map {
        ThreadSessionEngine.MessageSlice(it.id, it.dateMillis, isMe = !it.incoming)
    }
    private val bodies = messages.associateBy { it.id }
    private val todayStart = java.util.Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    val sessionRows: List<ThreadSessionEngine.Row> = ThreadSessionEngine.buildRows(
        messages = slices,
        nowMillis = nowMillis,
        todayStartMillis = todayStart,
        formatTime = dateFormatter::getThreadColumnTime,
        formatSessionDayTitle = { _, isToday ->
            if (isToday) context.getString(R.string.thread_day_today) else ""
        },
        silenceLabel = rowBinder::silenceLabel,
    )

    val toolbarSubtitle: String? = run {
        val summary = ThreadSessionEngine.summarize(slices, nowMillis)
        if (summary.sessionCount > 0) rowBinder.toolbarSessionsSubtitle(summary) else null
    }

    init {
        require(ThreadChrome.SESSIONS_LAYOUT) { "SESSIONS_LAYOUT must be enabled for session screenshots" }
    }

    override fun getItemCount() = sessionRows.size

    override fun getItemViewType(position: Int) = when (val row = sessionRows[position]) {
        is ThreadSessionEngine.Row.SessionHeader -> VIEW_TYPE_SESSION_HEADER
        is ThreadSessionEngine.Row.Silence -> VIEW_TYPE_SESSION_SILENCE
        is ThreadSessionEngine.Row.SansReponse -> VIEW_TYPE_SANS_REPONSE
        is ThreadSessionEngine.Row.Message -> if (row.slice.isMe) VIEW_TYPE_MESSAGE_OUT else VIEW_TYPE_MESSAGE_IN
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layout = when (viewType) {
            VIEW_TYPE_SESSION_HEADER -> R.layout.thread_list_session_header
            VIEW_TYPE_SESSION_SILENCE -> R.layout.thread_list_session_silence
            VIEW_TYPE_SANS_REPONSE -> R.layout.thread_list_sans_reponse
            VIEW_TYPE_MESSAGE_OUT -> R.layout.message_list_item_out
            else -> R.layout.message_list_item_in
        }
        return object : RecyclerView.ViewHolder(inflater.inflate(layout, parent, false)) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = sessionRows[position]) {
            is ThreadSessionEngine.Row.SessionHeader -> rowBinder.bindHeader(holder.itemView, row)
            is ThreadSessionEngine.Row.Silence -> rowBinder.bindSilence(holder.itemView, row)
            is ThreadSessionEngine.Row.SansReponse -> rowBinder.bindSansReponse(holder.itemView, row)
            is ThreadSessionEngine.Row.Message -> bindMessage(holder, row)
        }
    }

    private fun bindMessage(holder: RecyclerView.ViewHolder, row: ThreadSessionEngine.Row.Message) {
        val fake = bodies[row.slice.id] ?: return
        val accent = context.getColor(R.color.tools_theme)
        if (row.slice.isMe) {
            val binding = MessageListItemOutBinding.bind(holder.itemView)
            binding.body.text = fake.text
            ThreadSessionMessageStyle.applyOutgoing(binding, row.chrome)
            wireMms(binding.parts, binding.mmsCaption, fake)
        } else {
            val binding = MessageListItemInBinding.bind(holder.itemView)
            binding.body.text = fake.text
            ThreadSessionMessageStyle.applyIncoming(binding, row.chrome, accent)
            wireMms(binding.parts, binding.mmsCaption, fake)
        }
    }

    private fun wireMms(parts: RecyclerView, caption: android.widget.TextView, fake: SessionFakeMessage) {
        if (!fake.showImagePart && !fake.showAudioPart) {
            parts.setVisible(false)
            caption.setVisible(false)
            return
        }
        parts.setVisible(true)
        caption.setVisible(true)
        caption.text = when {
            fake.showImagePart -> "MMS · 1 photo"
            fake.showAudioPart -> "MMS · vocal"
            else -> ""
        }
        parts.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        parts.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = 1
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val layout = when {
                    fake.showImagePart -> R.layout.mms_image_preview_rams
                    else -> R.layout.thread_session_audio_preview
                }
                val view = inflater.inflate(layout, parent, false)
                if (fake.showImagePart) {
                    view.findViewById<ImageView?>(R.id.thumbnail)?.setBackgroundColor(0xFFE0DDD6.toInt())
                } else {
                    ThreadSessionAudioPreview.bindSessionPlaceholders(view, "0:42", fake.id)
                }
                return object : RecyclerView.ViewHolder(view) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        }
    }
}