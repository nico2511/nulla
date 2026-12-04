/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.view.LayoutInflater
import dev.octoshrimpy.quik.common.widget.BubbleImageView
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.feature.compose.MessageBodyLinkBinder
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.model.ondevice.ThreadCard

class SessionThreadScreenshotAdapter(
    private val context: Context,
    dateFormatter: DateFormatter,
    messages: List<SessionFakeMessage>,
    nowMillis: Long = System.currentTimeMillis(),
    toolbarSubtitleOverride: String? = null,
    private val peerDisplayName: String = "Camille Roux",
    threadAccent: Int = context.getColor(R.color.tools_theme),
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val threadAccentColor = threadAccent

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
        val itemView = inflater.inflate(layout, parent, false)
        SessionRowListLayout.attachRecyclerContentWidth(itemView, parent)
        return object : RecyclerView.ViewHolder(itemView) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        SessionRowListLayout.applyMessageRowWidth(holder.itemView)
        when (val row = sessionRows[position]) {
            is ThreadSessionEngine.Row.SessionHeader -> rowBinder.bindHeader(holder.itemView, row, threadAccentColor)
            is ThreadSessionEngine.Row.Silence -> rowBinder.bindSilence(holder.itemView, row)
            is ThreadSessionEngine.Row.SansReponse -> rowBinder.bindSansReponse(holder.itemView, row, threadAccentColor)
            is ThreadSessionEngine.Row.Message -> bindMessage(holder, row, position)
        }
    }

    private fun bindMessage(holder: RecyclerView.ViewHolder, row: ThreadSessionEngine.Row.Message, position: Int) {
        val fake = bodies[row.slice.id] ?: return
        val itemView = holder.itemView
        SessionRowListLayout.applyMessageRowWidth(itemView)
        purgeStrayContentColumnChildren(itemView)
        val isOutgoing = row.slice.isMe
        val attachmentOnlyOutgoing =
            isOutgoing && fake.text.isBlank() && fake.showImagePart && fake.imageCount > 0
        SessionMessageRowBinder.bindChromeShell(
            itemView,
            row.chrome,
            isOutgoing,
            outgoingPaper = !attachmentOnlyOutgoing,
            incomingGroupRuleColor =
                if (!isOutgoing) ThreadSessionAccent.groupRule(threadAccentColor, false) else null,
        )
        val authorLabel = if (isOutgoing) {
            context.getString(R.string.thread_author_you)
        } else {
            peerDisplayName
        }
        SessionMessageRowBinder.bindAuthorLabel(
            itemView,
            authorLabel,
            row.chrome.showAuthorLabel && !attachmentOnlyOutgoing,
        )
        SessionMessageRowBinder.bindAttachmentOnlyOutgoing(itemView, attachmentOnlyOutgoing)
        val body = itemView.findViewById<TextView>(R.id.sessionRowBody)
        SessionMessageRowBinder.styleBody(body, isOutgoing)
        if (fake.inlineCode != null) {
            ThreadSessionMessageStyle.applyInlineCodeToken(body, fake.text, fake.inlineCode)
        } else {
            MessageBodyLinkBinder.bind(body, fake.id, fake.text, threadAccentColor, null)
        }
        body.setVisible(fake.text.isNotBlank() || fake.inlineCode != null)

        SessionMessageRowBinder.bindQuote(itemView, fake.quoteExcerpt != null, fake.quoteExcerpt, isOutgoing)

        val attachmentsVisible = fake.showVcard || fake.showAudioPart || fake.showImagePart || fake.threadCard != null
        SessionMessageRowBinder.bindAttachmentsVisible(itemView, attachmentsVisible)
        itemView.findViewById<View>(R.id.sessionParts).setVisible(false)
        itemView.findViewById<View>(R.id.sessionMosaicHost).setVisible(false)
        itemView.findViewById<View>(R.id.sessionVcardHost).setVisible(false)

        if (fake.showImagePart && fake.imageCount > 1) {
            val mosaic = itemView.findViewById<View>(R.id.sessionMosaicHost)
            mosaic.setVisible(true)
            val caption = if (fake.imageCount >= 6) "6 photos · reçues en 38 s" else null
            SessionMosaicPreview.bind(mosaic, MOSAIC_IDS.take(fake.imageCount.coerceAtMost(6)), caption)
        } else if (fake.showImagePart && fake.imageCount == 1) {
            val parts = itemView.findViewById<RecyclerView>(R.id.sessionParts)
            parts.setVisible(true)
            parts.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            val partRow = inflater.inflate(R.layout.mms_image_preview_rams, parts, false)
            val thumbBmp = Bitmap.createBitmap(520, 360, Bitmap.Config.ARGB_8888)
            thumbBmp.eraseColor(Color.rgb(36, 110, 188))
            partRow.findViewById<BubbleImageView>(R.id.thumbnail).setImageBitmap(thumbBmp)
            parts.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount() = 1
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
                    object : RecyclerView.ViewHolder(partRow) {}
                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
            }
        }
        if (fake.showVcard) {
            val host = itemView.findViewById<View>(R.id.sessionVcardHost)
            host.setVisible(true)
            SessionVcardCompact.bind(host)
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
        val nextMessage = sessionRows.getOrNull(position + 1) as? ThreadSessionEngine.Row.Message
        val sameAuthorNext = nextMessage != null && nextMessage.slice.isMe == row.slice.isMe
        val padBottom = if (sameAuthorNext) {
            context.resources.getDimensionPixelSize(R.dimen.thread_session_row_gap_in_group)
        } else {
            context.resources.getDimensionPixelSize(R.dimen.thread_session_row_gap_between_authors)
        }
        itemView.setPadding(itemView.paddingLeft, itemView.paddingTop, itemView.paddingRight, padBottom)
    }

    private fun purgeStrayContentColumnChildren(itemView: View) {
        val col = itemView.findViewById<android.widget.LinearLayout>(R.id.sessionContentColumn) ?: return
        val keep = setOf(
            R.id.sessionIncomingGroupRule,
            R.id.sessionAuthorLabel,
            R.id.sessionQuote,
            R.id.sessionRowBody,
        )
        for (i in col.childCount - 1 downTo 0) {
            val child = col.getChildAt(i)
            if (child.id !in keep) col.removeViewAt(i)
        }
    }

    private fun bindDetected(itemView: View, card: ThreadCard?) {
        val host = itemView.findViewById<View>(R.id.sessionDetectedCardHost) ?: return
        if (card == null) {
            host.setVisible(false)
            return
        }
        host.setVisible(true)
        SessionDetectedCompact.bind(host, card, threadAccentColor)
    }
}