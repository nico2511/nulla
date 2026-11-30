/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.conversations

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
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
import dev.octoshrimpy.quik.model.Conversation
import dev.octoshrimpy.quik.model.InboxBucket
import dev.octoshrimpy.quik.model.RamsHcardWaitMetaPolicy
import javax.inject.Inject

class MaintenantConversationsAdapter @Inject constructor(
    private val colors: Colors,
    private val context: Context,
    private val dateFormatter: DateFormatter,
    private val navigator: Navigator,
) : QkRealmAdapter<Conversation, QkBindingViewHolder<MaintenantHcardItemBinding>>() {

    var inboxBucket: InboxBucket = InboxBucket.PEOPLE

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
    }

    override fun getItemId(position: Int): Long = getItem(position)?.id ?: -1

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
    }
}