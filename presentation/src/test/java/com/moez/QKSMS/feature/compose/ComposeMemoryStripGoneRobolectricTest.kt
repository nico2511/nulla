/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ComposeMemoryStripGoneRobolectricTest {

    @Before
    fun initDaggerForWidgets() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    @Test
    fun emptyGallery_stripGone_messageListBelowToolbar() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        ConversationAttachmentGalleryBinder(activity).bind(strip, emptyList()) { }
        assertEquals(View.GONE, strip.root.visibility)
        assertEquals(0, strip.memoryCapsuleRow.childCount)
        assertEquals(View.GONE, strip.memoryRule.visibility)

        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = false, showSendAsGroupBar = false)
        val toolbar = root.findViewById<View>(R.id.toolbar)
        val messageList = root.findViewById<View>(R.id.messageList)

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(width, height)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        assertEquals(View.GONE, strip.root.visibility)
        assertTrue(strip.root.measuredHeight == 0 || strip.root.height == 0)
        val gapPx = (16 * activity.resources.displayMetrics.density).toInt()
        assertTrue(messageList.top >= toolbar.bottom)
        assertTrue(
            "messageList.top=${messageList.top} toolbar.bottom=${toolbar.bottom}",
            messageList.top <= toolbar.bottom + gapPx,
        )
    }

    @Test
    fun withGalleryItems_stripVisible_hasHeight() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val items = listOf(
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis(), null,
            ),
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                2L, 20L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.VCARD,
                "carte", System.currentTimeMillis() - 1, null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        assertEquals(View.VISIBLE, strip.root.visibility)
        assertTrue(strip.memoryCapsuleRow.childCount > 0)
    }

    @Test
    fun withGalleryItems_messageListTopAtOrBelowStripBottom() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false) as ConstraintLayout
        val strip = ConversationMemoryStripBinding.bind(root.findViewById(R.id.conversationMemory))
        val items = listOf(
            dev.octoshrimpy.quik.model.ConversationAttachmentGallery.Item(
                1L, 10L, dev.octoshrimpy.quik.model.ConversationAttachmentGallery.ThumbKind.IMAGE,
                "photo", System.currentTimeMillis(), null,
            ),
        )
        ConversationAttachmentGalleryBinder(activity).bind(strip, items) { }
        ComposeMemoryStripChrome.applyMessageListTop(root, showMemoryStrip = true, showSendAsGroupBar = false)
        val messageList = root.findViewById<RecyclerView>(R.id.messageList)
        messageList.layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(width, height)
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        assertTrue(strip.root.bottom > strip.root.top)
        assertTrue(
            "messageList.top=${messageList.top} strip.bottom=${strip.root.bottom}",
            messageList.top >= strip.root.bottom - 1,
        )
    }
}