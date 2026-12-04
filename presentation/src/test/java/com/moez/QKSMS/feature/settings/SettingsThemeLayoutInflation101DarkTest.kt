/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.settings

import android.content.res.Configuration
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import dev.octoshrimpy.quik.feature.settings.about.AboutActivity
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = RobolectricQKApplication::class, sdk = [33], qualifiers = "fr-rFR-w1080dp-h2392dp-xxhdpi")
class SettingsThemeLayoutInflation101DarkTest {

    private val layoutIds = intArrayOf(
        R.layout.settings_controller,
        R.layout.about_controller,
        R.layout.main_activity,
        R.layout.compose_activity,
        R.layout.drawer_view,
    )

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        NullaCrashReporter.installEarly(app)
    }

    @Test
    fun settingsAndMainLayouts_inflate_darkTheme() {
        val activity = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        val config = Configuration(activity.resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            Configuration.UI_MODE_NIGHT_YES
        @Suppress("DEPRECATION")
        activity.resources.updateConfiguration(config, activity.resources.displayMetrics)
        val inflater = activity.layoutInflater
        val host = FrameLayout(activity)
        val failures = mutableListOf<String>()
        for (id in layoutIds) {
            try {
                inflater.inflate(id, host, false)
            } catch (e: Throwable) {
                val name = activity.resources.getResourceEntryName(id)
                failures += "$name: ${e.message}"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}