/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.app.Activity
import android.content.Context
import com.f2prateek.rx.preferences2.RxSharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.provider.Telephony
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.base.QkViewHolder
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.widget.BubbleImageView
import dev.octoshrimpy.quik.feature.compose.part.ImageBinder
import dev.octoshrimpy.quik.feature.compose.sessions.SessionMosaicPreview
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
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
class Compose079MmsImageCornerScreenshotTest {

    companion object {
        private val artifactDir = File("/agent/repos/nulla/artifacts/0.2.79").apply { mkdirs() }
        private val surfaceMutedLight = Color.parseColor("#E2E0D9")
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun ramsSinglePhoto_cornerPixel_notSquarePlaceholderGray() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val colors = testColors(activity)
        val imageBinder = ImageBinder(colors, activity)
        val part = MmsPart().apply {
            id = 79_401L
            type = "image/jpeg"
            name = "bnb-dinan.jpg"
        }
        val message = Message().apply {
            id = 79_400L
            threadId = 79L
            type = Message.TYPE_MMS
            boxId = Telephony.Mms.MESSAGE_BOX_INBOX
        }
        val row = LayoutInflater.from(activity).inflate(imageBinder.partLayout, null, false)
        val thumb = row.findViewById<BubbleImageView>(R.id.thumbnail)
        thumb.setImageBitmap(testPhotoBitmap(520, 360))
        imageBinder.bindPart(QkViewHolder(row), part, message, false, false)
        measureThumbnail(row)

        val bitmap = renderView(row)
        val corner = bitmap.getPixel(2, 2)
        val cornerHex = String.format("#%06X", 0xFFFFFF and corner)
        writeCornerMetrics("single_incoming", corner, cornerHex, row.width, row.height)
        saveCornerCrop(bitmap, "mms_corner_zoom_single_incoming.png")

        assertNotEquals(surfaceMutedLight, corner)
        assertFalse(isPlaceholderGray(corner))
    }

    @Test
    fun mosaicHero_cornerPixel_notPlaceholderGray() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val host = LayoutInflater.from(activity).inflate(R.layout.thread_session_mosaic_preview, null, false)
        SessionMosaicPreview.bind(host, listOf(R.drawable.camille_mosaic_1, R.drawable.camille_mosaic_2), "6 photos")
        val hero = host.findViewById<ImageView>(R.id.mosaicHero)
        hero.setImageBitmap(testPhotoBitmap(400, 300))
        measureView(host, 900, 400)

        val bitmap = renderView(host)
        val corner = bitmap.getPixel(2, 2)
        writeCornerMetrics("mosaic_hero", corner, String.format("#%06X", 0xFFFFFF and corner), host.width, host.height)
        saveCornerCrop(bitmap, "mms_corner_zoom_mosaic.png")
        assertFalse(isPlaceholderGray(corner))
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
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 140, 0) }
        canvas.drawCircle(w / 4f, h / 4f, w / 5f, paint)
        return bmp
    }

    private fun measureThumbnail(row: View) {
        val density = row.resources.displayMetrics.density
        val w = (104f * density).toInt()
        val h = (74f * density).toInt()
        measureView(row, w, h)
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
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    private fun saveCornerCrop(full: Bitmap, name: String) {
        val size = minOf(96, full.width / 2, full.height / 2)
        val crop = Bitmap.createBitmap(full, 0, 0, size, size)
        FileOutputStream(File(artifactDir, name)).use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun testColors(context: Context): Colors {
        val sharedPrefs = context.getSharedPreferences("mms_corner_test", Context.MODE_PRIVATE)
        val rxPrefs = RxSharedPreferences.create(sharedPrefs)
        val prefs = Preferences(context, rxPrefs, sharedPrefs)
        return Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
    }

    private fun writeCornerMetrics(scenario: String, pixel: Int, hex: String, w: Int, h: Int) {
        File(artifactDir, "mms_corner_pixel_$scenario.txt").writeText(
            """
            scenario=$scenario
            view_w=${w}px view_h=${h}px
            corner_pixel_rgb=${Color.red(pixel)},${Color.green(pixel)},${Color.blue(pixel)}
            corner_pixel_hex=$hex
            corner_pixel_alpha=${Color.alpha(pixel)}
            placeholder_surfaceMuted=#E2E0D9
            """.trimIndent() + "\n",
        )
    }
}