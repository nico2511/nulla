/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import com.uber.autodispose.android.lifecycle.AndroidLifecycleScopeProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.repository.ConversationRepository
import javax.inject.Inject

class CameraPillActivityDelegate @Inject constructor(
    private val bridge: CameraPillBridge,
    private val navigator: Navigator,
    private val conversationRepo: ConversationRepository,
) {

    private var overlay: CameraPillOverlay? = null

    fun attach(activity: AppCompatActivity) {
        val pill = activity.findViewById<CameraPillOverlay>(R.id.cameraPillOverlay) ?: return
        overlay = pill
        val toolbar = activity.findViewById<android.view.View>(R.id.toolbar)
        val list = activity.findViewById<android.view.View>(R.id.recyclerView)
            ?: activity.findViewById(R.id.messageList)
        val baseToolbarStart = toolbar?.paddingStart ?: 0
        val baseToolbarEnd = toolbar?.paddingEnd ?: 0
        val baseListStart = list?.paddingStart ?: 0
        val baseListEnd = list?.paddingEnd ?: 0
        val scope = AndroidLifecycleScopeProvider.from(activity, Lifecycle.Event.ON_DESTROY)
        pill.bind(
            bridge = bridge,
            scopeProvider = scope,
            onOpenThread = { threadId -> navigator.showConversation(threadId) },
            onReply = { threadId -> navigator.showConversation(threadId) },
            onOtpCopied = { threadId -> conversationRepo.dismissMaintenantOtp(threadId) },
            onContentPadding = { horizontal ->
                toolbar?.updatePadding(
                    left = baseToolbarStart + horizontal,
                    right = baseToolbarEnd + horizontal,
                )
                list?.updatePadding(
                    left = baseListStart + horizontal,
                    right = baseListEnd + horizontal,
                )
            },
        )
        activity.lifecycle.addObserver(
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY) {
                    pill.unbind()
                }
            },
        )
    }
}