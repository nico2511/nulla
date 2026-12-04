/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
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
import org.junit.Assert.assertEquals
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
class Main090InboxScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private const val NAV_GESTURE_PX = 48
        private const val NAV_3BUTTON_PX = 144
        private val storeDir = File("/opt/cursor/artifacts/0.2.90").apply { mkdirs() }
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.90").apply { mkdirs() }
    }

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    @Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
    fun inboxFull_rams_gesture_1080x2400() {
        captureFull(night = false, navBottomPx = NAV_GESTURE_PX, "main_inbox_rams_gesture_1080x2400.png", gesture = true)
    }

    @Test
    @Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
    fun inboxFull_rams_3button_1080x2400() {
        captureFull(night = false, navBottomPx = NAV_3BUTTON_PX, "main_inbox_rams_3button_1080x2400.png", gesture = false)
    }

    @Test
    @Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
    fun inboxFull_papierNight_gesture_1080x2400() {
        captureFull(night = true, navBottomPx = NAV_GESTURE_PX, "main_inbox_papier_night_gesture_1080x2400.png", gesture = true)
    }

    @Test
    @Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
    fun inboxFull_papierNight_3button_1080x2400() {
        captureFull(night = true, navBottomPx = NAV_3BUTTON_PX, "main_inbox_papier_night_3button_1080x2400.png", gesture = false)
    }

    private fun captureFull(night: Boolean, navBottomPx: Int, file: String, gesture: Boolean) {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        EdgeToEdge.enable(activity)

        val content = FrameLayout(activity)
        activity.setContentView(content)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, content, true)

        val themeCtx = if (night) {
            val nightConfiguration = Configuration(activity.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
            activity.createConfigurationContext(nightConfiguration)
        } else {
            activity
        }
        val paper = if (night) {
            themeCtx.getColor(R.color.backgroundDark)
        } else {
            activity.resolveThemeColor(android.R.attr.windowBackground)
        }
        root.findViewById<View>(R.id.mainContentRoot).setBackgroundColor(paper)
        root.findViewById<RecyclerView>(R.id.recyclerView).setBackgroundColor(paper)
        if (night) {
            val dockTone = themeCtx.getColor(R.color.surfaceMuted)
            root.findViewById<View>(R.id.nullaDockNavFill).setBackgroundColor(dockTone)
            root.findViewById<View>(R.id.nullaDockBar).setBackgroundColor(dockTone)
        }

        val drawerLayout = root.findViewById<DrawerLayout>(R.id.drawerLayout)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        activity.setSupportActionBar(toolbar)
        ActionBarDrawerToggle(activity, drawerLayout, toolbar, R.string.main_drawer_open_cd, 0).apply {
            isDrawerIndicatorEnabled = true
            syncState()
        }

        val dock = root.findViewById<NullaDockView>(R.id.nullaDock)
        dock.setActiveMode(NullaDockMode.PERSONNES)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))

        root.findViewById<TextView>(R.id.toolbarTitle).apply {
            visibility = View.VISIBLE
            text = activity.getString(R.string.nulla_screen_personnes)
        }

        val recycler = root.findViewById<RecyclerView>(R.id.recyclerView)
        recycler.layoutManager = LinearLayoutManager(activity)
        bindFakeList(recycler, listOf(
            Triple("Camille Roux", "Terrasse demain au café de la gare ?", "08:15"),
            Triple("Julien Moreau", "On se voit vers dix-huit heures ?", "hier"),
            Triple("Service courrier", "Votre colis est en distribution", "lun."),
        ))

        EdgeToEdge.attachDefault(activity)
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navBottomPx))
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 72, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(root, insets)
        EdgeToEdge.applyMainNavigationBarColor(activity)

        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)

        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        drawNavSimulation(bmp, navBottomPx, gesture, activity, night)

        val md5 = md5Hex(bmp)
        writePng(bmp, file)
        val decoded = BitmapFactory.decodeFile(File(storeDir, file).absolutePath)
        assertEquals(W, decoded.width)
        assertEquals(H, decoded.height)
        File(storeDir, "$file.size").writeText("${decoded.width}x${decoded.height} md5=$md5\n")
        File(repoDir, "$file.size").writeText("${decoded.width}x${decoded.height} md5=$md5\n")
    }

    private fun drawNavSimulation(bmp: Bitmap, navBottomPx: Int, gesture: Boolean, activity: AppCompatActivity, night: Boolean) {
        val canvas = Canvas(bmp)
        if (gesture) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = activity.getColorCompat(R.color.nullaDockInk)
                alpha = if (night) 160 else 120
            }
            val w = 108f
            val left = (W - w) / 2f
            val top = H - navBottomPx / 2f - 4f
            canvas.drawRoundRect(left, top, left + w, top + 8f, 4f, 4f, paint)
        } else {
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 255, 255, 255)
                textSize = 24f
            }
            canvas.drawText("simulated 3-button nav inset", 48f, (H - navBottomPx + 36).toFloat(), label)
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

    private fun md5Hex(bitmap: Bitmap): String {
        val stream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return MessageDigest.getInstance("MD5").digest(stream.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }
}