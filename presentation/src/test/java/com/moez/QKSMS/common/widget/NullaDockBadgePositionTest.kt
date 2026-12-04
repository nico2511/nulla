/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

import android.app.Activity
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class NullaDockBadgePositionTest {

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

  @Test
    fun unreadBadge_anchoredOnIconTopRight_overlappingSlightly() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val dock = NullaDockView(activity)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))

        val width = View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY)
        dock.measure(width, height)
        dock.layout(0, 0, dock.measuredWidth, dock.measuredHeight)

        val icon = dock.findViewById<View>(R.id.dockPersonnesIcon)
        val badge = dock.findViewById<View>(R.id.dockPersonnesBadge)
        val badgeRightFromIconLeft = badge.right - icon.left
        val iconWidth = icon.width
        assertTrue(
            "badge doit chevaucher le coin droit de l’icône (right > iconWidth), mesuré=${badgeRightFromIconLeft}px icon=${iconWidth}px",
            badgeRightFromIconLeft > iconWidth - 4,
        )
        assertTrue(
            "badge doit rester proche du haut de l’icône (overlap vertical), top delta=${badge.top - icon.top}px",
            badge.top <= icon.top + 4,
        )
    }
}