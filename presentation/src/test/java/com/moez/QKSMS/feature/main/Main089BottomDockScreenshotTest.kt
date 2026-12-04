/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.EdgeToEdge
import dev.octoshrimpy.quik.common.util.extensions.getColorCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.widget.NullaDockView
import dev.octoshrimpy.quik.injection.AppComponentManager
import dev.octoshrimpy.quik.model.NullaDockMode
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
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class Main089BottomDockScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private const val NAV_GESTURE_PX = 48
        private const val NAV_3BUTTON_PX = 144
        private val storeDir = File("/opt/cursor/artifacts/0.2.89").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.89").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun inboxBottom_ramsGestureNav() {
        captureBottom(themeRes = R.style.AppTheme, navBottomPx = NAV_GESTURE_PX, file = "main_bottom_rams_gesture_1080x2400.png")
    }

    @Test
    fun inboxBottom_rams3ButtonNav() {
        captureBottom(themeRes = R.style.AppTheme, navBottomPx = NAV_3BUTTON_PX, file = "main_bottom_rams_3button_1080x2400.png")
    }

    @Test
    fun inboxBottom_papierGestureNav() {
        captureBottom(themeRes = R.style.AppTheme_Graphite, navBottomPx = NAV_GESTURE_PX, file = "main_bottom_papier_gesture_1080x2400.png")
    }

    @Test
    fun inboxBottom_papier3ButtonNav() {
        captureBottom(themeRes = R.style.AppTheme_Graphite, navBottomPx = NAV_3BUTTON_PX, file = "main_bottom_papier_3button_1080x2400.png")
    }

    private fun captureBottom(themeRes: Int, navBottomPx: Int, file: String) {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(themeRes)
        EdgeToEdge.enable(activity)

        val content = FrameLayout(activity)
        activity.setContentView(content)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, content, true)

        val paper = activity.resolveThemeColor(android.R.attr.windowBackground)
        root.findViewById<View>(R.id.mainContentRoot).setBackgroundColor(paper)
        root.findViewById<RecyclerView>(R.id.recyclerView).setBackgroundColor(paper)

        val dock = root.findViewById<NullaDockView>(R.id.nullaDock)
        dock.setActiveMode(NullaDockMode.PERSONNES)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))

        val recycler = root.findViewById<RecyclerView>(R.id.recyclerView)
        recycler.layoutManager = LinearLayoutManager(activity)
        bindFakeList(recycler, listOf(
            Triple("Camille Roux", "Terrasse demain au café de la gare ?", "08:15"),
            Triple("Julien Moreau", "On se voit vers dix-huit heures ?", "hier"),
        ))

        EdgeToEdge.attachDefault(activity)

        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navBottomPx))
            .build()
        ViewCompat.dispatchApplyWindowInsets(root, insets)

        EdgeToEdge.applyMainNavigationBarColor(activity)

        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)

        val chrome = root.findViewById<View>(R.id.nullaDockChrome)
        val cropTop = (chrome.top - 24).coerceAtLeast(0)
        val bmp = Bitmap.createBitmap(W, H - cropTop, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.translate(0f, -cropTop.toFloat())
        root.draw(canvas)
        drawNavIndicator(canvas, navBottomPx, activity)

        writePng(bmp, file)
    }

    private fun drawNavIndicator(canvas: Canvas, navBottomPx: Int, activity: AppCompatActivity) {
        if (navBottomPx <= 54) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = activity.getColorCompat(R.color.nullaDockInk)
                alpha = 120
            }
            val w = 108f
            val left = (W - w) / 2f
            val top = H - navBottomPx / 2f - 4f
            canvas.drawRoundRect(left, top, left + w, top + 8f, 4f, 4f, paint)
        } else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(60, 0, 0, 0)
            }
            canvas.drawRect(0f, (H - navBottomPx).toFloat(), W.toFloat(), H.toFloat(), paint)
        }
    }

    private fun bindFakeList(recycler: RecyclerView, items: List<Triple<String, String, String>>) {
        val inflater = LayoutInflater.from(recycler.context)
        recycler.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = items.size
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val view = inflater.inflate(R.layout.maintenant_hcard_item, parent, false)
                return object : RecyclerView.ViewHolder(view) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val item = items[position]
                holder.itemView.findViewById<TextView>(R.id.title).text = item.first
                holder.itemView.findViewById<TextView>(R.id.snippet).text = item.second
                holder.itemView.findViewById<TextView>(R.id.date).text = item.third
                holder.itemView.findViewById<TextView>(R.id.waitLabel).visibility = View.GONE
            }
        }
    }

    private fun writePng(bmp: Bitmap, name: String) {
        listOf(storeDir, repoDir).forEach { dir ->
            FileOutputStream(File(dir, name)).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bmp.recycle()
    }
}