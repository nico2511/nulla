/*
 * Copyright (C) 2026 nico2511
 */
package dev.octoshrimpy.quik.model

import dev.octoshrimpy.quik.model.ondevice.Kind
import dev.octoshrimpy.quik.model.ondevice.OnDeviceFrenchRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OnDeviceMemoryMaquetteGuardTest {

  private val forbiddenInProduction = listOf(
      "Lundi · 9:00",
      "lieu : au téléphone",
      "3 photos",
      "Au café de la gare",
  )

  @Test
  fun productionSources_mustNotContainMaquetteMemorySamples() {
    val roots = listOf(
        File("/agent/repos/nulla/domain/src/main"),
        File("/agent/repos/nulla/presentation/src/main"),
    )
    val hits = mutableListOf<String>()
    for (root in roots) {
      root.walkTopDown()
          .filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }
          .forEach { file ->
            val text = file.readText()
            for (needle in forbiddenInProduction) {
              if (needle in text) {
                hits += "${file.relativeTo(File("/agent/repos/nulla"))}: $needle"
              }
            }
          }
    }
    assertTrue("Valeurs de maquette interdites en production: $hits", hits.isEmpty())
  }

  @Test
  fun auTelephone_isNotLieuxCapsule() {
    val entities = OnDeviceFrenchRules.detect("On se voit demain 9h au téléphone pour préparer.")
    assertNull(entities.firstOrNull { it.kind == Kind.ADDRESS })
    val rdv = entities.firstOrNull { it.kind == Kind.APPOINTMENT }
    if (rdv != null) {
      assertFalse(rdv.displayValue.lowercase().contains("au téléphone"))
    }
  }

  @Test
  fun randomBonjour_doesNotInventRendezVous() {
    val entities = OnDeviceFrenchRules.detect("Bonjour, bon lundi !")
    assertNull(entities.firstOrNull { it.kind == Kind.APPOINTMENT })
  }
}