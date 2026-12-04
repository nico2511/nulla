/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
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
@Config(sdk = [33], qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class MainDock082ScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.82").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.82").apply { mkdirs() }
    }

    data class MaquetteConv(val title: String, val snippet: String, val date: String)

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun fullScreen_personnes_paperBackground_dockBadge_drawerIcon() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val paper = activity.resolveThemeColor(android.R.attr.windowBackground)
        root.findViewById<View>(R.id.mainContentRoot).setBackgroundColor(paper)
        root.findViewById<RecyclerView>(R.id.recyclerView).setBackgroundColor(paper)

        val drawerLayout = root.findViewById<DrawerLayout>(R.id.drawerLayout)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        activity.setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(activity, drawerLayout, toolbar, R.string.main_drawer_open_cd, 0)
        toggle.isDrawerIndicatorEnabled = true
        toggle.syncState()

        val dock = root.findViewById<NullaDockView>(R.id.nullaDock)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))
        dock.setActiveMode(NullaDockMode.PERSONNES)
        val toolbarTitle = root.findViewById<TextView>(R.id.toolbarTitle)
        toolbarTitle.visibility = View.VISIBLE
        toolbarTitle.text = activity.getString(R.string.nulla_screen_personnes)
        val recycler = root.findViewById<RecyclerView>(R.id.recyclerView)
        recycler.layoutManager = LinearLayoutManager(activity)
        bindFakeList(recycler, listOf(
            MaquetteConv("Camille Roux", "Terrasse demain au café de la gare ?", "08:15"),
            MaquetteConv("bnb-dinan.fr", "Photos du gîte : salon et terrasse", "hier"),
        ))
        measure(root)
        saveFull(root, "main_full_personnes_paper_dock_badge_drawer.png")
        saveDockCrop(dock, "main_dock_badge_on_icon.png")
    }

    private fun bindFakeList(recycler: RecyclerView, items: List<MaquetteConv>) {
        val inflater = LayoutInflater.from(recycler.context)
        recycler.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount() = items.size
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val view = inflater.inflate(R.layout.maintenant_hcard_item, parent, false)
                return object : RecyclerView.ViewHolder(view) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val item = items[position]
                holder.itemView.findViewById<TextView>(R.id.title).text = item.title
                holder.itemView.findViewById<TextView>(R.id.snippet).text = item.snippet
                holder.itemView.findViewById<TextView>(R.id.date).text = item.date
                holder.itemView.findViewById<TextView>(R.id.waitLabel).visibility = View.GONE
            }
        }
    }

    private fun measure(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, W, H)
    }

    private fun saveFull(root: View, name: String) {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        writePng(bmp, name)
    }

    private fun saveDockCrop(dock: View, name: String) {
        val bmp = Bitmap.createBitmap(dock.width, dock.height, Bitmap.Config.ARGB_8888)
        dock.draw(Canvas(bmp))
        writePng(bmp, name)
    }

    private fun writePng(bitmap: Bitmap, name: String) {
        for (dir in listOf(repoDir, storeDir)) {
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}