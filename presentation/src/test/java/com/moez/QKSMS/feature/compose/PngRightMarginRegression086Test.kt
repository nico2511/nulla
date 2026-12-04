/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.feature.compose

import android.graphics.BitmapFactory
import dev.octoshrimpy.quik.feature.compose.sessions.PngRightMarginBand
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Régression visuelle : les PNG 0.2.85 débordent ; les 0.2.86 doivent être propres. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "fr-rFR-w360dp-h800dp-xxhdpi", application = android.app.Application::class, manifest = Config.NONE)
class PngRightMarginRegression086Test {

    private fun file085(name: String) = File("/agent/repos/nulla/artifacts/0.2.85/$name")

    @Test
    fun png085_otp_hasInkInRightMarginBand() {
        val file = file085("compose_otp_maquette_thread.png")
        assumeTrue("capture 0.2.85 absente", file.isFile)
        val bmp = BitmapFactory.decodeFile(file.absolutePath)
        assertFalse(
            "0.2.85 OTP attendu invalide (bande droite sale)",
            PngRightMarginBand.isCleanOnTextRows(bmp),
        )
    }

    @Test
    fun png085_longMessages_hasInkInRightMarginBand() {
        val file = file085("compose_thread_long_messages.png")
        assumeTrue(file.isFile)
        val bmp = BitmapFactory.decodeFile(file.absolutePath)
        assertFalse(
            PngRightMarginBand.isCleanOnTextRows(bmp),
        )
    }
}