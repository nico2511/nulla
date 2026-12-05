/*
 * Copyright (C) 2026 nico2511
 *
 * Shared window insets for edge-to-edge (status bar, cutout, nav bar, IME).
 */
package dev.octoshrimpy.quik.common.util

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.view.View
import androidx.core.content.ContextCompat
import androidx.annotation.IdRes
import androidx.drawerlayout.widget.DrawerLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.model.ComposeImeInsetsPolicy
import dev.octoshrimpy.quik.model.EdgeToEdgeScrollPolicy
import kotlin.math.max

object EdgeToEdge {

    fun enable(activity: Activity) {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        val lightBars = !isNightConfiguration(activity)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }

    fun attachDefault(activity: Activity) {
        applyToolbarInsets(activity, R.id.toolbar)
        val dockChrome = activity.findViewById<View>(R.id.nullaDockChrome)
        val dock = activity.findViewById<View>(R.id.nullaDock)
        val navFill = activity.findViewById<View>(R.id.nullaDockNavFill)
        if (dockChrome != null && dock != null) {
            applyMainDockChromeInsets(dockChrome, dock, navFill)
            applyMainNavigationBarColor(activity)
        } else {
            dock?.let { d ->
                val baseBottom = (8 * d.resources.displayMetrics.density).toInt()
                applyNavigationBarInsets(d, baseBottom)
            }
        }
        applyDrawerInsets(activity)
        val scrollContent = activity.findViewById<View>(R.id.contentView)
        when {
            activity.findViewById<View>(R.id.messageBackground) != null -> {
                scrollContent?.let { applyComposeBottomInsets(activity, it) }
            }
            scrollContent != null -> {
                val density = scrollContent.resources.displayMetrics.density
                val baseBottom = (8 * density).toInt()
                applyBottomNavigationAndIme(scrollContent, baseBottom)
            }
        }
        val hasDock = activity.findViewById<View>(R.id.nullaDock) != null
        if (EdgeToEdgeScrollPolicy.appliesRecyclerBottomInset(hasDock)) {
            activity.findViewById<View>(R.id.recyclerView)?.let { list ->
                val baseBottom = (8 * list.resources.displayMetrics.density).toInt()
                applyBottomNavigationAndIme(list, baseBottom)
            }
        }
    }

    fun applyToolbarInsets(activity: Activity, @IdRes toolbarId: Int = R.id.toolbar) {
        val toolbar = activity.findViewById<View>(toolbarId) ?: return
        val baseTop = toolbar.paddingTop
        val baseStart = toolbar.paddingStart
        val baseEnd = toolbar.paddingEnd
        ViewCompat.setOnApplyWindowInsetsListener(toolbar) { view, insets ->
            val liveTop = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout(),
            ).top
            val override = statusBarInsetOverridePx(activity)
            val top = override ?: liveTop
            view.updatePadding(
                left = baseStart,
                top = baseTop + top,
                right = baseEnd,
            )
            insets
        }
        ViewCompat.requestApplyInsets(toolbar)
    }

    /** Garde le padding « barre d'état » figé pendant que l'île masque les status bars. */
    fun setStatusBarInsetOverride(activity: Activity, insetTopPx: Int?) {
        activity.window.decorView.setTag(
            R.id.nulla_status_bar_inset_override_px,
            insetTopPx,
        )
        activity.findViewById<View>(R.id.toolbar)?.let { ViewCompat.requestApplyInsets(it) }
    }

    fun statusBarInsetOverridePx(activity: Activity): Int? =
        activity.window.decorView.getTag(R.id.nulla_status_bar_inset_override_px) as? Int

    fun applyMainDockChromeInsets(chrome: View, dock: View, navFill: View?) {
        ViewCompat.setOnApplyWindowInsetsListener(chrome) { _, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            navFill?.let { fill ->
                val lp = fill.layoutParams
                if (lp.height != nav) {
                    lp.height = nav
                    fill.layoutParams = lp
                }
            }
            insets
        }
        ViewCompat.requestApplyInsets(chrome)
    }

    fun applyMainNavigationBarColor(activity: Activity) {
        val night = isNightConfiguration(activity)
        val color = ContextCompat.getColor(
            activity,
            if (night) R.color.surfaceDark else R.color.surfaceMuted,
        )
        activity.window.navigationBarColor = color
        WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
            isAppearanceLightNavigationBars = !night
        }
    }

    fun applyNavigationBarInsets(view: View, baseBottom: Int = view.paddingBottom) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.updatePadding(bottom = baseBottom + bottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }

    private fun applyComposeBottomInsets(activity: Activity, root: View) {
        val density = root.resources.displayMetrics.density
        val baseBottom = (ComposeImeInsetsPolicy.ROOT_BOTTOM_BASE_DP * density).toInt()
        val idleListPad = (ComposeImeInsetsPolicy.MESSAGE_LIST_PADDING_IDLE_DP * density).toInt()
        val imeListPad = (ComposeImeInsetsPolicy.MESSAGE_LIST_PADDING_IME_DP * density).toInt()
        val messageList = activity.findViewById<View>(R.id.messageList)
        messageList?.updatePadding(bottom = idleListPad)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            v.updatePadding(bottom = baseBottom + max(nav, ime))
            messageList?.updatePadding(bottom = if (ime > 0) imeListPad else idleListPad)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    fun applyBottomNavigationAndIme(view: View, baseBottom: Int = view.paddingBottom) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            v.updatePadding(bottom = baseBottom + max(nav, ime))
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }

    fun applyDrawerInsets(activity: Activity) {
        val drawerScroll = activity.findViewById<View>(R.id.drawerScroll) ?: return
        val drawerLayout = activity.findViewById<DrawerLayout>(R.id.drawerLayout)
        val density = drawerScroll.resources.displayMetrics.density
        val baseTop = (12 * density).toInt()
        val baseBottom = (8 * density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(drawerScroll) { view, insets ->
            val top = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.updatePadding(top = baseTop + top, bottom = baseBottom + bottom)
            insets
        }
        // Drawer panels do not always receive decor insets; forward from DrawerLayout.
        drawerLayout?.let { layout ->
            ViewCompat.setOnApplyWindowInsetsListener(layout) { _, insets ->
                ViewCompat.dispatchApplyWindowInsets(drawerScroll, insets)
                insets
            }
            ViewCompat.requestApplyInsets(layout)
        }
        ViewCompat.requestApplyInsets(drawerScroll)
    }

    fun applyDialogImeInsets(dialog: AlertDialog) {
        dialog.setOnShowListener {
            val window = dialog.window ?: return@setOnShowListener
            val decor = window.decorView
            val density = decor.resources.displayMetrics.density
            val base = (8 * density).toInt()
            ViewCompat.setOnApplyWindowInsetsListener(decor) { v, insets ->
                val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                v.updatePadding(bottom = base + max(nav, ime))
                insets
            }
            ViewCompat.requestApplyInsets(decor)
        }
    }

    private fun isNightConfiguration(activity: Activity): Boolean {
        return activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    }
}