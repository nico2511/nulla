/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ConversationMemoryCapsuleBinding
import dev.octoshrimpy.quik.databinding.ConversationMemoryStripBinding
import dev.octoshrimpy.quik.model.ConversationMemoryExtractor
import dev.octoshrimpy.quik.model.ConversationMemoryStripVisibility
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.injection.appComponent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class ConversationMemoryStripBindRobolectricTest {

    @Before
    fun initDaggerForWidgets() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    private fun sampleCapsules(): List<ConversationMemoryExtractor.Capsule> =
        ConversationMemoryExtractor.fromMessageTexts(
            listOf(
                "digicode 4829B livraison demain",
                "code AB12CD34 jusqu'au 30/11 exemple boutique.test",
                "rdv mardi 14h chez le médecin",
            ),
        ).take(3)

    @Test
    fun capsuleInflateRequiresThemedContext() {
        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        try {
            ConversationMemoryCapsuleBinding.inflate(LayoutInflater.from(appContext), null, false)
            fail("capsule inflate should fail without activity theme")
        } catch (_: Exception) {
            // expected: ?attr/nullaMemory* unresolved on application context
        }
    }

    @Test
    fun composeActivityStripBindsThreeCapsulesWithVisibleHeight() {
        val activityController: ActivityController<Activity> =
            Robolectric.buildActivity(Activity::class.java)
        activityController.setup()
        val activity = activityController.get()
        activity.setTheme(R.style.AppTheme)

        val composeRoot = LayoutInflater.from(activity).inflate(R.layout.compose_activity, null, false)
        val memoryHost = composeRoot.findViewById<View>(R.id.conversationMemory)
        val strip = ConversationMemoryStripBinding.bind(memoryHost)

        val capsules = sampleCapsules()
        assertEquals(3, capsules.size)
        assertTrue(ConversationMemoryStripVisibility.shouldShowStrip(capsules))

        val appContext = ApplicationProvider.getApplicationContext<android.content.Context>()
        ConversationMemoryBinder(appContext).bind(strip, capsules)

        assertEquals(View.VISIBLE, strip.root.visibility)
        assertEquals(3, strip.memoryCapsuleRow.childCount)

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        strip.root.measure(width, height)
        assertTrue(
            "memory strip measured height should be > 0 after bind",
            strip.root.measuredHeight > 0,
        )
    }
}