package dev.octoshrimpy.quik.camerapill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde-fous pour la régression écran principal vide (Nothing 3a, cutout centré).
 */
class CameraPillMainRegressionTest {

    @Test
    fun cutoutPlacement_doesNotShrinkToolbarWithSymmetricPadding() {
        val placement = CameraCutoutPlacementCalculator.compute(
            windowWidth = 1080,
            statusBarTopInset = 80,
            cutoutRects = listOf(CutoutRect(left = 460, top = 0, right = 580, bottom = 80)),
        )
        assertEquals(0, placement.contentPaddingHorizontal)
        assertTrue(placement.contentPaddingHorizontal < 108) // well below one inch of pad
    }

    @Test
    fun mainActivity_overlayIsWrapContentNotFullScreen() {
        val layout = File("src/main/res/layout/main_activity.xml")
            .let { path ->
                val fromPresentation = File(System.getProperty("user.dir") ?: ".")
                if (fromPresentation.name == "presentation") path else File("presentation/$path")
            }
        val xml = layout.readText()
        assertTrue(
            "camera pill must not fill the whole main screen",
            xml.contains("android:id=\"@+id/cameraPillOverlay\"") &&
                xml.contains("android:layout_width=\"wrap_content\"") &&
                !xml.contains("@+id/cameraPillOverlay\"\n            android:layout_width=\"0dp\""),
        )
    }
}