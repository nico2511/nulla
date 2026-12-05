/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.feature.compose

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.Spannable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.core.net.toUri
import com.jakewharton.rxbinding2.view.clicks
import com.moez.QKSMS.common.QkMediaPlayer
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.base.QkRealmAdapter
import dev.octoshrimpy.quik.common.base.QkViewHolder
import dev.octoshrimpy.quik.common.util.AccentStartRuleDrawable
import dev.octoshrimpy.quik.common.util.BubbleTone
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.isSameDay
import dev.octoshrimpy.quik.common.util.TextViewStyler
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setPadding
import dev.octoshrimpy.quik.common.util.extensions.setTint
import dev.octoshrimpy.quik.common.util.extensions.setVisible
import dev.octoshrimpy.quik.common.util.extensions.withAlpha
import dev.octoshrimpy.quik.compat.SubscriptionManagerCompat
import dev.octoshrimpy.quik.extensions.isImage
import dev.octoshrimpy.quik.extensions.isSmil
import dev.octoshrimpy.quik.extensions.isText
import dev.octoshrimpy.quik.extensions.isVideo
import dev.octoshrimpy.quik.extensions.joinTo
import dev.octoshrimpy.quik.extensions.millisecondsToMinutes
import dev.octoshrimpy.quik.extensions.truncateWithEllipses
import dev.octoshrimpy.quik.feature.compose.BubbleUtils.canGroup
import dev.octoshrimpy.quik.feature.compose.BubbleUtils.getBubble
import dev.octoshrimpy.quik.feature.compose.ondevice.MemoryStripLastDiagnostic
import dev.octoshrimpy.quik.feature.compose.part.PartsAdapter
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionAccent
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionEngine
import dev.octoshrimpy.quik.feature.compose.sessions.SessionDetectedCompact
import dev.octoshrimpy.quik.feature.compose.sessions.SessionMessageRowBinder
import dev.octoshrimpy.quik.feature.compose.sessions.SessionRowListLayout
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionMessageStyle
import dev.octoshrimpy.quik.feature.compose.sessions.ThreadSessionRowBinder
import dev.octoshrimpy.quik.databinding.ThreadListSansReponseBinding
import dev.octoshrimpy.quik.databinding.ThreadListSessionHeaderBinding
import dev.octoshrimpy.quik.databinding.ThreadListSessionSilenceBinding
import dev.octoshrimpy.quik.feature.extensions.isEmojiOnly
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.Recipient
import dev.octoshrimpy.quik.model.ondevice.ThreadCard
import dev.octoshrimpy.quik.databinding.MessageListItemInBinding
import dev.octoshrimpy.quik.databinding.MessageListItemOutBinding
import dev.octoshrimpy.quik.util.PhoneNumberUtils
import dev.octoshrimpy.quik.util.Preferences
import io.reactivex.disposables.Disposable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject
import io.realm.RealmChangeListener
import io.realm.RealmResults
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import timber.log.Timber
import kotlin.math.min
import javax.inject.Provider

class MessagesAdapter @Inject constructor(
    subscriptionManager: SubscriptionManagerCompat,
    private val context: Context,
    private val colors: Colors,
    private val dateFormatter: DateFormatter,
    private val partsAdapterProvider: Provider<PartsAdapter>,
    private val phoneNumberUtils: PhoneNumberUtils,
    private val prefs: Preferences,
    private val textViewStyler: TextViewStyler,
    private val threadDetectedCardBinder: ThreadDetectedCardBinder,
) : QkRealmAdapter<Message, QkViewHolder>() {
    class AudioState(
        var partId: Long = -1,
        var state: QkMediaPlayer.PlayingState = QkMediaPlayer.PlayingState.Stopped,
        var seekBarUpdater: Disposable? = null,
        var viewHolder: QkViewHolder? = null
    )

    companion object {
        private const val VIEW_TYPE_MESSAGE_IN = 0
        private const val VIEW_TYPE_MESSAGE_OUT = 1
        private const val VIEW_TYPE_SESSION_HEADER = 2
        private const val VIEW_TYPE_SESSION_SILENCE = 3
        private const val VIEW_TYPE_SANS_REPONSE = 4
        private const val VIEW_TYPE_SESSION_MESSAGE_IN = 5
        private const val VIEW_TYPE_SESSION_MESSAGE_OUT = 6

        internal const val MAX_MESSAGE_DISPLAY_LENGTH = 5000
    }

    // click events passed back to compose view model
    val partClicks: Subject<Long> = PublishSubject.create()
    val messageLinkClicks: Subject<Uri> = PublishSubject.create()
    val cancelSendingClicks: Subject<Long> = PublishSubject.create()
    val sendNowClicks: Subject<Long> = PublishSubject.create()
    val resendClicks: Subject<Long> = PublishSubject.create()
    val partContextMenuRegistrar: Subject<View> = PublishSubject.create()
    val reactionClicks: Subject<Long> = PublishSubject.create()

    var data: Pair<Conversation, RealmResults<Message>>? = null
        set(value) {
            if (field === value) return

            field = value
            contactCache.clear()

            detachSessionListener()
            updateData(value?.second)
            attachSessionListener(value?.second)
            rebuildSessionRows()
        }

    var sessionToolbarSubtitle: String? = null
        private set

    private val threadSessionRowBinder = ThreadSessionRowBinder(context, dateFormatter)
    private var sessionRows: List<ThreadSessionEngine.Row> = emptyList()
    private var messageById: Map<Long, Message> = emptyMap()
    private var attachedRealm: RealmResults<Message>? = null

    private val sessionRealmListener = RealmChangeListener<RealmResults<Message>> {
        rebuildSessionRows()
        notifyDataSetChanged()
    }

    var threadDetections: Map<Long, ThreadCard> = emptyMap()
        set(value) {
            if (field == value) return
            field = value
            notifyDataSetChanged()
        }

    /**
     * Safely return the conversation, if available
     */
    private val conversation: Conversation?
        get() = data?.first?.takeIf { it.isValid }

    private val contactCache = ContactCache()
    private val expanded = HashMap<Long, Boolean>()
    private val subs = subscriptionManager.activeSubscriptionInfoList

    var theme: Colors.Theme = colors.theme()

    private val audioState = AudioState()

    private fun attachSessionListener(results: RealmResults<Message>?) {
        if (!ThreadChrome.SESSIONS_LAYOUT) return
        attachedRealm = results
        results?.addChangeListener(sessionRealmListener)
    }

    private fun detachSessionListener() {
        attachedRealm?.removeChangeListener(sessionRealmListener)
        attachedRealm = null
    }

    private fun rebuildSessionRows() {
        if (!ThreadChrome.SESSIONS_LAYOUT) {
            sessionRows = emptyList()
            sessionToolbarSubtitle = null
            messageById = emptyMap()
            return
        }
        val results = data?.second?.takeIf { it.isLoaded && it.isValid } ?: run {
            sessionRows = emptyList()
            sessionToolbarSubtitle = null
            return
        }
        val slices = ArrayList<ThreadSessionEngine.MessageSlice>(results.size)
        val byId = HashMap<Long, Message>(results.size)
        for (i in 0 until results.size) {
            val message = results[i] ?: continue
            if (!message.isValid) continue
            slices += ThreadSessionEngine.MessageSlice(message.id, message.date, message.isMe())
            byId[message.id] = message
        }
        messageById = byId
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        sessionRows = ThreadSessionEngine.buildRows(
            messages = slices,
            nowMillis = System.currentTimeMillis(),
            todayStartMillis = todayStart,
            formatTime = dateFormatter::getThreadColumnTime,
            formatSessionDayTitle = { _, isToday ->
                if (isToday) context.getString(R.string.thread_day_today) else ""
            },
            silenceLabel = threadSessionRowBinder::silenceLabel,
        )
        val summary = ThreadSessionEngine.summarize(slices, System.currentTimeMillis())
        sessionToolbarSubtitle = if (summary.sessionCount > 0) {
            threadSessionRowBinder.toolbarSessionsSubtitle(summary)
        } else {
            null
        }
    }

  private fun sessionRowAt(position: Int): ThreadSessionEngine.Row? =
        sessionRows.getOrNull(position)

    private fun messageRowAt(position: Int): ThreadSessionEngine.Row.Message? =
        sessionRowAt(position) as? ThreadSessionEngine.Row.Message

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QkViewHolder {
        // Use the parent's context to inflate the layout, otherwise link clicks will crash the app
        val inflater = LayoutInflater.from(parent.context)

        when (viewType) {
            VIEW_TYPE_SESSION_HEADER -> {
                val binding = ThreadListSessionHeaderBinding.inflate(inflater, parent, false)
                return QkViewHolder(binding.root)
            }
            VIEW_TYPE_SESSION_SILENCE -> {
                val binding = ThreadListSessionSilenceBinding.inflate(inflater, parent, false)
                return QkViewHolder(binding.root)
            }
            VIEW_TYPE_SANS_REPONSE -> {
                val binding = ThreadListSansReponseBinding.inflate(inflater, parent, false)
                return QkViewHolder(binding.root)
            }
            VIEW_TYPE_SESSION_MESSAGE_IN, VIEW_TYPE_SESSION_MESSAGE_OUT -> {
                val view = inflater.inflate(R.layout.thread_session_message_row, parent, false)
                SessionRowListLayout.attachRecyclerContentWidth(view, parent)
                val parts = view.findViewById<RecyclerView>(R.id.sessionParts)
                partContextMenuRegistrar.onNext(parts)
                return QkViewHolder(view).apply {
                    view.setOnClickListener {
                        getItem(adapterPosition)?.let {
                            when (toggleSelection(it.id, false)) {
                                true -> view.isActivated = isSelected(it.id)
                                false -> {
                                    expanded[it.id] =
                                        view.findViewById<View>(R.id.status).visibility != View.VISIBLE
                                    notifyItemChanged(adapterPosition)
                                }
                            }
                        }
                    }
                    view.setOnLongClickListener {
                        getItem(adapterPosition)?.let {
                            toggleSelection(it.id)
                            view.isActivated = isSelected(it.id)
                        }
                        true
                    }
                }
            }
        }

        val view: View
        val body: TextView
        val parts: View
        val status: View

        if (viewType == VIEW_TYPE_MESSAGE_OUT) {
            val binding = MessageListItemOutBinding.inflate(inflater, parent, false)
            view = binding.root
            body = binding.body
            parts = binding.parts
            status = binding.status
            val accent = colors.accentColor()
            binding.cancelIcon.setTint(accent)
            binding.cancel.setTint(accent)
            binding.sendNowIcon.setTint(accent)
            binding.resendIcon.setTint(accent)
        } else {
            val binding = MessageListItemInBinding.inflate(inflater, parent, false)
            view = binding.root
            body = binding.body
            parts = binding.parts
            status = binding.status
        }

        body.hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE

        // register recycler view with compose activity for context menus
        partContextMenuRegistrar.onNext(parts)

        return QkViewHolder(view).apply {
            view.setOnClickListener {
                getItem(adapterPosition)?.let {
                    when (toggleSelection(it.id, false)) {
                        true -> view.isActivated = isSelected(it.id)
                        false -> {
                            expanded[it.id] = status.visibility != View.VISIBLE
                            notifyItemChanged(adapterPosition)
                        }
                    }
                }
            }
            view.setOnLongClickListener {
                getItem(adapterPosition)?.let {
                    toggleSelection(it.id)
                    view.isActivated = isSelected(it.id)
                }
                true
            }
        }
    }

    override fun onBindViewHolder(holder: QkViewHolder, position: Int) {
        if (ThreadChrome.SESSIONS_LAYOUT) {
            when (val row = sessionRowAt(position)) {
                is ThreadSessionEngine.Row.SessionHeader -> {
                    threadSessionRowBinder.bindHeader(
                        holder.itemView,
                        row,
                        colors.threadRamsAccent(sessionThreadId()),
                    )
                    return
                }
                is ThreadSessionEngine.Row.Silence -> {
                    threadSessionRowBinder.bindSilence(holder.itemView, row)
                    return
                }
                is ThreadSessionEngine.Row.SansReponse -> {
                    threadSessionRowBinder.bindSansReponse(
                        holder.itemView,
                        row,
                        colors.threadRamsAccent(sessionThreadId()),
                    )
                    return
                }
                is ThreadSessionEngine.Row.Message -> Unit
                null -> return
            }
        }
        runCatching { bindViewHolderAt(holder, position) }.onFailure { error ->
            val message = getItem(position)
            Timber.w(
                error,
                "Message row bind failed pos=%s messageId=%s",
                position,
                message?.id,
            )
            if (message != null) {
                MemoryStripLastDiagnostic.recordThreadMessageBindFailure(
                    threadId = message.threadId,
                    messageId = message.id,
                    adapterPosition = position,
                    error = error,
                )
            }
        }
    }

    private fun bindViewHolderAt(holder: QkViewHolder, position: Int) {
        val message = getItem(position) ?: return
        val previous = adjacentMessage(position, -1)
        val next = adjacentMessage(position, 1)
        val sessionChrome = messageRowAt(position)?.chrome

        if (ThreadChrome.SESSIONS_LAYOUT && sessionChrome != null &&
            holder.itemView.findViewById<View>(R.id.sessionRowRoot) != null
        ) {
            bindSessionMessageRow(holder, position, message, previous, next, sessionChrome)
            return
        }

        // Update the selected state
        val rowSelected = isSelected(message.id) || highlight == message.id
        holder.itemView.isActivated = rowSelected
        val accent = colors.accentForThread(message.threadId)
        val bubbleCustom = colors.bubbleUsesThreadAccent(message.threadId)
        val night = colors.accentNight()
        val ruleWidth = 3.dpToPx(context)
        holder.itemView.foreground = if (rowSelected) {
            AccentStartRuleDrawable(accent, ruleWidth)
        } else {
            null
        }

        // Get views based on message type
        val isOutgoing = message.isMe()
        val customOutgoingFill =
            if (bubbleCustom && isOutgoing) BubbleTone.outgoingFill(accent, night) else null
        val customOutgoingInk =
            customOutgoingFill?.let { BubbleTone.bodyTextForOutgoingFill(it) }
        val timestamp: TextView
        val simIndex: TextView
        val sim: ImageView
        val body: TextView
        val bubble: View
        val quote: View
        val quoteName: TextView
        val quoteExcerpt: TextView
        val parts: androidx.recyclerview.widget.RecyclerView
        val reactions: View
        val reactionText: TextView
        val status: TextView
        val meters: List<ImageView>
        var identity: View? = null
        val speaker = if (isOutgoing) 0 else accent

        if (isOutgoing) {
            val binding = MessageListItemOutBinding.bind(holder.itemView)
            timestamp = binding.timestamp
            simIndex = binding.simIndex
            sim = binding.sim
            body = binding.body
            bubble = binding.bubble
            quote = binding.quote
            quoteName = binding.quoteName
            quoteExcerpt = binding.quoteExcerpt
            parts = binding.parts
            reactions = binding.reactions
            reactionText = binding.reactionText
            status = binding.status
            meters = listOf(binding.meter1, binding.meter2, binding.meter3)

            // bind the cancelFrame (cancel button) and send now button
            val isCancellable = message.isSending() && message.date > System.currentTimeMillis()

            if (isCancellable) {
                binding.cancelFrame.visibility = View.VISIBLE
                binding.sendNowIcon.visibility = View.VISIBLE

                binding.cancelFrame.setOnClickListener { cancelSendingClicks.onNext(message.id) }
                binding.sendNowIcon.setOnClickListener { sendNowClicks.onNext(message.id) }

                binding.cancel.progress = 2

                val delay = when (prefs.sendDelay.get()) {
                    Preferences.SEND_DELAY_SHORT -> 3000
                    Preferences.SEND_DELAY_MEDIUM -> 5000
                    Preferences.SEND_DELAY_LONG -> 10000
                    else -> 0
                }
                val progress =
                    (1 - (message.date - System.currentTimeMillis()) / delay.toFloat()) * 100

                ObjectAnimator.ofInt(binding.cancel, "progress", progress.toInt(), 100)
                    .setDuration(message.date - System.currentTimeMillis())
                    .start()
            } else {
                binding.cancelFrame.visibility = View.GONE
                binding.sendNowIcon.visibility = View.GONE

                binding.cancelFrame.setOnClickListener(null)
                binding.sendNowIcon.setOnClickListener(null)
            }

            // bind the resend icon view
            if (message.isFailedMessage()) {
                binding.resendIcon.visibility = View.VISIBLE
                binding.resendIcon.clicks().subscribe {
                    resendClicks.onNext(message.id)
                    binding.resendIcon.visibility = View.GONE
                }
            } else {
                binding.resendIcon.visibility = View.GONE
            }

            binding.cancelIcon.setTint(accent)
            binding.sendNowIcon.setTint(accent)
            binding.resendIcon.setTint(accent)
            body.apply {
                highlightColor = accent.withAlpha(0x33)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    textSelectHandle?.setTint(accent)
                    textSelectHandleLeft?.setTint(accent)
                    textSelectHandleRight?.setTint(accent)
                }
            }
        } else {
            val binding = MessageListItemInBinding.bind(holder.itemView)
            timestamp = binding.timestamp
            simIndex = binding.simIndex
            sim = binding.sim
            body = binding.body
            bubble = binding.bubble
            quote = binding.quote
            quoteName = binding.quoteName
            quoteExcerpt = binding.quoteExcerpt
            parts = binding.parts
            reactions = binding.reactions
            reactionText = binding.reactionText
            status = binding.status
            meters = listOf(binding.meter1, binding.meter2, binding.meter3)

            // Bind the avatar and bubble colour
            when {
                ThreadChrome.SESSIONS_LAYOUT -> binding.avatar.setVisible(false)
                ThreadChrome.RAMS_EV_GRID -> binding.avatar.visibility = View.GONE
                else -> binding.avatar.apply {
                    setRecipient(contactCache[message.address])
                    setVisible(!canGroup(message, next), View.INVISIBLE)
                }
            }
            identity = if (ThreadChrome.RAMS_EV_GRID || ThreadChrome.SESSIONS_LAYOUT) null else binding.identity
            binding.identity.setVisible(!ThreadChrome.RAMS_EV_GRID && !ThreadChrome.SESSIONS_LAYOUT)
            if (!ThreadChrome.RAMS_EV_GRID) {
                binding.identity.setBackgroundTint(accent)
            }

            body.apply {
                highlightColor = accent.withAlpha(0x33)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    textSelectHandle?.setTint(accent)
                    textSelectHandleLeft?.setTint(accent)
                    textSelectHandleRight?.setTint(accent)
                }
            }
        }

        val subject = message.getCleansedSubject()
        val rawBody = message.getText(false)
        val quoted = QuoteText.parse(rawBody)

        var isMsgTextTruncated = false

        // A quote's first line is chrome. The bubble shows that line as a block
        // and only the reply goes through the normal body path.
        val displayText = (if (quoted != null) quoted.reply else subject.joinTo(rawBody, "\n")).let {
            isMsgTextTruncated = (it.length > MAX_MESSAGE_DISPLAY_LENGTH)

            // make subject sub-string bold, if subject is not blank
            if (quoted == null && subject.isNotBlank()) {
                val truncated = it.truncateWithEllipses(MAX_MESSAGE_DISPLAY_LENGTH)
                SpannableString(truncated).apply {
                    val subjectEnd = min(subject.length, length)
                    if (subjectEnd > 0) {
                        setSpan(
                            StyleSpan(Typeface.BOLD),
                            0,
                            subjectEnd,
                            Spannable.SPAN_INCLUSIVE_EXCLUSIVE,
                        )
                    }
                }
            } else {
                it.truncateWithEllipses(MAX_MESSAGE_DISPLAY_LENGTH)
            }
        }

        // Bind the message status
        bindStatus(status, meters, isMsgTextTruncated, message, next, speaker, sessionChrome != null)

        // Bind the timestamp
        val subscription = subs.find { it.subscriptionId == message.subId }

        val showTimestamp = if (ThreadChrome.SESSIONS_LAYOUT && sessionChrome != null) {
            true
        } else if (ThreadChrome.RAMS_EV_GRID) {
            true
        } else {
            ((message.date - (previous?.date ?: 0))
                .millisecondsToMinutes() >= BubbleUtils.TIMESTAMP_THRESHOLD) ||
                (message.subId != previous?.subId) && (subscription != null)
        }

        timestamp.apply {
            text = when {
                ThreadChrome.SESSIONS_LAYOUT && sessionChrome != null -> sessionChrome.marginLabel
                ThreadChrome.RAMS_EV_GRID -> dateFormatter.getThreadColumnTime(message.date)
                else -> dateFormatter.getMessageTimestamp(message.date)
                    .uppercase(context.resources.configuration.locales[0])
            }
            setVisible(showTimestamp)
            applyDateBand(this)
        }

        if (ThreadChrome.SESSIONS_LAYOUT && sessionChrome != null) {
            if (isOutgoing) {
                val outBinding = MessageListItemOutBinding.bind(holder.itemView)
                ThreadSessionMessageStyle.applyOutgoing(outBinding, sessionChrome)
            } else {
                val inBinding = MessageListItemInBinding.bind(holder.itemView)
                ThreadSessionMessageStyle.applyIncoming(inBinding, sessionChrome, accent)
            }
        } else if (ThreadChrome.RAMS_EV_GRID) {
            val previousDate = previous?.date
            val showDay = previousDate == null ||
                Calendar.getInstance().apply { timeInMillis = message.date }
                    .isSameDay(Calendar.getInstance().apply { timeInMillis = previousDate }).not()
            if (isOutgoing) {
                val band = MessageListItemOutBinding.bind(holder.itemView)
                band.dayBand.setVisible(showDay)
                if (showDay) {
                    band.dayStamp.text = dateFormatter.getThreadDayLabel(message.date)
                }
            } else {
                val band = MessageListItemInBinding.bind(holder.itemView)
                band.dayBand.setVisible(showDay)
                if (showDay) {
                    band.dayStamp.text = dateFormatter.getThreadDayLabel(message.date)
                }
            }
        }

        simIndex.text = subscription?.simSlotIndex?.plus(1)?.toString()

        ((message.subId != previous?.subId) && (subscription != null) && (subs.size > 1)).also {
            sim.setVisible(it)
            simIndex.setVisible(it)
        }

        // Bind the grouping
        val rowGap = if (ThreadChrome.RAMS_EV_GRID) 8 else 16
        holder.itemView.setPadding(
            bottom = if (canGroup(message, next)) 0 else rowGap.dpToPx(context),
        )

        // Bind the body text
        // A quote needs the normal bubble so the rail and excerpt stay inside it.
        val emojiOnly = quoted == null && displayText.isEmojiOnly()
        textViewStyler.setTextSize(
            body,
            when (emojiOnly) {
                true -> TextViewStyler.SIZE_EMOJI
                false -> TextViewStyler.SIZE_PRIMARY
            }
        )

        val spanString = SpannableStringBuilder(displayText)

        val askBeforeOpen = prefs.messageLinkHandling.get() == Preferences.MESSAGE_LINK_HANDLING_ASK
        if (ThreadChrome.SESSIONS_LAYOUT) {
            body.autoLinkMask = 0
            MessageBodyLinkBinder.bind(
                body,
                message.id,
                spanString,
                accent,
                if (askBeforeOpen) ({ uri -> messageLinkClicks.onNext(uri) }) else null,
            )
        } else when (prefs.messageLinkHandling.get()) {
            Preferences.MESSAGE_LINK_HANDLING_BLOCK -> body.autoLinkMask = 0
            Preferences.MESSAGE_LINK_HANDLING_ASK -> {
                body.apply {
                    isClickable = false
                    linksClickable = false
                    movementMethod = LinkMovementMethod.getInstance()
                }
                runCatching { Linkify.addLinks(spanString, body.autoLinkMask) }
                    .onFailure { Timber.w(it, "Linkify failed messageId=%s", message.id) }

                runCatching {
                    spanString.apply {
                        for (span in getSpans(0, length, URLSpan::class.java)) {
                            val start = getSpanStart(span)
                            val end = getSpanEnd(span)
                            if (start < 0 || end > length || start >= end) continue
                            setSpan(
                                object : ClickableSpan() {
                                    override fun onClick(widget: View) {
                                        messageLinkClicks.onNext(span.url.toUri())
                                    }
                                },
                                start,
                                end,
                                getSpanFlags(span),
                            )
                            removeSpan(span)
                        }
                    }
                }.onFailure { Timber.w(it, "Link span rewrite failed messageId=%s", message.id) }
            }
            else -> body.movementMethod = LinkMovementMethod.getInstance()
        }

        body.apply {
            if (!ThreadChrome.SESSIONS_LAYOUT) {
                text = spanString
            }
            setVisible(if (quoted != null) spanString.isNotBlank() else message.isSms() || spanString.isNotBlank())
            minHeight = if (quoted != null) 0 else 36.dpToPx(context)
            if (!emojiOnly) {
                setTextColor(when {
                    ThreadChrome.SESSIONS_LAYOUT && sessionChrome != null && isOutgoing ->
                        ThreadSessionMessageStyle.resolveBodyInk(context)
                    isOutgoing && customOutgoingInk != null ->
                        customOutgoingInk
                    isOutgoing ->
                        context.resolveThemeColor(R.attr.nullaBubbleOutgoingText)
                    else -> context.resolveThemeColor(android.R.attr.textColorPrimary)
                })
            }
        }

        if (quoted != null) {
            quote.setVisible(true)
            quoteName.text = quoted.name
            quoteExcerpt.text = quoted.excerpt
            if (isOutgoing) {
                val ink = customOutgoingInk
                    ?: context.resolveThemeColor(R.attr.nullaBubbleOutgoingText)
                quoteName.setTextColor(ink)
                quoteExcerpt.setTextColor(ink.withAlpha(0xB3))
            } else {
                quoteName.setTextColor(context.resolveThemeColor(android.R.attr.textColorPrimary))
                quoteExcerpt.setTextColor(context.getColorCompat(R.color.quoteExcerpt))
            }
        } else {
            quote.setVisible(false)
        }

        if (!(ThreadChrome.SESSIONS_LAYOUT && sessionChrome != null && quoted == null && !emojiOnly)) bubble.apply {
            setVisible(body.visibility == View.VISIBLE || quoted != null)
            setBackgroundResource(
                getBubble(
                    emojiOnly = emojiOnly,
                    canGroupWithPrevious = canGroup(message, previous) ||
                            message.parts.any { !it.isSmil() && !it.isText() },
                    canGroupWithNext = canGroup(message, next),
                    isMe = message.isMe()
                )
            )
            if (!emojiOnly) {
                when {
                    isOutgoing && customOutgoingFill != null ->
                        setBackgroundTint(customOutgoingFill)
                    isOutgoing ->
                        setBackgroundTint(context.resolveThemeColor(R.attr.nullaBubbleOutgoingFill))
                    bubbleCustom ->
                        setBackgroundTint(BubbleTone.incomingFill(night))
                }
            }
        }

        identity?.setVisible(!emojiOnly && !isOutgoing)

        showEmojiReactions(reactions, reactionText, message)

        if (ThreadChrome.RAMS_EV_GRID) {
            val mmsCaption = if (isOutgoing) {
                MessageListItemOutBinding.bind(holder.itemView).mmsCaption
            } else {
                MessageListItemInBinding.bind(holder.itemView).mmsCaption
            }
            val mmsAccent = if (isOutgoing) null else MessageListItemInBinding.bind(holder.itemView).mmsAccentRail
            bindRamsMmsChrome(message, accent, mmsCaption, mmsAccent)
            val detectedBinding = if (isOutgoing) {
                MessageListItemOutBinding.bind(holder.itemView).detectedCard
            } else {
                MessageListItemInBinding.bind(holder.itemView).detectedCard
            }
            runCatching {
                threadDetectedCardBinder.bind(detectedBinding, threadDetections[message.id])
            }.onFailure { error ->
                Timber.w(error, "Detected card bind failed messageId=%s", message.id)
            }
        }

        partsAdapterProvider.get().let { adapter ->
            runCatching {
                parts.adapter = adapter.apply {
                    this.theme = colors.themeForThread(message.threadId)
                    setData(message, previous, next, holder, audioState)
                    contextMenuValue = message.id
                    clicks.subscribe(partClicks)
                }
            }.onFailure { error ->
                Timber.w(error, "Parts list bind failed messageId=%s", message.id)
                parts.adapter = null
            }
        }
    }

    private fun bindRamsMmsChrome(
        message: Message,
        accent: Int,
        mmsCaption: TextView,
        mmsAccentRail: View?,
    ) {
        val imageCount = message.parts.count { part ->
            !part.isSmil() && !part.isText() && (part.isImage() || part.isVideo())
        }
        val show = imageCount > 0
        mmsCaption.setVisible(show)
        mmsAccentRail?.setVisible(show && !message.isMe())
        if (show && mmsAccentRail != null) {
            mmsAccentRail.setBackgroundTint(accent)
        }
        if (show) {
            mmsCaption.text = when (imageCount) {
                1 -> context.getString(R.string.message_mms_caption_one)
                else -> context.getString(R.string.message_mms_caption, imageCount)
            }
        }
    }

    private fun showEmojiReactions(reactionsContainer: View, reactionTextView: TextView, message: Message) {
        val reactions = message.emojiReactions
        val hasReactions = reactions.isNotEmpty()

        if (hasReactions) {
            val uniqueEmojis = reactions.map { it.emoji }.distinct()
            val totalCount = reactions.size

            // Show unique emojis followed by total count
            val reactionText = if (totalCount == 1) {
                uniqueEmojis.first()
            } else {
                "${uniqueEmojis.joinToString("")}\u00A0$totalCount"
            }

            reactionTextView.text = reactionText
            reactionTextView.setOnClickListener { reactionClicks.onNext(message.id) }
            reactionsContainer.setVisible(true)
        } else {
            reactionsContainer.setVisible(false)
            reactionTextView.setOnClickListener(null)
        }
    }


    private fun bindStatus(
        statusView: TextView,
        meters: List<ImageView>,
        bodyTextTruncated: Boolean,
        message: Message,
        next: Message?,
        speaker: Int,
        sessionMode: Boolean = false,
    ) {
        if (sessionMode) {
            meters.forEach { it.setVisible(false) }
            val show = message.isSending() || message.isFailedMessage()
            statusView.setVisible(show)
            if (!show) return
        }
        val quiet = context.resolveThemeColor(android.R.attr.textColorTertiary)
        val ramsMeta = context.getColorCompat(R.color.ramsTextMeta)
        val failed = context.resolveThemeColor(R.attr.nullaStatusFailed)
        val delivered = context.resolveThemeColor(R.attr.nullaStatusPositive)
        val groupName = !message.isMe() && (conversation?.recipients?.size ?: 0) > 1
        val ramsStatus = ThreadChrome.RAMS_EV_GRID
        statusView.apply {
            setTextColor(when {
                ramsStatus -> ramsMeta
                message.isFailedMessage() -> failed
                message.isDelivered() && message.isMe() -> delivered
                groupName && speaker != 0 -> speaker
                else -> quiet
            })

            text = when {
                message.isSending() -> context.getString(R.string.message_status_sending)
                message.isDelivered() && ThreadChrome.RAMS_EV_GRID && message.isMe() ->
                    context.getString(
                        R.string.nulla_message_status_read,
                        dateFormatter.getThreadColumnTime(message.dateSent),
                    )
                message.isDelivered() -> context.getString(
                    R.string.message_status_delivered,
                    dateFormatter.getTimestamp(message.dateSent),
                )
                message.isFailedMessage() -> context.getString(R.string.message_status_failed)
                bodyTextTruncated -> context.getString(R.string.message_body_too_long_to_display)
                (!message.isMe() && (conversation?.recipients?.size ?: 0) > 1) ->
                    // incoming group message
                    "${contactCache[message.address]?.getDisplayName()} • ${
                        dateFormatter.getTimestamp(message.date)}"
                else -> dateFormatter.getTimestamp(message.date)
            }

            val age = TimeUnit.MILLISECONDS.toMinutes(
                System.currentTimeMillis() - message.date
            )

            val visible = when {
                expanded[message.id] == true -> true
                message.isSending() -> true
                message.isFailedMessage() -> true
                bodyTextTruncated -> true
                expanded[message.id] == false -> false
                ((conversation?.recipients?.size ?: 0) > 1) &&
                        !message.isMe() && next?.compareSender(message) != true -> true
                (message.isDelivered() &&
                        (next?.isDelivered() != true) &&
                        (age <= BubbleUtils.TIMESTAMP_THRESHOLD)) -> true

                else -> false
            }
            setVisible(visible)
            val marks = when {
                message.isFailedMessage() -> listOf(failed, failed, failed)
                message.isDelivered() -> listOf(quiet, quiet, delivered)
                message.isSending() -> listOf(quiet, quiet.withAlpha(0x66), quiet.withAlpha(0x33))
                else -> listOf(quiet, quiet, quiet)
            }
            if (ramsStatus) {
                meters.forEach { it.setVisible(false) }
            } else {
                meters.forEachIndexed { index, mark ->
                    mark.setTint(marks[index])
                    mark.setVisible(visible)
                }
            }
        }
    }

    override fun getItemCount(): Int {
        if (!ThreadChrome.SESSIONS_LAYOUT) return super.getItemCount()
        if (sessionRows.isEmpty() && data?.second?.isLoaded == true) {
            rebuildSessionRows()
        }
        return sessionRows.size
    }

    override fun getItem(index: Int): Message? {
        if (!ThreadChrome.SESSIONS_LAYOUT) return super.getItem(index)
        val row = messageRowAt(index) ?: return null
        return messageById[row.slice.id]
    }

    override fun getItemId(position: Int): Long {
        if (ThreadChrome.SESSIONS_LAYOUT) {
            return sessionRowAt(position)?.stableId ?: RecyclerView.NO_ID
        }
        return getItem(position)?.id ?: -1
    }

    override fun getItemViewType(position: Int): Int {
        if (ThreadChrome.SESSIONS_LAYOUT) {
            return when (sessionRowAt(position)) {
                is ThreadSessionEngine.Row.SessionHeader -> VIEW_TYPE_SESSION_HEADER
                is ThreadSessionEngine.Row.Silence -> VIEW_TYPE_SESSION_SILENCE
                is ThreadSessionEngine.Row.SansReponse -> VIEW_TYPE_SANS_REPONSE
                is ThreadSessionEngine.Row.Message -> {
                    val message = getItem(position) ?: return -1
                    when (message.isMe()) {
                        true -> VIEW_TYPE_SESSION_MESSAGE_OUT
                        false -> VIEW_TYPE_SESSION_MESSAGE_IN
                    }
                }
                null -> -1
            }
        }
        val message = getItem(position) ?: return -1
        return when (message.isMe()) {
            true -> VIEW_TYPE_MESSAGE_OUT
            false -> VIEW_TYPE_MESSAGE_IN
        }
    }

    private fun adjacentMessage(position: Int, direction: Int): Message? {
        if (!ThreadChrome.SESSIONS_LAYOUT) {
            val nextPos = position + direction
            return if (nextPos in 0 until itemCount) getItem(nextPos) else null
        }
        var p = position + direction
        while (p in 0 until itemCount) {
            messageRowAt(p)?.let { return messageById[it.slice.id] }
            p += direction
        }
        return null
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        detachSessionListener()
        super.onDetachedFromRecyclerView(recyclerView)
    }

    override fun toggleSelectAll() {
        if (!ThreadChrome.SESSIONS_LAYOUT) {
            super.toggleSelectAll()
            return
        }
        val messageIds = sessionRows.filterIsInstance<ThreadSessionEngine.Row.Message>()
            .map { it.slice.id }
        val allSelected = messageIds.isNotEmpty() && messageIds.all { isSelected(it) }
        clearSelection()
        if (!allSelected) {
            messageIds.forEach { toggleSelection(it, force = true) }
        }
        notifyDataSetChanged()
    }

    fun expandMessages(messageIds: List<Long>, expand: Boolean) {
        messageIds.forEach { expanded[it] = expand }
        notifyDataSetChanged()
    }

    fun isSessionHeaderPosition(position: Int): Boolean =
        sessionRows.getOrNull(position) is ThreadSessionEngine.Row.SessionHeader

    fun bindSessionHeaderView(view: View, position: Int) {
        val header = sessionRows.getOrNull(position) as? ThreadSessionEngine.Row.SessionHeader ?: return
        threadSessionRowBinder.bindHeader(view, header, colors.threadRamsAccent(sessionThreadId()))
    }

    private fun sessionThreadId(): Long = conversation?.id ?: 0L

    /** Reconstruit les rangées séances quand le jeu Realm est prêt (fil ouvert). */
    fun refreshSessionLayout() {
        if (!ThreadChrome.SESSIONS_LAYOUT) return
        rebuildSessionRows()
        if (sessionRows.isNotEmpty()) notifyDataSetChanged()
    }

    /** Date rule A is three quiet dots. Date rule B is the label alone, with spacing. */
    private fun applyDateBand(timestamp: TextView) {
        if (ThreadChrome.RAMS_EV_GRID) {
            timestamp.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null)
            timestamp.compoundDrawablePadding = 0
            return
        }
        if (ThreadChrome.DATE_RULE_FINE) {
            val tint = context.resolveThemeColor(android.R.attr.textColorTertiary)
            timestamp.setCompoundDrawablesRelativeWithIntrinsicBounds(
                dateRule(tint),
                null,
                dateRule(tint),
                null
            )
            timestamp.compoundDrawablePadding = 6.dpToPx(context)
            timestamp.setPadding(left = 0, top = 10.dpToPx(context), right = 0, bottom = 6.dpToPx(context))
        } else {
            timestamp.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null)
            timestamp.compoundDrawablePadding = 0
            val side = 16.dpToPx(context)
            timestamp.setPadding(left = side, top = 12.dpToPx(context), right = side, bottom = 8.dpToPx(context))
        }
    }

    private fun dateRule(tint: Int): Drawable? {
        return ContextCompat.getDrawable(context, R.drawable.date_rule_line)?.mutate()?.also {
            it.setTint(tint)
            it.alpha = 140
        }
    }


    private fun bindSessionMessageRow(
        holder: QkViewHolder,
        position: Int,
        message: Message,
        previous: Message?,
        next: Message?,
        sessionChrome: ThreadSessionEngine.MessageChrome,
    ) {
        val itemView = holder.itemView
        SessionRowListLayout.applyMessageRowWidth(itemView)
        val isOutgoing = message.isMe()
        val rowSelected = isSelected(message.id) || highlight == message.id
        itemView.isActivated = rowSelected
        val ramsAccent = colors.threadRamsAccent(message.threadId)
        val linkAccent = ramsAccent
        itemView.foreground = if (rowSelected) {
            AccentStartRuleDrawable(ramsAccent, 3.dpToPx(context))
        } else {
            null
        }

        val authorLabel = if (message.isMe()) {
            context.getString(R.string.thread_author_you)
        } else {
            contactCache[message.address]?.getDisplayName()
                ?: conversation?.getTitle()
                ?: message.address
        }
        val subject = message.getCleansedSubject()
        val rawBody = message.getText(false)
        val quoted = QuoteText.parse(rawBody)
        val displayText = (if (quoted != null) quoted.reply else subject.joinTo(rawBody, "\n")).let {
            if (quoted == null && subject.isNotBlank()) {
                val truncated = it.truncateWithEllipses(MAX_MESSAGE_DISPLAY_LENGTH)
                SpannableString(truncated).apply {
                    val subjectEnd = min(subject.length, length)
                    if (subjectEnd > 0) {
                        setSpan(
                            StyleSpan(Typeface.BOLD),
                            0,
                            subjectEnd,
                            Spannable.SPAN_INCLUSIVE_EXCLUSIVE,
                        )
                    }
                }
            } else {
                it.truncateWithEllipses(MAX_MESSAGE_DISPLAY_LENGTH)
            }
        }

        val hasVisibleBody =
            if (quoted != null) displayText.isNotBlank() else message.isSms() || displayText.isNotBlank()
        val hasMmsPartsEarly = message.parts.any { !it.isSmil() && !it.isText() }
        val attachmentOnlyOutgoing = isOutgoing && !hasVisibleBody && hasMmsPartsEarly && quoted == null
        val night = colors.accentNight()
        val incomingRule =
            if (!isOutgoing) ThreadSessionAccent.groupRule(ramsAccent, night) else null
        SessionMessageRowBinder.bindChromeShell(
            itemView,
            sessionChrome,
            isOutgoing,
            outgoingPaper = !attachmentOnlyOutgoing,
            incomingGroupRuleColor = incomingRule,
        )
        SessionMessageRowBinder.bindAuthorLabel(
            itemView,
            authorLabel,
            sessionChrome.showAuthorLabel && !attachmentOnlyOutgoing,
        )
        SessionMessageRowBinder.bindAttachmentOnlyOutgoing(itemView, attachmentOnlyOutgoing)

        val body = itemView.findViewById<TextView>(R.id.sessionRowBody)
        SessionMessageRowBinder.styleBody(body, isOutgoing)
        val askBeforeOpenLinks = prefs.messageLinkHandling.get() == Preferences.MESSAGE_LINK_HANDLING_ASK
        MessageBodyLinkBinder.bind(
            body,
            message.id,
            displayText,
            linkAccent,
            if (askBeforeOpenLinks) ({ uri -> messageLinkClicks.onNext(uri) }) else null,
        )
        body.setVisible(
            if (quoted != null) displayText.isNotBlank() else message.isSms() || displayText.isNotBlank(),
        )

        SessionMessageRowBinder.bindQuote(
            itemView,
            quoted != null,
            quoted?.excerpt,
            isOutgoing,
        )

        val detection = threadDetections[message.id]
        val hasMmsParts = message.parts.any { !it.isSmil() && !it.isText() }
        SessionMessageRowBinder.bindAttachmentsVisible(itemView, hasMmsParts || detection != null)

        val parts = SessionMessageRowBinder.sessionParts(itemView)
        partsAdapterProvider.get().let { adapter ->
            runCatching {
                parts.adapter = adapter.apply {
                    theme = colors.themeForThread(message.threadId)
                    setData(message, previous, next, holder, audioState)
                    contextMenuValue = message.id
                    clicks.subscribe(partClicks)
                }
            }.onFailure { parts.adapter = null }
        }

        SessionMessageRowBinder.detectedHost(itemView)?.let { host ->
            val show = detection != null
            host.setVisible(show)
            if (show && detection != null) {
                runCatching {
                    SessionDetectedCompact.bind(host, detection, ramsAccent) { action, card, payload ->
                        threadDetectedCardBinder.performAction(action, card, payload)
                    }
                }
            }
        }

        itemView.setPadding(
            bottom = if (canGroup(message, next)) {
                context.resources.getDimensionPixelSize(R.dimen.thread_session_row_gap_in_group)
            } else {
                context.resources.getDimensionPixelSize(R.dimen.thread_session_row_gap_between_authors)
            },
        )
    }

    /**
     * Cache the contacts in a map by the address, because the messages we're binding don't have
     * a reference to the contact.
     */
    private inner class ContactCache : HashMap<String, Recipient?>() {
        override fun get(key: String): Recipient? {
            if (super.get(key)?.isValid != true)
                set(
                    key,
                    conversation?.recipients?.firstOrNull {
                        phoneNumberUtils.compare(it.address, key)
                    }
                )

            return super.get(key)?.takeIf { it.isValid }
        }

    }
}
