/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

import android.app.Activity
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Before
import org.robolectric.Robolectric
import dev.octoshrimpy.quik.model.NullaDockMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class NullaDockNavigationTest {

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    private fun themedDock(): NullaDockView {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        return NullaDockView(activity)
    }

    @Test
    fun dockSegments_personnesServicesArchives_inOrder() {
        val dock = themedDock()
        assertEquals(
            listOf(
                NullaDockMode.PERSONNES,
                NullaDockMode.SERVICES,
                NullaDockMode.ARCHIVES,
            ),
            dock.dockSegmentModes(),
        )
        val childIds = (0 until dock.childCount).map { dock.getChildAt(it).id }
        assertEquals(
            listOf(R.id.dockPersonnes, R.id.dockServices, R.id.dockArchives, R.id.dockCompose),
            childIds,
        )
    }

    @Test
    fun modeSelected_emitsThreeDistinctTabs() {
        val dock = themedDock()
        val modes = mutableListOf<NullaDockMode>()
        val sub = dock.modeSelected.subscribe { modes.add(it) }

        dock.findViewById<FrameLayout>(R.id.dockServices).callOnClick()
        dock.findViewById<FrameLayout>(R.id.dockArchives).callOnClick()
        dock.findViewById<FrameLayout>(R.id.dockPersonnes).callOnClick()

        assertEquals(
            listOf(NullaDockMode.SERVICES, NullaDockMode.ARCHIVES, NullaDockMode.PERSONNES),
            modes,
        )
        sub.dispose()
    }
}