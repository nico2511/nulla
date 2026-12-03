/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.octoshrimpy.quik.model.ComposeThreadBottomPolicy

class ComposeThreadScrollCoordinator(
    private val list: RecyclerView,
    private val jumpButton: View,
    private val newMessageDot: View,
) {

    var userPinnedToBottom: Boolean = true
        private set

    private var openedThreadId: Long = -1L
    private var showNewWhileAway: Boolean = false
    private var pendingOpenScroll: Boolean = false

    private val scrollListener = object : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            recomputePinnedAndButton()
        }
    }

  private val adapterObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            onDataChanged(positionStart, itemCount)
        }

        override fun onChanged() {
            if (userPinnedToBottom && !pendingOpenScroll) {
                list.post { scrollToBottom(smooth = false) }
            } else {
                recomputePinnedAndButton()
            }
        }
    }

    fun attach(vararg dockParts: View) {
        list.addOnScrollListener(scrollListener)
        list.adapter?.registerAdapterDataObserver(adapterObserver)

        ComposeDockScrollPolicy.attach(
            list = list,
            atBottom = { userPinnedToBottom },
            scrollToBottom = { scrollToBottom(smooth = false) },
            dockParts = dockParts,
        )

        jumpButton.setOnClickListener {
            showNewWhileAway = false
            updateNewDot()
            scrollToBottom(smooth = true)
        }
    }

    fun onThreadMessages(
        threadId: Long,
        itemCount: Int,
        messagesLoaded: Boolean,
    ) {
        if (threadId != openedThreadId) {
            openedThreadId = threadId
            userPinnedToBottom = true
            showNewWhileAway = false
            pendingOpenScroll = true
            jumpButton.isVisible = false
            updateNewDot()
        }
        if (pendingOpenScroll && messagesLoaded && itemCount > 0) {
            pendingOpenScroll = false
            ComposeThreadShortStackPolicy.apply(list, itemCount)
            if (ComposeThreadShortStackPolicy.SHORT_THREAD_ITEM_THRESHOLD < itemCount) {
                scrollToBottom(smooth = false)
                list.post { scrollToBottom(smooth = false) }
            } else {
                list.post { ComposeThreadShortStackPolicy.apply(list, itemCount) }
            }
        }
    }

    fun scrollToBottom(smooth: Boolean) {
        val adapter = list.adapter ?: return
        val count = adapter.itemCount
        if (count <= 0) return
        val position = ComposeThreadBottomPolicy.bottomAdapterPosition(count)
        if (smooth) {
            list.smoothScrollToPosition(position)
        } else {
            val lm = list.layoutManager as? LinearLayoutManager ?: return
            lm.scrollToPositionWithOffset(position, 0)
        }
        userPinnedToBottom = true
        showNewWhileAway = false
        updateJumpButton()
        updateNewDot()
    }

    private fun onDataChanged(positionStart: Int, itemCount: Int) {
        val adapter = list.adapter ?: return
        val count = adapter.itemCount
        if (count == 0) return
        if (pendingOpenScroll) {
            list.post {
                if (pendingOpenScroll) {
                    pendingOpenScroll = false
                    scrollToBottom(smooth = false)
                }
            }
            return
        }
        val insertedAtBottom = positionStart < 0 ||
            positionStart >= count - itemCount
        if (insertedAtBottom && itemCount > 0) {
            if (ComposeThreadBottomPolicy.shouldAutoScrollOnNewMessage(userPinnedToBottom)) {
                list.post { scrollToBottom(smooth = false) }
            } else {
                showNewWhileAway = true
                updateNewDot()
            }
        }
        recomputePinnedAndButton()
    }

    private fun recomputePinnedAndButton() {
        val lm = list.layoutManager as? LinearLayoutManager ?: return
        val count = list.adapter?.itemCount ?: 0
        userPinnedToBottom = ComposeThreadBottomPolicy.isAtBottom(
            lastVisiblePosition = lm.findLastVisibleItemPosition(),
            itemCount = count,
        )
        if (userPinnedToBottom) {
            showNewWhileAway = false
        }
        updateJumpButton()
        updateNewDot()
    }

    private fun updateJumpButton() {
        val lm = list.layoutManager as? LinearLayoutManager ?: return
        val count = list.adapter?.itemCount ?: 0
        val childCount = list.childCount
        val threshold = ComposeThreadBottomPolicy.estimateItemsPerScreen(childCount)
        val show = ComposeThreadBottomPolicy.shouldShowJumpToBottom(
            lastCompletelyVisiblePosition = lm.findLastCompletelyVisibleItemPosition(),
            itemCount = count,
            minItemsFromBottom = threshold,
        )
        jumpButton.isVisible = show && !pendingOpenScroll
    }

    private fun updateNewDot() {
        newMessageDot.isVisible = showNewWhileAway && jumpButton.isVisible
    }
}