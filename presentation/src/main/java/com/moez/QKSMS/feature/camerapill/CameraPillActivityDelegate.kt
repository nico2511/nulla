/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.camerapill

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.uber.autodispose.android.lifecycle.AndroidLifecycleScopeProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.camerapill.CameraPillBridge
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.repository.ConversationRepository
import javax.inject.Inject

/**
 * Pastille dans le [android.view.Window.getDecorView] (plein écran), alignée sur le cutout écran.
 */
class CameraPillActivityDelegate @Inject constructor(
    private val bridge: CameraPillBridge,
    private val navigator: Navigator,
    private val conversationRepo: ConversationRepository,
    private val pillDebugPreferences: CameraPillDebugPreferences,
) {

    private var overlay: CameraPillOverlay? = null
    private var statusBarCoordinator: CameraPillStatusBarCoordinator? = null

    fun currentOverlay(): CameraPillOverlay? = overlay

    fun applyDebugCalibration() {
        overlay?.onDebugCalibrationChanged()
    }

    fun nudgeDebugCalibration(deltaX: Int, deltaY: Int) {
        pillDebugPreferences.nudgeOffset(deltaX, deltaY)
        applyDebugCalibration()
    }

    fun resetDebugCalibration() {
        pillDebugPreferences.resetOffset()
        applyDebugCalibration()
    }

    /** Masque la pastille pour ne pas capter les appuis (ex. tiroir navigation ouvert). */
    fun setHostObscured(obscured: Boolean) {
        overlay?.visibility = if (obscured) View.GONE else View.VISIBLE
    }

    fun attachForDebug(activity: AppCompatActivity) {
        val decor = activity.window.decorView as ViewGroup
        if (decor.findViewWithTag<View>(TAG_OVERLAY) != null) {
            overlay = decor.findViewById(R.id.cameraPillOverlay)
            overlay?.requestPlacementUpdate()
            return
        }
        attach(activity, debug = true)
    }

    fun attach(activity: AppCompatActivity, debug: Boolean = false) {
        val decor = activity.window.decorView as ViewGroup
        decor.findViewWithTag<ViewGroup>(TAG_OVERLAY)?.let { decor.removeView(it) }

        val pill = CameraPillOverlay(activity).apply {
            debugPreferences = pillDebugPreferences
            id = R.id.cameraPillOverlay
            tag = TAG_OVERLAY
            isClickable = false
            isFocusable = false
            clipChildren = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            elevation = 0f
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        decor.addView(pill)
        overlay = pill
        val statusBar = CameraPillStatusBarCoordinator(activity)
        statusBarCoordinator = statusBar
        pill.statusBarHost = statusBar

        val scope = AndroidLifecycleScopeProvider.from(activity, Lifecycle.Event.ON_DESTROY)
        pill.bind(
            bridge = bridge,
            scopeProvider = scope,
            onOpenThread = { threadId ->
                if (!debug) navigator.showConversation(threadId)
            },
            onReply = { threadId ->
                if (!debug) navigator.showConversation(threadId)
            },
            onOtpCopied = { _ ->
                if (!debug) {
                    /* maquette debug : pas d’écriture Realm */
                }
            },
            onContentPadding = { /* EdgeToEdge only */ },
        )
        activity.lifecycle.addObserver(
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_DESTROY -> {
                        pill.unbind()
                        pill.statusBarHost = null
                        statusBarCoordinator?.forceShowForLifecycle()
                        statusBarCoordinator = null
                        decor.removeView(pill)
                        overlay = null
                    }
                    Lifecycle.Event.ON_PAUSE,
                    Lifecycle.Event.ON_STOP,
                    -> statusBarCoordinator?.forceShowForLifecycle()
                    Lifecycle.Event.ON_RESUME -> pill.requestPlacementUpdate()
                    else -> Unit
                }
            },
        )
    }

    internal fun statusBarCoordinatorForTest(): CameraPillStatusBarCoordinator? = statusBarCoordinator

    private companion object {
        const val TAG_OVERLAY = "nulla_camera_pill_overlay"
    }
}