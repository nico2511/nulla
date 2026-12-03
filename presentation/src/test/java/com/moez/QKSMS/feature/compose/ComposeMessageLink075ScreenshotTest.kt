/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.text.style.ClickableSpan
import android.text.Spannable
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.feature.compose.sessions.SessionMessageRowBinder
import dev.octoshrimpy.quik.injection.AppComponentManager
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
class ComposeMessageLink075ScreenshotTest {

    companion object {
        val artifactDir = File("/opt/cursor/artifacts/0.2.75").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.75").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            dev.octoshrimpy.quik.injection.appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
        MessageBodyLinkBinder.clearCacheForTests()
    }

    @Test
    fun capture_sessionBody_bnbLink_underlined() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val row = LayoutInflater.from(activity).inflate(R.layout.thread_session_message_row, null, false)
        val body = row.findViewById<TextView>(R.id.sessionRowBody)
        val text = "Voir https://bnb-dinan.fr/annonce pour la maquette."
        SessionMessageRowBinder.styleBody(body, isOutgoing = false)
        val accent = activity.getColor(R.color.tools_theme)
        MessageBodyLinkBinder.bind(body, 75_001L, text, accent, null)

        val spans = (body.text as Spannable).getSpans(0, body.text.length, ClickableSpan::class.java)
        assertTrue("au moins un lien cliquable", spans.isNotEmpty())

        val wSpec = View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        row.measure(wSpec, hSpec)
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)

        val bmp = Bitmap.createBitmap(row.measuredWidth, row.measuredHeight, Bitmap.Config.ARGB_8888)
        row.draw(Canvas(bmp))
        val underlined = countAccentUnderlinePixels(bmp, accent)
        val metrics = buildString {
            appendLine("body_h=${row.measuredHeight}px")
            appendLine("clickable_spans=${spans.size}")
            appendLine("accent_underline_pixels=$underlined")
        }
        artifactDir.resolve("message_link_measures_px.txt").writeText(metrics)
        repoArtifactDir.resolve("message_link_measures_px.txt").writeText(metrics)
        assertTrue("soulignement visible ($underlined px)", underlined >= 24)
        savePng(bmp, "message_body_link_underlined.png")
    }

    private fun countAccentUnderlinePixels(bitmap: Bitmap, accent: Int): Int {
        val ar = Color.red(accent)
        val ag = Color.green(accent)
        val ab = Color.blue(accent)
        var n = 0
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val p = bitmap.getPixel(x, y)
                val dr = kotlin.math.abs(Color.red(p) - ar)
                val dg = kotlin.math.abs(Color.green(p) - ag)
                val db = kotlin.math.abs(Color.blue(p) - ab)
                if (dr + dg + db < 90) n++
            }
        }
        return n
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
    }
}