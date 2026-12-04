/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.main

import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.drawerlayout.widget.DrawerLayout
import androidx.test.core.app.ApplicationProvider
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.injection.AppComponentManager
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = android.app.Application::class, manifest = Config.NONE)
class MainDrawerToolbarRobolectricTest {

    @Before
    fun initDagger() {
        AppComponentManager.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun showBackButtonFalse_keepsDrawerNavigationIcon() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val drawerLayout = root.findViewById<DrawerLayout>(R.id.drawerLayout)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        activity.setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(
            activity,
            drawerLayout,
            toolbar,
            R.string.main_drawer_open_cd,
            0,
        )
        toggle.isDrawerIndicatorEnabled = true
        toggle.syncState()
        assertNotNull("toggle doit fournir l’icône menu", toolbar.navigationIcon)

        toggle.isDrawerIndicatorEnabled = false
        toolbar.setNavigationIcon(R.drawable.ic_close_black_24dp)
        toggle.isDrawerIndicatorEnabled = true
        toolbar.navigationIcon = null
        toggle.syncState()
        assertNotNull(
            "après retour inbox, syncState doit rétablir le hamburger (pas navigationIcon=null)",
            toolbar.navigationIcon,
        )
    }

    @Test
    fun drawerToggle_syncState_allowsOpeningDrawer() {
        val activity = Robolectric.buildActivity(AppCompatActivity::class.java).setup().get()
        activity.setTheme(R.style.AppTheme)
        val root = activity.layoutInflater.inflate(R.layout.main_activity, null, false)
        val drawerLayout = root.findViewById<DrawerLayout>(R.id.drawerLayout)
        val toolbar = root.findViewById<Toolbar>(R.id.toolbar)
        activity.setSupportActionBar(toolbar)
        val toggle = ActionBarDrawerToggle(
            activity,
            drawerLayout,
            toolbar,
            R.string.main_drawer_open_cd,
            0,
        )
        toggle.syncState()
        assertNotNull(toolbar.navigationIcon)
        drawerLayout.openDrawer(androidx.core.view.GravityCompat.START)
        assertTrue(drawerLayout.isDrawerOpen(androidx.core.view.GravityCompat.START))
    }
}