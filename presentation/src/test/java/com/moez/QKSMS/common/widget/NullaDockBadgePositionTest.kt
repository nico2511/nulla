/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

import android.app.Activity
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class NullaDockBadgePositionTest {

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun unreadBadge_topRightOfSegment_fullyVisible_noIconOverlap() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val dock = NullaDockView(activity)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))

        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        dock.measure(width, height)
        dock.layout(0, 0, dock.measuredWidth, dock.measuredHeight)

        val segment = dock.findViewById<View>(R.id.dockPersonnes)
        val icon = dock.findViewById<View>(R.id.dockPersonnesIcon)
        val badge = dock.findViewById<View>(R.id.dockPersonnesBadge)

        assertFalse("segment ne doit pas clipper les enfants", (segment as ViewGroup).clipChildren)
        assertTrue(badge.top >= segment.top)
        assertTrue(badge.left >= segment.left)
        assertTrue(badge.right <= segment.right)
        assertTrue(badge.bottom <= segment.bottom)

        val iconBounds = Rect(icon.left, icon.top, icon.right, icon.bottom)
        val badgeBounds = Rect(badge.left, badge.top, badge.right, badge.bottom)
        assertFalse(
            "badge ne doit pas chevaucher le glyphe icône icon=$iconBounds badge=$badgeBounds",
            Rect.intersects(iconBounds, badgeBounds),
        )
        assertTrue(
            "badge ancré en haut à droite du segment",
            badge.right >= segment.right - segment.width / 6,
        )
    }
}