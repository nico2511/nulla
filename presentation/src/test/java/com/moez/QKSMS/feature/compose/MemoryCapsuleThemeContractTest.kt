package dev.octoshrimpy.quik.feature.compose

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MemoryCapsuleThemeContractTest {

    @Test
    fun themesDeclareMemoryInkTokens() {
        val root = sequenceOf(
            File("/agent/repos/nulla"),
            File(System.getProperty("user.dir") ?: "."),
            File("."),
        ).first { File(it, "presentation/src/main/res/values/themes.xml").exists() }
        val light = File(root, "presentation/src/main/res/values/themes.xml")
        val night = File(root, "presentation/src/main/res/values-night/themes.xml")
        val capsule = File(root, "presentation/src/main/res/layout/conversation_memory_capsule.xml")
        listOf(light, night, capsule).forEach { assertTrue(it.exists()) }
        val lightText = light.readText()
        val nightText = night.readText()
        val capsuleText = capsule.readText()
        assertTrue(lightText.contains("nullaMemoryValueInk"))
        assertTrue(lightText.contains("nullaMemoryCapsuleFill"))
        assertTrue(nightText.contains("nullaMemoryValueInk"))
        assertTrue(capsuleText.contains("nullaMemoryValueInk"))
        assertTrue(capsuleText.contains("nullaMemoryKeyInk"))
        assertTrue(capsuleText.contains("space_mono"))
    }
}