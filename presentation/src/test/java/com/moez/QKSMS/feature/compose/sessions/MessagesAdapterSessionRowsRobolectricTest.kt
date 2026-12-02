/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose.sessions

import android.app.Activity
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.feature.compose.ThreadChrome
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class MessagesAdapterSessionRowsRobolectricTest {

    @Test
    fun sessionScreenshotAdapter_hasHeadersSilencesAndBareText() {
        assertTrue(ThreadChrome.SESSIONS_LAYOUT)
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val adapter = SessionThreadScreenshotAdapter(
            activity,
            DateFormatter(activity),
            HellobankSessionFixture.messages(),
        )
        val types = (0 until adapter.itemCount).map { adapter.getItemViewType(it) }
        assertTrue(types.contains(SessionThreadScreenshotAdapter.VIEW_TYPE_SESSION_HEADER))
        assertTrue(types.contains(SessionThreadScreenshotAdapter.VIEW_TYPE_SESSION_SILENCE))
        assertTrue(types.contains(SessionThreadScreenshotAdapter.VIEW_TYPE_SANS_REPONSE))
        assertTrue(adapter.itemCount > HellobankSessionFixture.messages().size)

        val firstIn = types.indexOf(SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN)
        val holder = adapter.onCreateViewHolder(
            android.widget.FrameLayout(activity),
            SessionThreadScreenshotAdapter.VIEW_TYPE_MESSAGE_IN,
        )
        adapter.onBindViewHolder(holder, firstIn)
        val bubble = holder.itemView.findViewById<View>(R.id.bubble)
        assertEquals(View.VISIBLE, bubble.visibility)
        val body = holder.itemView.findViewById<android.widget.TextView>(R.id.body)
        assertTrue(body.text.toString().contains("solde"))
    }
}