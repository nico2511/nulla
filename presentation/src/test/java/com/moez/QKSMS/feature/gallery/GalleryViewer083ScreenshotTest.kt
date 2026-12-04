/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.gallery

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import com.github.chrisbanes.photoview.PhotoView
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.databinding.GalleryActivityBinding
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertNotEquals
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
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class GalleryViewer083ScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.83").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.83").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun fullScreenViewer_mireBleuOrange_withSimulatedStatusBarInset() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)

        val binding = GalleryActivityBinding.inflate(activity.layoutInflater)
        activity.setContentView(binding.root)
        EdgeToEdge.applyToolbarInsets(activity)
        GalleryViewerInsets.applyMediaPadding(binding)
        binding.toolbarTitle.text = "bnb-dinan-salon.jpg"

        val mire = createMireBitmap(W, H)
        val photo = PhotoView(activity).apply {
            setImageBitmap(mire)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        }
        binding.pager.adapter = object : androidx.recyclerview.widget.RecyclerView.Adapter<androidx.recyclerview.widget.RecyclerView.ViewHolder>() {
            override fun getItemCount() = 1
            override fun onCreateViewHolder(
                parent: android.view.ViewGroup,
                viewType: Int,
            ): androidx.recyclerview.widget.RecyclerView.ViewHolder {
                val frame = FrameLayout(parent.context).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    addView(photo, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                }
                return object : androidx.recyclerview.widget.RecyclerView.ViewHolder(frame) {}
            }
            override fun onBindViewHolder(holder: androidx.recyclerview.widget.RecyclerView.ViewHolder, position: Int) = Unit
        }

        val density = activity.resources.displayMetrics.density
        val statusBarPx = (24 * density).toInt()
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, statusBarPx, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(binding.root, insets)

        binding.root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        binding.root.layout(0, 0, W, H)

        binding.pager.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        binding.pager.layout(0, binding.pager.top, W, binding.pager.bottom)

        val metrics = GalleryViewerInsets.measure(binding, photo)
        assertTrue(metrics.statusBarInsetPx >= statusBarPx - 2)
        assertTrue(metrics.pagerPaddingTopPx >= statusBarPx + binding.toolbar.height - 4)

        val shot = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        binding.root.draw(Canvas(shot))
        val center = shot.getPixel(W / 2, H / 2)
        assertNotEquals("capture ne doit pas être noire", Color.BLACK, center)

        val md5 = md5Hex(shot)
        val metricsText = buildString {
            append("statusBarInsetPx=").append(metrics.statusBarInsetPx)
            append(" toolbarTopPx=").append(metrics.toolbarTopPx)
            append(" pagerPaddingTopPx=").append(metrics.pagerPaddingTopPx)
            append(" imageTopPx=").append(metrics.firstImageTopPx)
            append("\nmd5=").append(md5)
        }
        for (dir in listOf(storeDir, repoDir)) {
            File(dir, "gallery_viewer_metrics.txt").writeText(metricsText)
        }
        writePng(shot, "gallery_full_status_inset.png")
    }

    private fun createMireBitmap(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.BLUE)
        canvas.drawRect(w / 2f, 0f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply { color = Color.rgb(255, 152, 0) })
        return bmp
    }

    private fun writePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(storeDir, repoDir)) {
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun md5Hex(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return MessageDigest.getInstance("MD5").digest(stream.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}