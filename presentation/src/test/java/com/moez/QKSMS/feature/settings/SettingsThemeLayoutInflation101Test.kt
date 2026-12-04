/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.BuildConfig
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.crash.NullaCrashReporter
import dev.octoshrimpy.quik.feature.settings.about.AboutActivity
import dev.octoshrimpy.quik.feature.settings.about.AboutCameraPillDebugVisibility
import dev.octoshrimpy.quik.test.RobolectricQKApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = RobolectricQKApplication::class, sdk = [33], qualifiers = "fr-rFR-w1080dp-h2392dp-xxhdpi")
class SettingsThemeLayoutInflation101Test {

    companion object {
        private const val W = 1080
        private const val H = 2392

        private val settingsReachableLayouts = intArrayOf(
            R.layout.container_activity,
            R.layout.settings_controller,
            R.layout.about_controller,
            R.layout.theme_picker_controller,
            R.layout.swipe_actions_controller,
            R.layout.open_source_licenses_controller,
            R.layout.pro_recap_controller,
            R.layout.notification_prefs_activity,
            R.layout.backup_controller,
            R.layout.blocking_controller,
            R.layout.blocked_messages_controller,
            R.layout.blocked_numbers_controller,
            R.layout.blocking_manager_controller,
            R.layout.message_content_filters_controller,
            R.layout.conversation_info_controller,
        )

        private val mainReachableLayouts = intArrayOf(
            R.layout.main_activity,
            R.layout.compose_activity,
            R.layout.drawer_view,
            R.layout.conversation_list_item,
        )

        /** Layout roots that are `<merge>` and cannot be inflated without a parent `<include>`. */
        private val mergeOnlyLayoutIds = setOf(
            R.layout.nulla_dock,
            R.layout.preference_view,
            R.layout.radio_preference_view,
            R.layout.avatar_view,
            R.layout.blocking_manager_preference_view,
            R.layout.group_avatar_view,
            R.layout.hsv_picker_view,
        )

        private val artifactDirs = listOf(
            File("/opt/cursor/artifacts/0.2.101"),
            File("/agent/repos/nulla/artifacts/0.2.101"),
        )
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<RobolectricQKApplication>()
        NullaCrashReporter.installEarly(app)
    }

    @Test
    fun settingsAndMainLayouts_inflate_lightTheme() {
        inflateLayoutSet(settingsReachableLayouts + mainReachableLayouts)
    }

    @Test
    fun settingsActivity_andAboutActivity_startUnderRealTheme() {
        Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        Robolectric.buildActivity(AboutActivity::class.java).setup().get()
    }

    @Test
    fun about_cameraPillDebugPanel_clicksDoNotThrow() {
        if (!AboutCameraPillDebugVisibility.showCameraPillDebugSection()) return
        val activity = Robolectric.buildActivity(AboutActivity::class.java).setup().get()
        val root = activity.window.decorView
        val section = root.findViewById<View>(R.id.cameraPillDebugSection)
        assertEquals(View.VISIBLE, section.visibility)

        fun click(id: Int) {
            root.findViewById<View>(id).performClick()
            Robolectric.flushForegroundThreadScheduler()
        }

        click(R.id.cameraPillDebugOffsetYMinus)
        click(R.id.cameraPillDebugOffsetYPlus)
        click(R.id.cameraPillDebugOffsetXMinus)
        click(R.id.cameraPillDebugOffsetXPlus)
        click(R.id.cameraPillDebugOffsetReset)
        repeat(5) { click(R.id.cameraPillDebugSlowAnim) }

        val phaseIds = intArrayOf(
            R.id.cameraPillDebugRest,
            R.id.cameraPillDebugSending,
            R.id.cameraPillDebugSent,
            R.id.cameraPillDebugSendFailed,
            R.id.cameraPillDebugIncomingHold,
            R.id.cameraPillDebugIncomingExpand,
            R.id.cameraPillDebugOtp,
            R.id.cameraPillDebugOtpCopied,
            R.id.cameraPillDebugQuickReply,
            R.id.cameraPillDebugHide,
        )
        phaseIds.forEach { click(it) }
    }

    @Test
    fun aboutScreen_capture1080x2392_withDebugPanel() {
        val activity = themedAboutActivity()
        val decor = activity.window.decorView
        layoutAtDisplaySize(decor)
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { decor.draw(this) }
        val name = "about_controller_debug_panel_1080x2392.png"
        artifactDirs.forEach { dir ->
            dir.mkdirs()
            FileOutputStream(File(dir, name)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
        if (BuildConfig.DEBUG) {
            assertEquals(
                View.VISIBLE,
                decor.findViewById<View>(R.id.cameraPillDebugSection).visibility,
            )
        }
    }

    @Test
    fun allLayoutXml_inflateUnderAppTheme() {
        val activity = themedAboutActivity()
        val inflater = activity.layoutInflater
        val host = FrameLayout(activity)
        val failures = mutableListOf<String>()
        for (field in R.layout::class.java.declaredFields) {
            if (field.type != Int::class.javaPrimitiveType) continue
            val name = field.name
            if (!isAppOwnedLayoutResourceName(name)) continue
            val id = field.getInt(null)
            if (id in mergeOnlyLayoutIds) continue
            try {
                inflater.inflate(id, host, false)
            } catch (e: Throwable) {
                failures += "$name: ${e.javaClass.simpleName}: ${e.message}"
            }
        }
        assertTrue(
            "Layout inflation failures (${failures.size}):\n${failures.joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    private fun inflateLayoutSet(layoutIds: IntArray) {
        val activity = themedAboutActivity()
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

    private fun themedAboutActivity(): AppCompatActivity =
        Robolectric.buildActivity(AboutActivity::class.java).setup().get()

    private fun isAppOwnedLayoutResourceName(name: String): Boolean {
        val libraryPrefixes = listOf(
            "abc_",
            "design_",
            "exo_",
            "mtrl_",
            "material_",
            "notification_",
            "select_dialog_",
            "support_",
            "test_",
        )
        return libraryPrefixes.none { name.startsWith(it) }
    }

    private fun layoutAtDisplaySize(view: View) {
        val dm = view.resources.displayMetrics
        dm.widthPixels = W
        dm.heightPixels = H
        view.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, W, H)
    }
}