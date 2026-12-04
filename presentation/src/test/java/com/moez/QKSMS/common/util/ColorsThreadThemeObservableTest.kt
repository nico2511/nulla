/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.common.util

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.f2prateek.rx.preferences2.RxSharedPreferences
import dev.octoshrimpy.quik.billing.FossStyleEnforcement
import dev.octoshrimpy.quik.util.AccentPresets
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.util.ProBillingHook
import dev.octoshrimpy.quik.util.WCAG_RAMS_MARKER_ON_PAPER_MIN_RATIO
import dev.octoshrimpy.quik.util.accentContrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class, manifest = Config.NONE)
class ColorsThreadThemeObservableTest {

    private val threadId = 84_200L

    private fun freshPrefs(): Preferences {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "thread_theme_obs_${System.nanoTime()}"
        val shared = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        return Preferences(context, RxSharedPreferences.create(shared), shared)
    }

    @Test
    fun themeObservable_threadId_usesPerConversationAccentAndUpdatesLive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = freshPrefs()
        val colors = Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
        prefs.threadTheme(threadId).set(AccentPresets.COBALT)
        val paintedCobalt = colors.accentForThread(threadId)
        val observer = colors.themeObservable(threadId = threadId).test()
        observer.awaitCount(1)
        assertEquals(paintedCobalt, observer.values().last().theme)

        prefs.threadTheme(threadId).set(AccentPresets.PINE)
        val paintedPine = colors.accentForThread(threadId)
        observer.awaitCount(2)
        assertEquals(paintedPine, observer.values().last().theme)
        assertNotEquals(paintedCobalt, paintedPine)
    }

    @Test
    fun threadRamsAccent_meetsWcagOnComposePaper() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = freshPrefs()
        val colors = Colors(context, prefs, ProBillingHook(prefs, FossStyleEnforcement()))
        prefs.threadTheme(threadId).set(AccentPresets.HONEY)
        val onPaper = colors.threadRamsAccent(threadId)
        val paper = colors.composePaperColor()
        assertTrue(
            accentContrastRatio(onPaper, paper) >= WCAG_RAMS_MARKER_ON_PAPER_MIN_RATIO,
        )
    }
}