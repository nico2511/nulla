/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.conversations

import android.content.Context
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.text.buildSpannedString
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.common.base.QkBindingViewHolder
import dev.octoshrimpy.quik.common.base.QkRealmAdapter
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.databinding.MaintenantHcardItemBinding
import dev.octoshrimpy.quik.databinding.MaintenantHcardPreviewLineBinding
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.MaintenantHcardExpandState
import dev.octoshrimpy.quik.model.RamsHcardWaitMetaPolicy
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.schedulers.Schedulers
import javax.inject.Inject

class MaintenantConversationsAdapter @Inject constructor(
    private val colors: Colors,
    private val context: Context,
    private val dateFormatter: DateFormatter,
    private val navigator: Navigator,
    private val previewLoader: MaintenantHcardPreviewLoader,
) : QkRealmAdapter<Conversation, QkBindingViewHolder<MaintenantHcardItemBinding>>() {

    companion object {
        private const val PAYLOAD_PREVIEW = "preview"
    }

    var inboxBucket: InboxBucket = InboxBucket.PEOPLE
    var archivesList: Boolean = false
    var onQuickUnarchive: ((Long) -> Unit)? = null

    private val expandedThreadIds = mutableSetOf<Long>()
    private val previewCache = mutableMapOf<Long, List<HcardPreviewLine>>()
    private val loadDisposables = mutableMapOf<Long, Disposable>()

    init {
        setHasStableIds(true)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): QkBindingViewHolder<MaintenantHcardItemBinding> {
        val binding = MaintenantHcardItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return QkBindingViewHolder(binding).apply {
            binding.root.setOnClickListener {
                val pos = adapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                val conversation = getItem(pos) ?: return@setOnClickListener
                if (!toggleSelection(conversation.id, false)) {
                    navigator.showConversation(conversation.id)
                } else {
                    binding.root.isActivated = isSelected(conversation.id)
                }
            }
            binding.root.setOnLongClickListener {
                val pos = adapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnLongClickListener true
                val conversation = getItem(pos) ?: return@setOnLongClickListener true
                if (archivesList && !hasSelection()) {
                    onQuickUnarchive?.invoke(conversation.id)
                    return@setOnLongClickListener true
                }
                toggleSelection(conversation.id)
                binding.root.isActivated = isSelected(conversation.id)
                true
            }
            binding.previewContainer.setOnClickListener { /* consume : n'ouvre pas le fil */ }
            binding.previewToggle.setOnClickListener {
                val pos = adapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                val conversation = getItem(pos) ?: return@setOnClickListener
                onPreviewToggleClicked(conversation.id, binding, pos)
            }
        }
    }

    override fun onBindViewHolder(
        holder: QkBindingViewHolder<MaintenantHcardItemBinding>,
        position: Int,
        payloads: MutableList<Any>,
    ) {
        if (payloads.contains(PAYLOAD_PREVIEW)) {
            bindPreview(holder.binding, getItem(position)?.id)
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: QkBindingViewHolder<MaintenantHcardItemBinding>, position: Int) {
        val conversation = getItem(position) ?: return
        val binding = holder.binding
        holder.itemView.isActivated = isSelected(conversation.id)

        binding.avatars.recipients = conversation.recipients
        binding.title.collapseEnabled = conversation.recipients.size > 1
        binding.title.text = buildSpannedString { append(conversation.getTitle()) }
        binding.date.text = conversation.date.takeIf { it > 0 }?.let(dateFormatter::getConversationTimestamp)
        binding.snippet.text = when {
            conversation.draft.isNotEmpty() -> context.getString(R.string.main_sender_draft, conversation.draft)
            conversation.me -> context.getString(R.string.main_sender_you, conversation.snippet)
            else -> conversation.snippet
        }

        val lastMs = conversation.lastMessage?.date ?: conversation.date
        val minutes = java.util.concurrent.TimeUnit.MILLISECONDS.toMinutes(
            System.currentTimeMillis() - lastMs,
        ).coerceAtLeast(0)
        val showWait = RamsHcardWaitMetaPolicy.shouldShowWaitMeta(inboxBucket) &&
            RamsHcardWaitMetaPolicy.shouldShowWaitLabel(
                unread = conversation.unread,
                lastFromMe = conversation.me,
                lastMessageDate = lastMs,
            )
        binding.waitLabel.isVisible = showWait
        binding.waitLabel.text = context.getString(R.string.nulla_maintenant_wait_minutes, minutes.toInt())

        binding.accentBar.setBackgroundColor(colors.accentForThread(conversation.id))
        bindPreview(binding, conversation.id)
    }

    private fun bindPreview(binding: MaintenantHcardItemBinding, threadId: Long?) {
        if (threadId == null) {
            binding.previewContainer.isVisible = false
            binding.previewChevron.rotation = 0f
            return
        }
        val expanded = MaintenantHcardExpandState.isExpanded(expandedThreadIds, threadId)
        binding.previewChevron.rotation = if (expanded) 180f else 0f
        if (!expanded) {
            binding.previewContainer.isVisible = false
            binding.previewContainer.removeAllViews()
            return
        }
        val cached = previewCache[threadId]
        if (cached != null) {
            renderPreviewLines(binding, cached)
            binding.previewContainer.isVisible = cached.isNotEmpty()
        } else {
            binding.previewContainer.removeAllViews()
            binding.previewContainer.isVisible = false
            requestPreview(threadId)
        }
    }

    private fun onPreviewToggleClicked(
        threadId: Long,
        binding: MaintenantHcardItemBinding,
        position: Int,
    ) {
        val card = binding.root.getChildAt(0) as? LinearLayout ?: binding.root
        TransitionManager.beginDelayedTransition(
            card,
            AutoTransition().apply { duration = 160 },
        )
        MaintenantHcardExpandState.toggle(expandedThreadIds, threadId)
        notifyItemChanged(position, PAYLOAD_PREVIEW)
    }

    private fun requestPreview(threadId: Long) {
        loadDisposables.remove(threadId)?.dispose()
        val disposable = Schedulers.io().scheduleDirect {
            val lines = runCatching { previewLoader.loadLines(threadId) }.getOrElse { emptyList() }
            AndroidSchedulers.mainThread().scheduleDirect {
                previewCache[threadId] = lines
                if (!MaintenantHcardExpandState.isExpanded(expandedThreadIds, threadId)) return@scheduleDirect
                val position = indexOfThread(threadId) ?: return@scheduleDirect
                notifyItemChanged(position, PAYLOAD_PREVIEW)
            }
        }
        loadDisposables[threadId] = disposable
    }

    private fun indexOfThread(threadId: Long): Int? {
        for (i in 0 until itemCount) {
            if (getItem(i)?.id == threadId) return i
        }
        return null
    }

    private fun renderPreviewLines(
        binding: MaintenantHcardItemBinding,
        lines: List<HcardPreviewLine>,
    ) {
        binding.previewContainer.removeAllViews()
        val inflater = LayoutInflater.from(context)
        lines.forEach { line ->
            val lineBinding = MaintenantHcardPreviewLineBinding.inflate(
                inflater,
                binding.previewContainer,
                false,
            )
            lineBinding.previewSender.text = line.sender
            lineBinding.previewTime.text = line.timeLabel
            lineBinding.previewText.text = line.text
            binding.previewContainer.addView(lineBinding.root)
        }
    }

    override fun getItemId(position: Int): Long = getItem(position)?.id ?: -1

    override fun onViewRecycled(holder: QkBindingViewHolder<MaintenantHcardItemBinding>) {
        super.onViewRecycled(holder)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        loadDisposables.values.forEach { it.dispose() }
        loadDisposables.clear()
        super.onDetachedFromRecyclerView(recyclerView)
    }
}