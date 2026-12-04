/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class MainDrawerStatusBarInset088Test {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private const val STATUS_BAR_PX = 72
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun openDrawer_inboxStartsBelowStatusBarInset() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)
        val drawerScroll = activity.layoutInflater.inflate(R.layout.drawer_view, null, false)
        activity.setContentView(drawerScroll)
        EdgeToEdge.applyDrawerInsets(activity)

        val insets = WindowInsetsCompat.Builder()
            .setInsets(
                WindowInsetsCompat.Type.statusBars(),
                Insets.of(0, STATUS_BAR_PX, 0, 0),
            )
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, STATUS_BAR_PX, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(drawerScroll, insets)

        drawerScroll.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        drawerScroll.layout(0, 0, W, H)

        val inbox = drawerScroll.findViewById<View>(R.id.inbox)
        assertNotNull(inbox)
        val inboxTop = IntArray(2).also { inbox.getLocationInWindow(it) }[1]

        assertTrue(
            "padding haut du tiroir (${drawerScroll.paddingTop}) ≥ barre d'état ($STATUS_BAR_PX)",
            drawerScroll.paddingTop >= STATUS_BAR_PX,
        )
        assertTrue(
            "Boîte de réception en y=$inboxTop doit commencer sous la barre d'état",
            inboxTop >= drawerScroll.paddingTop,
        )
        assertTrue("Boîte de réception en y=$inboxTop ≥ inset $STATUS_BAR_PX", inboxTop >= STATUS_BAR_PX)
    }
}