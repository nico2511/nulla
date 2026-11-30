/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import androidx.appcompat.app.AppCompatActivity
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
        val scope = AndroidLifecycleScopeProvider.from(activity, Lifecycle.Event.ON_DESTROY)
        pill.bind(
            bridge = bridge,
            scopeProvider = scope,
            onOpenThread = { threadId -> navigator.showConversation(threadId) },
            onReply = { threadId -> navigator.showConversation(threadId) },
            onOtpCopied = { threadId -> conversationRepo.dismissMaintenantOtp(threadId) },
            onContentPadding = { /* insets EdgeToEdge only — no horizontal shrink */ },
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