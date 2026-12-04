/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.widget

import android.graphics.BitmapFactory
import android.graphics.Rect
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.NullaDockMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Régression 0.2.89 : badge clipé et chevauchant l’icône sur la capture bas Rams.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class NullaDockBadgeRegression089Test {

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun layout_badBadgePlacement_wouldFailOn089CropMetrics() {
        val oldCapture = File("/agent/repos/nulla/artifacts/0.2.89/main_bottom_rams_gesture_1080x2400.png")
        assumeTrue("capture 0.2.89 présente", oldCapture.isFile)

        val bmp = BitmapFactory.decodeFile(oldCapture.absolutePath)
        assertNotNull(bmp)
        assertTrue("0.2.89 était une mini-capture, pas plein écran", bmp.height < 500)

        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val content = FrameLayout(activity)
        activity.setContentView(content)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, content, true)
        EdgeToEdge.attachDefault(activity)

        val dock = root.findViewById<NullaDockView>(R.id.nullaDock)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))
        dock.setActiveMode(NullaDockMode.PERSONNES)

        root.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1080, 2400)

        val segment = dock.findViewById<View>(R.id.dockPersonnes)
        val icon = dock.findViewById<View>(R.id.dockPersonnesIcon)
        val badge = dock.findViewById<View>(R.id.dockPersonnesBadge)
        val iconBounds = Rect(icon.left, icon.top, icon.right, icon.bottom)
        val badgeBounds = Rect(badge.left, badge.top, badge.right, badge.bottom)

        assertFalse(Rect.intersects(iconBounds, badgeBounds))
        assertTrue(badge.top >= segment.top)
        assertTrue(badge.right <= segment.right)
    }
}