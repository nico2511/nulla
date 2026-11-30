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
import javax.inject.Inject

class CameraPillActivityDelegate @Inject constructor(
    private val bridge: CameraPillBridge,
    private val navigator: Navigator,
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
            onContentPadding = { horizontal ->
                val toolbar = activity.findViewById<android.view.View>(R.id.toolbar)
                val list = activity.findViewById<android.view.View>(R.id.recyclerView)
                    ?: activity.findViewById(R.id.messageList)
                if (horizontal > 0) {
                    toolbar?.updatePadding(left = horizontal, right = horizontal)
                    list?.updatePadding(left = horizontal, right = horizontal)
                }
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