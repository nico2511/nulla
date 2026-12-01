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

    var inboxBucket: InboxBucket = InboxBucket.PEOPLE

    private val expandedThreadIds = mutableSetOf<Long>()
    private val previewCache = mutableMapOf<Long, List<HcardPreviewLine>>()
    private val holderDisposables = mutableMapOf<Long, Disposable>()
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
                val conversation = getItem(adapterPosition) ?: return@setOnClickListener
                if (!toggleSelection(conversation.id, false)) {
                    navigator.showConversation(conversation.id)
                } else {
                    binding.root.isActivated = isSelected(conversation.id)
                }
            }
            binding.root.setOnLongClickListener {
                val conversation = getItem(adapterPosition) ?: return@setOnLongClickListener true
                toggleSelection(conversation.id)
                binding.root.isActivated = isSelected(conversation.id)
                true
            }
            binding.previewContainer.setOnClickListener { /* consume : n'ouvre pas le fil */ }
            binding.previewToggle.setOnClickListener {
                val conversation = getItem(adapterPosition) ?: return@setOnClickListener
                togglePreview(holderId = itemId, binding, conversation)
            }
        }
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

        val expanded = expandedThreadIds.contains(conversation.id)
        binding.previewToggle.rotation = if (expanded) 180f else 0f
        if (expanded) {
            val cached = previewCache[conversation.id]
            if (cached != null) {
                renderPreviewLines(binding, cached)
                binding.previewContainer.isVisible = cached.isNotEmpty()
            } else {
                binding.previewContainer.isVisible = false
                requestPreview(holder.itemId, binding, conversation)
            }
        } else {
            binding.previewContainer.isVisible = false
            binding.previewContainer.removeAllViews()
        }
    }

    private fun togglePreview(
        holderId: Long,
        binding: MaintenantHcardItemBinding,
        conversation: Conversation,
    ) {
        val card = binding.root.getChildAt(0) as? LinearLayout ?: binding.root
        TransitionManager.beginDelayedTransition(
            card,
            AutoTransition().apply { duration = 160 },
        )
        if (expandedThreadIds.contains(conversation.id)) {
            expandedThreadIds.remove(conversation.id)
            binding.previewToggle.rotation = 0f
            binding.previewContainer.isVisible = false
            binding.previewContainer.removeAllViews()
            holderDisposables.remove(holderId)?.dispose()
            return
        }
        expandedThreadIds.add(conversation.id)
        binding.previewToggle.rotation = 180f
        val cached = previewCache[conversation.id]
        if (cached != null) {
            renderPreviewLines(binding, cached)
            binding.previewContainer.isVisible = cached.isNotEmpty()
        } else {
            requestPreview(holderId, binding, conversation)
        }
    }

    private fun requestPreview(
        holderId: Long,
        binding: MaintenantHcardItemBinding,
        conversation: Conversation,
    ) {
        holderDisposables.remove(holderId)?.dispose()
        val disposable = Schedulers.io().scheduleDirect {
            val lines = runCatching { previewLoader.loadLines(conversation) }.getOrElse { emptyList() }
            AndroidSchedulers.mainThread().scheduleDirect {
                previewCache[conversation.id] = lines
                if (!expandedThreadIds.contains(conversation.id)) return@scheduleDirect
                renderPreviewLines(binding, lines)
                binding.previewContainer.isVisible = lines.isNotEmpty()
            }
        }
        holderDisposables[holderId] = disposable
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
        holderDisposables.remove(holder.itemId)?.dispose()
        super.onViewRecycled(holder)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        holderDisposables.values.forEach { it.dispose() }
        holderDisposables.clear()
        super.onDetachedFromRecyclerView(recyclerView)
    }
}