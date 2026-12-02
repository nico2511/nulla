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
import org.robolectric.shadows.ShadowLooper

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
        SessionMessageRowLayoutRules.assertBodyReadable(holder.itemView, "solde")
        SessionMessageRowLayoutRules.assertMetersHidden(holder.itemView)
        holder.itemView.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        holder.itemView.layout(0, 0, holder.itemView.measuredWidth, holder.itemView.measuredHeight)
        ShadowLooper.idleMainLooper()
        SessionMessageRowLayoutRules.assertNodeNotOverTimestamp(
            holder.itemView,
            activity.resources.displayMetrics.density,
        )
    }
}