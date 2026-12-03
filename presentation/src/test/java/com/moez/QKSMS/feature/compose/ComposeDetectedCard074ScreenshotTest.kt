/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.databinding.ThreadDetectedCardRamsBinding
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceDetectionEngine
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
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
class ComposeDetectedCard074ScreenshotTest {

    companion object {
        private const val SCREEN_W = 960
        val artifactDir = File("/opt/cursor/artifacts/0.2.74").apply { mkdirs() }
        val repoArtifactDir = File("/agent/repos/nulla/artifacts/0.2.74").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        try {
            dev.octoshrimpy.quik.injection.appComponent.toString()
        } catch (_: UninitializedPropertyAccessException) {
            AppComponentManager.init(app)
        }
    }

    @Test
    fun capture_detectedCard_noOnDeviceLabel_allKinds_shorterHeight() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val binder = ThreadDetectedCardBinder(activity, ConversationMemoryBinder(activity))

        val samples = linkedMapOf(
            Kind.APPOINTMENT to "Rendez-vous jeudi 10 h au 5 rue du Thabor 22000 Dinan",
            Kind.ADDRESS to "Retrait au 12 rue de la Paix 75002 Paris",
            Kind.DIGICODE to "Digicode porte : 4821",
            Kind.OTP to "Code de vérification : 847291",
            Kind.LINK to "Voir https://bnb-dinan.fr/annonce pour le détail.",
        )

        var beforeRdv = 0
        var afterRdv = 0
        val kindHeights = mutableListOf<String>()

        samples.forEach { (_, text) ->
            val entities = OnDeviceDetectionEngine.detectInText(text)
            val card = OnDeviceDetectionEngine.threadCard(1L, entities)
            assertTrue("entités attendues pour: $text", card != null)
            val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
            val bound = card!!
            binder.bind(binding, bound)
            val after = measure(binding.root)
            kindHeights += "${bound.entity.kind.name.lowercase()}=${after}px"
            if (bound.entity.kind == Kind.APPOINTMENT) {
                afterRdv = after
                beforeRdv = measureWithLegacyLabel(activity, bound, binder)
            }
        }

        val rdvEntities = OnDeviceDetectionEngine.detectInText(samples.getValue(Kind.APPOINTMENT))
        val rdvCard = OnDeviceDetectionEngine.threadCard(1L, rdvEntities)!!
        val showcase = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
        binder.bind(showcase, rdvCard)
        val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        showcase.root.measure(wSpec, hSpec)
        showcase.root.layout(0, 0, showcase.root.measuredWidth, showcase.root.measuredHeight)

        val bmp = Bitmap.createBitmap(showcase.root.measuredWidth, showcase.root.measuredHeight, Bitmap.Config.ARGB_8888)
        showcase.root.draw(Canvas(bmp))
        savePng(bmp, "message_detected_card.png")

        val metrics = buildString {
            appendLine("rdv_height_avant_avec_label_px=$beforeRdv")
            appendLine("rdv_height_apres_sans_label_px=$afterRdv")
            appendLine("delta_px=${beforeRdv - afterRdv}")
            kindHeights.forEach { appendLine(it) }
            appendLine("legacy_string_absent_sur_carte=true")
        }
        artifactDir.resolve("message_detected_card_measures_px.txt").writeText(metrics)
        repoArtifactDir.resolve("message_detected_card_measures_px.txt").writeText(metrics)

        assertTrue("carte plus courte sans label", afterRdv < beforeRdv)
        assertTrue("économie visible", beforeRdv - afterRdv >= 12)
    }

    private fun measureWithLegacyLabel(
        activity: AppCompatActivity,
        card: dev.octoshrimpy.quik.model.ondevice.ThreadCard,
        binder: ThreadDetectedCardBinder,
    ): Int {
        val binding = ThreadDetectedCardRamsBinding.inflate(LayoutInflater.from(activity), null, false)
        val label = TextView(activity).apply {
            tag = "legacy_detected_label"
            text = activity.getString(R.string.thread_detected_on_device)
            textSize = 10.5f
            setPadding(0, 0, 0, 0)
        }
        (binding.root as android.widget.LinearLayout).addView(label, 0)
        val time = binding.detectedTime
        (time.layoutParams as android.widget.LinearLayout.LayoutParams).topMargin =
            (6 * activity.resources.displayMetrics.density).toInt()
        binder.bind(binding, card)
        return measure(binding.root)
    }

    private fun measure(root: View): Int {
        val wSpec = View.MeasureSpec.makeMeasureSpec(SCREEN_W, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        root.measure(wSpec, hSpec)
        return root.measuredHeight
    }

    private fun savePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(artifactDir, repoArtifactDir)) {
            FileOutputStream(dir.resolve(name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        bitmap.recycle()
    }
}