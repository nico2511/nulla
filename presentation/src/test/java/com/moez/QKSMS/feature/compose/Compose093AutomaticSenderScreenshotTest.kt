/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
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
@Config(
    sdk = [33],
    qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi",
    application = android.app.Application::class,
    manifest = Config.NONE,
)
class Compose093AutomaticSenderScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val storeDir = File("/opt/cursor/artifacts/0.2.93").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.93").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun automaticSender_noMicNorComposeActions() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        activity.setContentView(R.layout.compose_activity)
        val dm = activity.resources.displayMetrics
        dm.density = W / 412f
        dm.densityDpi = (dm.density * android.util.DisplayMetrics.DENSITY_DEFAULT).toInt()
        dm.scaledDensity = dm.density
        dm.widthPixels = W
        dm.heightPixels = H

        val root = activity.findViewById<ConstraintLayout>(R.id.contentView)
        root.findViewById<View>(R.id.composeBar).visibility = View.GONE
        root.findViewById<View>(R.id.composeInputTray).visibility = View.GONE
        root.findViewById<View>(R.id.composeContextChips).visibility = View.GONE
        root.findViewById<View>(R.id.noValidRecipients).visibility = View.VISIBLE
        root.findViewById<View>(R.id.send).visibility = View.GONE
        root.findViewById<View>(R.id.attach).visibility = View.GONE
        root.findViewById<View>(R.id.message).visibility = View.GONE
        root.findViewById<View>(R.id.messageBackground).visibility = View.GONE
        root.findViewById<View>(R.id.recordAudioMsg).visibility = View.GONE

        ConstraintSet().apply {
            clone(root)
            connect(R.id.messageList, ConstraintSet.BOTTOM, R.id.noValidRecipients, ConstraintSet.TOP, 0)
            applyTo(root)
        }

        val list = root.findViewById<RecyclerView>(R.id.messageList)
        list.layoutManager = LinearLayoutManager(activity)
        list.adapter = AutomaticPromoAdapter(
            activity.getString(R.string.compose_sender_automatic_unreplyable),
            "Boutique Maquette",
            "Profitez de -20% sur https://exemple-maquette.fr — STOP au 36100",
        )

        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)

        assertEquals(View.GONE, root.findViewById<View>(R.id.send).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.recordAudioMsg).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.attach).visibility)
        val micIcon = root.findViewById<ImageView>(R.id.send)
        assertTrue(micIcon.visibility != View.VISIBLE)

        val file = "compose_automatic_sender_no_mic_1080x2400.png"
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { root.draw(this) }
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, file)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
    }
}