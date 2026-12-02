/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.model.ondevice.ActionLabel
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

/**
 * Réplique les types de vue et le chrome séances de [MessagesAdapter] pour les captures Robolectric,
 * sans Realm.
 */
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
        val showCodeToken: Boolean = false,
        val quoteExcerpt: String? = null,
        val threadCard: ThreadCard? = null,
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
            binding.quote.setVisible(fake.quoteExcerpt != null)
            if (fake.quoteExcerpt != null) {
                binding.quoteExcerpt.text = fake.quoteExcerpt
            }
            ThreadSessionMessageStyle.applyOutgoing(binding, row.chrome)
            wireMms(binding.parts, binding.mmsCaption, fake)
        } else {
            val binding = MessageListItemInBinding.bind(holder.itemView)
            binding.body.text = fake.text
            binding.body.setVisible(fake.text.isNotBlank())
            ThreadSessionMessageStyle.applyIncoming(binding, row.chrome, accent)
            wireMms(binding.parts, binding.mmsCaption, fake)
            bindDetected(binding.detectedCard, fake.threadCard)
        }
    }

    private fun bindDetected(slot: ThreadDetectedCardRamsBinding, card: ThreadCard?) {
        if (card == null) {
            slot.root.setVisible(false)
            slot.detectedActions.removeAllViews()
            return
        }
        slot.root.setVisible(true)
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

    private fun wireMms(parts: RecyclerView, caption: TextView, fake: SessionFakeMessage) {
        val kinds = buildList {
            if (fake.showImagePart) add(PartKind.MOSAIC)
            if (fake.showVcard) add(PartKind.VCARD)
            if (fake.showCodeToken) add(PartKind.CODE)
            if (fake.showAudioPart) add(PartKind.AUDIO)
        }
        if (kinds.isEmpty()) {
            parts.setVisible(false)
            caption.setVisible(false)
            return
        }
        parts.setVisible(true)
        caption.setVisible(fake.showImagePart || fake.showAudioPart)
        caption.text = when {
            fake.showImagePart && fake.imageCount > 1 -> "MMS · ${fake.imageCount} photos"
            fake.showImagePart -> "MMS · 1 photo"
            fake.showAudioPart -> "MMS · vocal"
            else -> ""
        }
        parts.layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
        parts.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = kinds.size

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val view = when (kinds[viewType]) {
                    PartKind.MOSAIC -> buildPhotoMosaic(parent, fake.imageCount)
                    PartKind.VCARD -> inflater.inflate(R.layout.mms_vcard_list_item, parent, false)
                    PartKind.CODE -> codePlaceholder(parent)
                    PartKind.AUDIO -> inflater.inflate(R.layout.thread_session_audio_preview, parent, false).also { audio ->
                        val contentW = SessionThreadScreenshotLayout.columnContentWidthPx(context.resources)
                        audio.layoutParams = RecyclerView.LayoutParams(
                            contentW,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                        audio.minimumWidth = contentW
                        ThreadSessionAudioPreview.bindSessionPlaceholders(audio, "0:42", fake.id)
                        audio.findViewById<ThreadSessionWaveformView>(R.id.waveform)?.let { wave ->
                            val specW = View.MeasureSpec.makeMeasureSpec(contentW, View.MeasureSpec.EXACTLY)
                            val specH = View.MeasureSpec.makeMeasureSpec(
                                (24 * context.resources.displayMetrics.density).toInt(),
                                View.MeasureSpec.EXACTLY,
                            )
                            wave.measure(specW, specH)
                            wave.layout(0, 0, wave.measuredWidth, wave.measuredHeight)
                        }
                    }
                }
                if (view.layoutParams == null) {
                    view.layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                }
                return object : RecyclerView.ViewHolder(view) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        }
    }

    private enum class PartKind { MOSAIC, VCARD, CODE, AUDIO }

    private fun buildPhotoMosaic(parent: ViewGroup, count: Int): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
        repeat(count.coerceAtMost(6)) { i ->
            val cell = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply {
                    marginEnd = if (i < count - 1) 4 else 0
                }
                setBackgroundColor(0xFFE0DDD6.toInt())
            }
            row.addView(cell)
        }
        return row
    }

    private fun codePlaceholder(parent: ViewGroup): View {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setPadding(12, 8, 12, 8)
            setBackgroundResource(R.drawable.thread_session_audio_card)
            addView(
                TextView(context).apply {
                    text = "5931"
                    typeface = android.graphics.Typeface.MONOSPACE
                    textSize = 14f
                },
            )
        }
    }
}

object SessionThreadScreenshotLayout {
    fun columnContentWidthPx(resources: android.content.res.Resources, screenWidthPx: Int = 1080): Int {
        val density = resources.displayMetrics.density
        return (screenWidthPx - (60f + 16f + 12f + 28f) * density).toInt().coerceAtLeast(200)
    }
}