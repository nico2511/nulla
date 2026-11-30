package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ComposeMenuMoveTest {

    @Test
    fun composeMenu_declaresInboxBucketMoveActions() {
        val base = File(System.getProperty("user.dir") ?: ".")
        val menu = File(
            if (base.name == "presentation") base else File(base, "presentation"),
            "src/main/res/menu/compose.xml",
        )
        val xml = menu.readText()
        assertTrue(xml.contains("@+id/move_to_people"))
        assertTrue(xml.contains("@+id/move_to_services"))
    }
}