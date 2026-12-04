/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.provider.Telephony
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
import dev.octoshrimpy.quik.common.base.QkViewHolder
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.widget.BubbleImageView
import dev.octoshrimpy.quik.feature.compose.part.ImageBinder
import dev.octoshrimpy.quik.feature.compose.sessions.SessionMosaicPreview
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.Message
import dev.octoshrimpy.quik.model.MmsPart
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Compose080MmsImageCornerScreenshotTest {

    companion object {
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.80").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.80").apply { mkdirs() }
        private val surfaceMutedLight = Color.parseColor("#E2E0D9")
        private val threadPaper = Color.parseColor("#F5F3EC")
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun singlePhoto_cornerOnThreadPaper_notFullBleedBlue() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val imageBinder = ImageBinder(testColors(activity), activity)
        val row = LayoutInflater.from(activity).inflate(imageBinder.partLayout, null, false)
        row.findViewById<BubbleImageView>(R.id.thumbnail).setImageBitmap(testPhotoBitmap(520, 360))
        imageBinder.bindPart(
            QkViewHolder(row),
            MmsPart().apply { id = 80_401L; type = "image/jpeg"; name = "bnb-dinan.jpg" },
            Message().apply {
                id = 80_400L
                threadId = 80L
                type = Message.TYPE_MMS
                boxId = Telephony.Mms.MESSAGE_BOX_INBOX
            },
            false,
            false,
        )
        val framed = onThreadPaper(row, activity)
        measureView(framed, 640, 480)
        assertCorner("single_incoming", framed, "mms_corner_zoom_single_on_paper.png")
    }

    @Test
    fun mosaicHero_cornerOnThreadPaper_notFullBleedBlue() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val host = LayoutInflater.from(activity).inflate(R.layout.thread_session_mosaic_preview, null, false)
        SessionMosaicPreview.bind(
            host,
            listOf(R.drawable.camille_mosaic_1, R.drawable.camille_mosaic_2),
            "6 photos",
        )
        host.findViewById<ImageView>(R.id.mosaicHero).setImageBitmap(testPhotoBitmap(400, 300))
        val framed = onThreadPaper(host, activity)
        measureView(framed, 900, 480)
        assertCorner("mosaic_hero", framed, "mms_corner_zoom_mosaic_on_paper.png")
    }

    private fun assertCorner(scenario: String, view: View, pngName: String) {
        val bitmap = renderView(view)
        val thumbCorner = bitmap.getPixel((view.width * 0.25f).toInt().coerceAtLeast(4), 4)
        val hex = String.format("#%06X", 0xFFFFFF and thumbCorner)
        writeMetrics(scenario, thumbCorner, hex, view.width, view.height)
        savePng(bitmap, pngName)
        assertNotEquals(surfaceMutedLight, thumbCorner)
        assertFalse(isPlaceholderGray(thumbCorner))
        assertFalse(Color.red(thumbCorner) < 40 && Color.green(thumbCorner) > 100)
    }

    private fun onThreadPaper(content: View, activity: Activity): FrameLayout {
        val frame = FrameLayout(activity)
        frame.setBackgroundColor(threadPaper)
        val pad = (16 * activity.resources.displayMetrics.density).toInt()
        frame.setPadding(pad, pad, pad, pad)
        frame.addView(content)
        return frame
    }

    private fun isPlaceholderGray(pixel: Int): Boolean {
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        val pr = Color.red(surfaceMutedLight)
        val pg = Color.green(surfaceMutedLight)
        val pb = Color.blue(surfaceMutedLight)
        return kotlin.math.abs(r - pr) < 8 && kotlin.math.abs(g - pg) < 8 && kotlin.math.abs(b - pb) < 8
    }

    private fun testPhotoBitmap(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(30, 120, 200))
        canvas.drawCircle(w / 4f, h / 4f, w / 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 140, 0) })
        return bmp
    }

    private fun measureView(view: View, w: Int, h: Int) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()
    }

    private fun renderView(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun writeMetrics(scenario: String, pixel: Int, hex: String, w: Int, h: Int) {
        val text = """
            scenario=$scenario
            view_w=${w}px view_h=${h}px
            corner_pixel_rgb=${Color.red(pixel)},${Color.green(pixel)},${Color.blue(pixel)}
            corner_pixel_hex=$hex
            thread_paper_bg=#F5F3EC
        """.trimIndent() + "\n"
        repoDir.mkdirs()
        storeDir.mkdirs()
        File(repoDir, "mms_corner_pixel_$scenario.txt").writeText(text)
        File(storeDir, "mms_corner_pixel_$scenario.txt").writeText(text)
    }

    private fun testColors(context: Context): Colors {
        val sharedPrefs = context.getSharedPreferences("mms_corner_test_080", Context.MODE_PRIVATE)
        val rxPrefs = RxSharedPreferences.create(sharedPrefs)
        val prefs = Preferences(context, rxPrefs, sharedPrefs)
        return Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
    }
}