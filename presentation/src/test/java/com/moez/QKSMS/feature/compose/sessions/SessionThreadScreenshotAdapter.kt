/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.model.ondevice.ActionLabel
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

class SessionThreadScreenshotAdapter(
    private val context: Context,
    dateFormatter: DateFormatter,
    messages: List<SessionFakeMessage>,
    nowMillis: Long = System.currentTimeMillis(),
    toolbarSubtitleOverride: String? = null,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    data class SessionFakeMessage(
        val id: Long,
        val dateMillis: Long,
        val incoming: Boolean,
        val text: String,
        val showImagePart: Boolean = false,
        val imageCount: Int = 1,
        val showAudioPart: Boolean = false,
        val showVcard: Boolean = false,
        val inlineCode: String? = null,
        val quoteExcerpt: String? = null,
        val threadCard: ThreadCard? = null,
    )

    companion object {
        const val VIEW_TYPE_MESSAGE_IN = 5
        const val VIEW_TYPE_MESSAGE_OUT = 6
        const val VIEW_TYPE_SESSION_HEADER = 2
        const val VIEW_TYPE_SESSION_SILENCE = 3
        const val VIEW_TYPE_SANS_REPONSE = 4

        private val MOSAIC_IDS = listOf(
            R.drawable.camille_mosaic_1,
            R.drawable.camille_mosaic_2,
            R.drawable.camille_mosaic_3,
            R.drawable.camille_mosaic_4,
            R.drawable.camille_mosaic_5,
            R.drawable.camille_mosaic_6,
        )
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

    val toolbarSubtitle: String? = toolbarSubtitleOverride ?: run {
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
            else -> R.layout.thread_session_message_row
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
        val itemView = holder.itemView
        itemView.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        val isOutgoing = row.slice.isMe
        SessionMessageRowBinder.bindChromeShell(itemView, row.chrome, isOutgoing)
        val body = itemView.findViewById<TextView>(R.id.sessionRowBody)
        SessionMessageRowBinder.styleBody(body, isOutgoing)
        if (fake.inlineCode != null) {
            ThreadSessionMessageStyle.applyInlineCodeToken(body, fake.text, fake.inlineCode)
        } else {
            body.text = fake.text
        }
        body.setVisible(fake.text.isNotBlank() || fake.inlineCode != null)

        SessionMessageRowBinder.bindQuote(itemView, fake.quoteExcerpt != null, fake.quoteExcerpt, isOutgoing)

        val attachmentsVisible = fake.showVcard || fake.showAudioPart || fake.showImagePart || fake.threadCard != null
        SessionMessageRowBinder.bindAttachmentsVisible(itemView, attachmentsVisible)
        itemView.findViewById<View>(R.id.sessionParts).setVisible(false)
        itemView.findViewById<View>(R.id.sessionMosaicHost).setVisible(false)

        if (fake.showImagePart) {
            val mosaic = itemView.findViewById<View>(R.id.sessionMosaicHost)
            mosaic.setVisible(true)
            SessionMosaicPreview.bind(mosaic, MOSAIC_IDS)
            itemView.post { itemView.requestLayout() }
        }
        if (fake.showVcard) {
            val bodyColumn = itemView.findViewById<android.widget.LinearLayout>(R.id.sessionContentColumn)
            itemView.findViewById<View>(R.id.sessionParts).setVisible(false)
            if (bodyColumn.findViewById<View>(R.id.name) == null) {
                val vcard = inflater.inflate(R.layout.mms_vcard_list_item, bodyColumn, false)
                bodyColumn.addView(vcard)
            }
            SessionMessageRowBinder.bindAttachmentsVisible(itemView, true)
        }
        if (fake.showAudioPart) {
            val audio = inflater.inflate(R.layout.thread_session_audio_preview, itemView as ViewGroup, false)
            itemView.findViewById<View>(R.id.sessionParts).setVisible(true)
            ThreadSessionAudioPreview.bindSessionPlaceholders(audio, "0:42", fake.id)
            val parts = itemView.findViewById<RecyclerView>(R.id.sessionParts)
            parts.layoutManager = LinearLayoutManager(context)
            parts.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount() = 1
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
                    object : RecyclerView.ViewHolder(audio) {}
                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
            }
        }
        bindDetected(itemView, fake.threadCard)
    }

    private fun bindDetected(itemView: View, card: ThreadCard?) {
        val host = itemView.findViewById<View>(R.id.sessionDetectedCardHost) ?: return
        if (card == null) {
            host.setVisible(false)
            return
        }
        host.setVisible(true)
        val slot = ThreadDetectedCardRamsBinding.bind(host)
        slot.detectedTime.text = card.timeLabel
        slot.detectedSubtitle.text = card.title
        slot.detectedLabel.text = context.getString(R.string.thread_detected_on_device)
        slot.detectedActions.removeAllViews()
        for (action in OnDeviceDetectionEngine.cardActions(card.entity)) {
            val chip = inflater.inflate(R.layout.thread_detected_action_chip, slot.detectedActions, false) as TextView
            chip.text = when (action.labelResKey) {
                ActionLabel.ADD_AGENDA -> "Ajouter"
                else -> context.getString(R.string.thread_detected_copy)
            }
            if (action.highlight) {
                chip.setBackgroundResource(R.drawable.rams_compose_ctx_chip_hl)
                chip.setTextColor(context.getColor(R.color.tools_theme))
            }
            slot.detectedActions.addView(chip)
        }
        slot.detectedActions.setVisible(slot.detectedActions.childCount > 0)
    }
}