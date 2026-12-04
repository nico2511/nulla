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
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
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
class MainDock081ScreenshotTest {

    companion object {
        private const val W = 1080
        private const val H = 2400
        private val repoDir = File("/agent/repos/nulla/artifacts/0.2.81").apply { mkdirs() }
        private val storeDir = File("/cursor/stores/self/artifacts/0.2.81").apply { mkdirs() }
    }

    data class MaquetteConv(val title: String, val snippet: String, val date: String)

    @Before
    fun setUp() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun fullScreen_personnes_services_archivesMaquette() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val dock = root.findViewById<NullaDockView>(R.id.nullaDock)
        dock.setBadges(NullaDockView.BadgeCounts(personnes = 1, services = 0))
        val toolbarTitle = root.findViewById<TextView>(R.id.toolbarTitle)
        toolbarTitle.visibility = View.VISIBLE
        val recycler = root.findViewById<RecyclerView>(R.id.recyclerView)
        recycler.layoutManager = LinearLayoutManager(activity)
        val empty = root.findViewById<View>(R.id.empty)
        val emptyMessage = root.findViewById<TextView>(R.id.emptyMessage)

        dock.setActiveMode(NullaDockMode.PERSONNES)
        toolbarTitle.text = activity.getString(R.string.nulla_screen_personnes)
        empty.visibility = View.GONE
        recycler.visibility = View.VISIBLE
        bindFakeList(recycler, listOf(
            MaquetteConv("Camille Roux", "On se retrouve demain au café de la gare ?", "08:15"),
            MaquetteConv("Julien Moreau", "Je confirme la visite du gîte demain matin.", "hier"),
        ))
        measure(root)
        saveFull(root, "main_full_tab_personnes.png")

        dock.setActiveMode(NullaDockMode.SERVICES)
        toolbarTitle.text = activity.getString(R.string.nulla_screen_services)
        bindFakeList(recycler, listOf(
            MaquetteConv("bnb-dinan.fr", "Code de vérification boutique : 428711", "17:28"),
            MaquetteConv("Alerte colis", "Votre colis est disponible au relais.", "mar."),
        ))
        measure(root)
        saveFull(root, "main_full_tab_services.png")

        dock.setActiveMode(NullaDockMode.ARCHIVES)
        toolbarTitle.text = activity.getString(R.string.title_archived)
        recycler.visibility = View.GONE
        empty.visibility = View.VISIBLE
        emptyMessage.setText(R.string.archived_empty_text)
        measure(root)
        saveFull(root, "main_full_tab_archives_empty.png")

        measure(root)
        saveDockCrop(dock, "main_dock_personnes_services_archives.png")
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