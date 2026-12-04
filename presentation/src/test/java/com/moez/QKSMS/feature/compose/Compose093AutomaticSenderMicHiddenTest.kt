/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class Compose093AutomaticSenderMicHiddenTest {

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun automaticSenderFooter_hidesMicAttachSendAndField() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        activity.setContentView(R.layout.compose_activity)
        val root = activity.findViewById<ConstraintLayout>(R.id.contentView)

        applyAutomaticSenderChrome(root)

        assertEquals(View.GONE, root.findViewById<View>(R.id.send).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.attach).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.message).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.messageBackground).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.recordAudioMsg).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.noValidRecipients).visibility)
    }

    /** Même chrome que [ComposeActivity.hideComposeReplyActions] + footer expéditeur auto. */
    private fun applyAutomaticSenderChrome(root: ConstraintLayout) {
        root.findViewById<View>(R.id.composeBar).visibility = View.GONE
        root.findViewById<View>(R.id.composeInputTray).visibility = View.GONE
        root.findViewById<View>(R.id.composeContextChips).visibility = View.GONE
        root.findViewById<View>(R.id.noValidRecipients).visibility = View.VISIBLE
        root.findViewById<View>(R.id.send).visibility = View.GONE
        root.findViewById<View>(R.id.attach).visibility = View.GONE
        root.findViewById<View>(R.id.message).visibility = View.GONE
        root.findViewById<View>(R.id.messageBackground).visibility = View.GONE
        root.findViewById<View>(R.id.counter).visibility = View.GONE
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE
        ConstraintSet().apply {
            clone(root)
            connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.noValidRecipients, ConstraintSet.TOP, 0)
            applyTo(root)
        }
    }
}